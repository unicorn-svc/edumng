"""입금 매칭 근거 라우터"""
from __future__ import annotations

from fastapi import APIRouter, Depends, Header, HTTPException, status
from sqlalchemy.ext.asyncio import AsyncSession

from database import get_db
from models.schemas import AiErrorResponse, PaymentMatchInferenceRequest, PaymentMatchInferenceResponse
from services.match_service import generate_payment_match

router = APIRouter(tags=["Inference"])


@router.post(
    "/infer/match",
    response_model=PaymentMatchInferenceResponse,
    responses={
        429: {"model": AiErrorResponse, "description": "Rate Limited"},
        503: {"description": "Fallback"},
    },
)
async def infer_match(
    request: PaymentMatchInferenceRequest,
    x_instructor_id: str | None = Header(default=None, alias="X-Instructor-Id"),
    db: AsyncSession = Depends(get_db),
) -> PaymentMatchInferenceResponse:
    """입금 매칭 근거 생성 — P1, Timeout 500ms"""
    # 헤더 instructorId 우선 (요청 body fallback)
    if x_instructor_id:
        request.instructor_id = x_instructor_id
    return await generate_payment_match(request, db)
