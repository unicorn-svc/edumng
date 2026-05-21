"""소개페이지 초안 생성 라우터"""
from __future__ import annotations

from fastapi import APIRouter, Depends, Header, status
from sqlalchemy.ext.asyncio import AsyncSession

from database import get_db
from models.schemas import AiErrorResponse, CoursePageDraftRequest, CoursePageDraftResponse
from services.course_page_service import generate_course_page_drafts

router = APIRouter(tags=["Content"])


@router.post(
    "/content/course-pages",
    response_model=CoursePageDraftResponse,
    status_code=status.HTTP_202_ACCEPTED,
    responses={
        429: {"model": AiErrorResponse, "description": "Rate Limited"},
        503: {"description": "Fallback"},
    },
)
async def generate_course_pages(
    request: CoursePageDraftRequest,
    x_instructor_id: str | None = Header(default=None, alias="X-Instructor-Id"),
    db: AsyncSession = Depends(get_db),
) -> CoursePageDraftResponse:
    """강좌 소개페이지 초안 3안 생성 — P1, Timeout 3s"""
    if x_instructor_id:
        request.instructor_id = x_instructor_id
    return await generate_course_page_drafts(request, db)
