"""AI 추론 결과 / 피드백 / 사용량 레포지토리"""
from __future__ import annotations

import logging
import uuid
from datetime import datetime, timezone

from sqlalchemy import func, select, text, update
from sqlalchemy.dialects.postgresql import insert as pg_insert
from sqlalchemy.ext.asyncio import AsyncSession

from models.orm import AiUsageRecord, InferenceFeedback, InferenceResult, PromptTemplate
from models.schemas import AiMetadata, FeedbackFeature, FeedbackRating, InferenceFeedbackResponse

logger = logging.getLogger(__name__)


# ---------------------------------------------------------------------------
# InferenceResult
# ---------------------------------------------------------------------------


async def save_inference_result(
    db: AsyncSession,
    inference_id: str,
    instructor_id: str,
    feature: str,
    metadata: AiMetadata,
    fallback_used: bool = False,
) -> None:
    row = InferenceResult(
        inference_id=inference_id,
        instructor_id=instructor_id,
        feature=feature,
        model_used=metadata.model_used,
        prompt_version=metadata.prompt_version,
        source=metadata.source.value,
        input_tokens=metadata.token_usage.input_tokens,
        output_tokens=metadata.token_usage.output_tokens,
        latency_ms=metadata.latency_ms,
        fallback_used=fallback_used,
    )
    db.add(row)
    await db.commit()


# ---------------------------------------------------------------------------
# InferenceFeedback
# ---------------------------------------------------------------------------


async def save_feedback(
    db: AsyncSession,
    inference_id: str,
    feature: FeedbackFeature,
    rating: FeedbackRating,
    corrected_text: str | None,
    submitted_by: str | None,
) -> InferenceFeedbackResponse:
    feedback_id = f"fb_{uuid.uuid4().hex[:16]}"
    pinned_version: str | None = None

    # WRONG 비율 조회 — 최근 100건 기준
    wrong_rate = await _calc_wrong_rate(db, feature.value)
    if wrong_rate > 0.05:
        pinned_version = await _get_stable_version(db, feature.value)
        logger.warning(
            "WRONG 비율 %.1f%% 초과 — feature=%s stable=%s",
            wrong_rate * 100,
            feature.value,
            pinned_version,
        )

    row = InferenceFeedback(
        feedback_id=feedback_id,
        inference_id=inference_id,
        feature=feature.value,
        rating=rating.value,
        corrected_text=corrected_text,
        submitted_by=submitted_by,
        prompt_version_pinned=pinned_version,
    )
    db.add(row)
    await db.commit()
    return InferenceFeedbackResponse(
        feedbackId=feedback_id,
        stored=True,
        promptVersionPinned=pinned_version,
    )


async def _calc_wrong_rate(db: AsyncSession, feature: str) -> float:
    """최근 100건 피드백 중 WRONG 비율 계산"""
    try:
        result = await db.execute(
            select(
                func.count().filter(InferenceFeedback.rating == "WRONG").label("wrong"),
                func.count().label("total"),
            ).where(InferenceFeedback.feature == feature)
            .order_by(InferenceFeedback.id.desc())
            .limit(100)
        )
        row = result.one_or_none()
        if row is None or row.total == 0:
            return 0.0
        return row.wrong / row.total
    except Exception as exc:
        logger.error("WRONG 비율 계산 실패: %s", exc)
        await db.rollback()
        return 0.0


async def _get_stable_version(db: AsyncSession, feature: str) -> str | None:
    """regression_passed=True 인 최신 비활성 프롬프트 버전 반환"""
    try:
        result = await db.execute(
            select(PromptTemplate.version)
            .where(
                PromptTemplate.feature == feature,
                PromptTemplate.regression_passed.is_(True),
                PromptTemplate.active.is_(False),
            )
            .order_by(PromptTemplate.created_at.desc())
            .limit(1)
        )
        row = result.scalar_one_or_none()
        return row
    except Exception as exc:
        logger.error("stable 버전 조회 실패: %s", exc)
        await db.rollback()
        return None


# ---------------------------------------------------------------------------
# AiUsageRecord
# ---------------------------------------------------------------------------


async def upsert_usage(
    db: AsyncSession,
    instructor_id: str,
    month: str,
    feature: str,
    input_tokens: int,
    output_tokens: int,
) -> None:
    """upsert — 동일 (instructor_id, month, feature) 행이 있으면 누적"""
    stmt = (
        pg_insert(AiUsageRecord)
        .values(
            instructor_id=instructor_id,
            month=month,
            feature=feature,
            request_count=1,
            input_tokens=input_tokens,
            output_tokens=output_tokens,
            updated_at=datetime.now(timezone.utc),
        )
        .on_conflict_do_update(
            constraint="uq_usage_instructor_month_feature",
            set_={
                "request_count": AiUsageRecord.request_count + 1,
                "input_tokens": AiUsageRecord.input_tokens + input_tokens,
                "output_tokens": AiUsageRecord.output_tokens + output_tokens,
                "updated_at": datetime.now(timezone.utc),
            },
        )
    )
    await db.execute(stmt)
    await db.commit()


async def get_usage_by_month(
    db: AsyncSession,
    instructor_id: str,
    month: str,
) -> dict:
    """월별 사용량 집계 — feature 합산"""
    result = await db.execute(
        select(
            func.sum(AiUsageRecord.request_count).label("request_count"),
            func.sum(AiUsageRecord.input_tokens).label("input_tokens"),
            func.sum(AiUsageRecord.output_tokens).label("output_tokens"),
        ).where(
            AiUsageRecord.instructor_id == instructor_id,
            AiUsageRecord.month == month,
        )
    )
    row = result.one_or_none()
    return {
        "request_count": int(row.request_count or 0),
        "input_tokens": int(row.input_tokens or 0),
        "output_tokens": int(row.output_tokens or 0),
    }
