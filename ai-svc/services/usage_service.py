"""AI 사용량·비용 한도 조회 서비스"""
from __future__ import annotations

import logging
import time
from datetime import datetime, timezone

from sqlalchemy.ext.asyncio import AsyncSession

from cache.redis_client import usage_get
from config import settings
from models.schemas import AiUsageResponse, TokenUsage
from repositories.inference_repo import get_usage_by_month

logger = logging.getLogger(__name__)


def _estimate_cost(input_tokens: int, output_tokens: int) -> int:
    cost = (
        (input_tokens / 1000) * settings.ai_pricing_input_krw_per_1k
        + (output_tokens / 1000) * settings.ai_pricing_output_krw_per_1k
    )
    return int(cost)


def _current_month() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m")


async def get_usage(
    instructor_id: str,
    month: str | None,
    db: AsyncSession,
) -> AiUsageResponse:
    target_month = month or _current_month()

    # Redis 캐시 우선 조회
    redis_data = await usage_get(instructor_id, target_month)
    if redis_data:
        request_count = redis_data["request_count"]
        input_tokens = redis_data["input_tokens"]
        output_tokens = redis_data["output_tokens"]
        source = "redis"
    else:
        # DB fallback
        try:
            db_data = await get_usage_by_month(db, instructor_id, target_month)
            request_count = db_data["request_count"]
            input_tokens = db_data["input_tokens"]
            output_tokens = db_data["output_tokens"]
            source = "db"
        except Exception as exc:
            logger.error("사용량 DB 조회 실패 (기본값 반환): %s", exc)
            request_count = 0
            input_tokens = 0
            output_tokens = 0
            source = "default"

    estimated_cost = _estimate_cost(input_tokens, output_tokens)
    limit_exceeded = estimated_cost >= settings.ai_monthly_budget_krw

    logger.debug(
        "사용량 조회: instructor=%s month=%s source=%s requests=%d cost_krw=%d",
        instructor_id, target_month, source, request_count, estimated_cost,
    )

    return AiUsageResponse(
        instructorId=instructor_id,
        month=target_month,
        requestCount=request_count,
        tokenUsage=TokenUsage(input_tokens=input_tokens, output_tokens=output_tokens),
        estimatedCostKrw=estimated_cost,
        limitExceeded=limit_exceeded,
    )
