"""소개페이지 초안 생성 서비스"""
from __future__ import annotations

import asyncio
import hashlib
import json
import logging
import time

from sqlalchemy.ext.asyncio import AsyncSession

from cache.redis_client import cache_get, cache_set, rate_limit_check, usage_incr
from clients.llm_client import llm_client
from config import settings
from fallback.strategies import template_course_page_drafts
from models.schemas import (
    AiMetadata,
    AiSource,
    CoursePageDraft,
    CoursePageDraftRequest,
    CoursePageDraftResponse,
    DraftStatus,
    TokenUsage,
)
from prompts.templates import build_course_page_prompt
from repositories.inference_repo import save_inference_result, upsert_usage

logger = logging.getLogger(__name__)


def _cache_key(req: CoursePageDraftRequest) -> str:
    payload = json.dumps(
        {
            "course": req.course.model_dump(by_alias=True),
            "curriculum": [s.model_dump(by_alias=True) for s in req.curriculum],
            "profile": req.instructor_profile.model_dump(by_alias=True),
        },
        sort_keys=True,
        ensure_ascii=False,
    )
    digest = hashlib.sha256(payload.encode()).hexdigest()[:16]
    return f"ai:response:course-page:{digest}"


async def generate_course_page_drafts(
    req: CoursePageDraftRequest,
    db: AsyncSession,
) -> CoursePageDraftResponse:
    # Rate Limit 체크
    rate_key = f"ai:rate:{req.instructor_id}:course-copy"
    allowed = await rate_limit_check(rate_key, settings.course_page_rate_limit, window_sec=60)
    if not allowed:
        drafts, meta = template_course_page_drafts(
            req.course.title,
            req.course.schedule_summary,
            req.instructor_profile.display_name,
        )
        return CoursePageDraftResponse(
            requestId=req.request_id,
            status=DraftStatus.FALLBACK,
            drafts=drafts,
            metadata=meta,
        )

    # 캐시 확인
    cache_key = _cache_key(req)
    cached = await cache_get(cache_key)
    if cached:
        drafts = [CoursePageDraft(**d) for d in cached.get("drafts", [])]
        meta = AiMetadata(
            source=AiSource.cache,
            model_used=cached.get("model_used", "cached"),
            latency_ms=0,
            token_usage=TokenUsage(**cached.get("token_usage", {})),
            prompt_version=cached.get("prompt_version"),
        )
        return CoursePageDraftResponse(
            requestId=req.request_id,
            status=DraftStatus.COMPLETED,
            drafts=drafts,
            metadata=meta,
        )

    # LLM 호출
    prompt = build_course_page_prompt(
        course_title=req.course.title,
        price=req.course.price,
        capacity=req.course.capacity,
        schedule_summary=req.course.schedule_summary,
        curriculum=[s.model_dump(by_alias=True) for s in req.curriculum],
        instructor_name=req.instructor_profile.display_name,
        career_summary=req.instructor_profile.career_summary,
        proof_points=req.instructor_profile.proof_points,
    )

    status = DraftStatus.COMPLETED
    fallback_used = False
    try:
        raw_text, metadata = await llm_client.invoke(
            system_prompt=prompt.system,
            user_prompt=prompt.user,
            temperature=prompt.temperature,
            timeout_ms=settings.course_page_llm_timeout_ms,
        )
        metadata.prompt_version = prompt.prompt_id
        parsed_list = json.loads(raw_text.strip())
        drafts = [
            CoursePageDraft(
                draftNo=item.get("draftNo", i + 1),
                headline=item.get("headline", ""),
                body=item.get("body", ""),
                targetAudience=item.get("targetAudience", ""),
            )
            for i, item in enumerate(parsed_list[:3])
        ]
    except (asyncio.TimeoutError, json.JSONDecodeError, Exception) as exc:
        logger.warning("LLM 호출/파싱 실패(%s), 템플릿 폴백 사용", type(exc).__name__)
        drafts, metadata = template_course_page_drafts(
            req.course.title,
            req.course.schedule_summary,
            req.instructor_profile.display_name,
        )
        status = DraftStatus.FALLBACK
        fallback_used = True

    # 캐시 저장
    if not fallback_used:
        await cache_set(
            cache_key,
            {
                "drafts": [d.model_dump(by_alias=True) for d in drafts],
                "model_used": metadata.model_used,
                "token_usage": metadata.token_usage.model_dump(),
                "prompt_version": metadata.prompt_version,
            },
            ttl=settings.cache_ttl_sec,
        )

    # DB 영속화
    month = time.strftime("%Y-%m")
    try:
        await save_inference_result(
            db, req.request_id, req.instructor_id, "COURSE_PAGE_COPY", metadata, fallback_used
        )
        await upsert_usage(
            db,
            req.instructor_id,
            month,
            "COURSE_PAGE_COPY",
            metadata.token_usage.input_tokens,
            metadata.token_usage.output_tokens,
        )
        await usage_incr(
            req.instructor_id, month, metadata.token_usage.input_tokens, metadata.token_usage.output_tokens
        )
    except Exception as exc:
        logger.error("DB 영속화 실패 (무시): %s", exc)

    return CoursePageDraftResponse(
        requestId=req.request_id,
        status=status,
        drafts=drafts,
        metadata=metadata,
    )
