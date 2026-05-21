"""커리큘럼 파싱 라우터"""
from __future__ import annotations

from fastapi import APIRouter, Depends, Header
from sqlalchemy.ext.asyncio import AsyncSession

from database import get_db
from models.schemas import AiErrorResponse, CurriculumParseRequest, CurriculumParseResponse
from services.curriculum_service import parse_curriculum

router = APIRouter(tags=["Parser"])


@router.post(
    "/parse/curriculum",
    response_model=CurriculumParseResponse,
    responses={
        422: {"model": AiErrorResponse, "description": "Validation Error"},
    },
)
async def parse_curriculum_route(
    request: CurriculumParseRequest,
    x_instructor_id: str | None = Header(default=None, alias="X-Instructor-Id"),
    db: AsyncSession = Depends(get_db),
) -> CurriculumParseResponse:
    """커리큘럼 엑셀 구조화 JSON 변환 — P1, Timeout 2s"""
    if x_instructor_id:
        request.instructor_id = x_instructor_id
    return await parse_curriculum(request, db)
