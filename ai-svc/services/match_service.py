"""입금 매칭 근거 생성 서비스"""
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
from fallback.strategies import rule_based_payment_match
from models.schemas import (
    AiMetadata,
    AiSource,
    PaymentMatchInferenceRequest,
    PaymentMatchInferenceResponse,
    TokenUsage,
)
from prompts.templates import build_payment_match_prompt
from repositories.inference_repo import save_inference_result, upsert_usage

logger = logging.getLogger(__name__)


def _cache_key(req: PaymentMatchInferenceRequest) -> str:
    payload = json.dumps(
        {
            "tx": req.transaction.model_dump(by_alias=True),
            "candidates": [c.model_dump(by_alias=True) for c in req.candidates],
        },
        sort_keys=True,
        ensure_ascii=False,
    )
    digest = hashlib.sha256(payload.encode()).hexdigest()[:16]
    return f"ai:response:payment-match:{digest}"


async def generate_payment_match(
    req: PaymentMatchInferenceRequest,
    db: AsyncSession,
) -> PaymentMatchInferenceResponse:
    # Rate Limit 체크
    rate_key = f"ai:rate:{req.instructor_id}:match"
    allowed = await rate_limit_check(rate_key, settings.match_rate_limit, window_sec=60)
    if not allowed:
        # 룰 기반 폴백으로 응답 (HTTP 429 는 라우터에서 처리)
        selected, confidence, reason, meta = rule_based_payment_match(
            req.transaction.depositor_name,
            req.transaction.amount,
            [c.model_dump(by_alias=True) for c in req.candidates],
        )
        return PaymentMatchInferenceResponse(
            inferenceId=req.inference_id,
            selectedEnrollmentId=selected,
            confidence=confidence,
            reason=reason,
            fallbackUsed=True,
            metadata=meta,
        )

    # 캐시 확인
    cache_key = _cache_key(req)
    cached = await cache_get(cache_key)
    if cached:
        meta = AiMetadata(
            source=AiSource.cache,
            model_used=cached.get("model_used", "cached"),
            latency_ms=0,
            token_usage=TokenUsage(**cached.get("token_usage", {})),
            prompt_version=cached.get("prompt_version"),
        )
        return PaymentMatchInferenceResponse(
            inferenceId=req.inference_id,
            selectedEnrollmentId=cached.get("selectedEnrollmentId"),
            confidence=cached.get("confidence", 0.0),
            reason=cached.get("reason", ""),
            fallbackUsed=False,
            metadata=meta,
        )

    # LLM 호출
    prompt = build_payment_match_prompt(
        depositor_name=req.transaction.depositor_name,
        amount=req.transaction.amount,
        memo=req.transaction.memo,
        transacted_at=req.transaction.transacted_at,
        candidates=[c.model_dump(by_alias=True) for c in req.candidates],
    )

    fallback_used = False
    try:
        raw_text, metadata = await llm_client.invoke(
            system_prompt=prompt.system,
            user_prompt=prompt.user,
            temperature=prompt.temperature,
            timeout_ms=req.timeout_ms,
        )
        metadata.prompt_version = prompt.prompt_id
        parsed = json.loads(raw_text.strip())
        selected_id = parsed.get("selectedEnrollmentId")
        confidence = float(parsed.get("confidence", 0.0))
        reason = str(parsed.get("reason", ""))
    except (asyncio.TimeoutError, json.JSONDecodeError, Exception) as exc:
        logger.warning("LLM 호출/파싱 실패(%s), 룰 폴백 사용", type(exc).__name__)
        selected_id, confidence, reason, metadata = rule_based_payment_match(
            req.transaction.depositor_name,
            req.transaction.amount,
            [c.model_dump(by_alias=True) for c in req.candidates],
        )
        fallback_used = True

    # 캐시 저장 (폴백이 아닐 때만)
    if not fallback_used:
        await cache_set(
            cache_key,
            {
                "selectedEnrollmentId": selected_id,
                "confidence": confidence,
                "reason": reason,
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
            db, req.inference_id, req.instructor_id, "PAYMENT_MATCH_REASON", metadata, fallback_used
        )
        await upsert_usage(
            db,
            req.instructor_id,
            month,
            "PAYMENT_MATCH_REASON",
            metadata.token_usage.input_tokens,
            metadata.token_usage.output_tokens,
        )
        await usage_incr(
            req.instructor_id, month, metadata.token_usage.input_tokens, metadata.token_usage.output_tokens
        )
    except Exception as exc:
        logger.error("DB 영속화 실패 (무시): %s", exc)

    return PaymentMatchInferenceResponse(
        inferenceId=req.inference_id,
        selectedEnrollmentId=selected_id,
        confidence=confidence,
        reason=reason,
        fallbackUsed=fallback_used,
        metadata=metadata,
    )
