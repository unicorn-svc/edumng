"""AI 추론 피드백 서비스"""
from __future__ import annotations

import logging

from sqlalchemy.ext.asyncio import AsyncSession

from models.schemas import InferenceFeedbackRequest, InferenceFeedbackResponse
from repositories.inference_repo import save_feedback

logger = logging.getLogger(__name__)


async def submit_feedback(
    req: InferenceFeedbackRequest,
    db: AsyncSession,
) -> InferenceFeedbackResponse:
    return await save_feedback(
        db=db,
        inference_id=req.inference_id,
        feature=req.feature,
        rating=req.rating,
        corrected_text=req.corrected_text,
        submitted_by=req.submitted_by,
    )
