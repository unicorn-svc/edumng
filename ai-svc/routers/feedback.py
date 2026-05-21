"""AI 추론 피드백 라우터"""
from __future__ import annotations

from fastapi import APIRouter, Depends, Header, status
from sqlalchemy.ext.asyncio import AsyncSession

from database import get_db
from models.schemas import InferenceFeedbackRequest, InferenceFeedbackResponse
from services.feedback_service import submit_feedback

router = APIRouter(tags=["Feedback"])


@router.post(
    "/feedback/inferences",
    response_model=InferenceFeedbackResponse,
    status_code=status.HTTP_201_CREATED,
)
async def record_inference_feedback(
    request: InferenceFeedbackRequest,
    db: AsyncSession = Depends(get_db),
) -> InferenceFeedbackResponse:
    """AI 추론 결과 피드백 적재 — P1, Timeout 200ms"""
    return await submit_feedback(request, db)
