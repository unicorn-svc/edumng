"""AI 사용량 조회 라우터"""
from __future__ import annotations

from typing import Optional

from fastapi import APIRouter, Depends, Query
from sqlalchemy.ext.asyncio import AsyncSession

from database import get_db
from models.schemas import AiUsageResponse
from services.usage_service import get_usage

router = APIRouter(tags=["Usage"])


@router.get(
    "/usage/{instructor_id}",
    response_model=AiUsageResponse,
)
async def get_ai_usage(
    instructor_id: str,
    month: Optional[str] = Query(
        default=None,
        pattern=r"^\d{4}-\d{2}$",
        description="조회 월 (YYYY-MM). 없으면 현재 월.",
        example="2026-06",
    ),
    db: AsyncSession = Depends(get_db),
) -> AiUsageResponse:
    """강사별 AI 사용량·비용 한도 조회 — P1, Timeout 200ms"""
    return await get_usage(instructor_id, month, db)
