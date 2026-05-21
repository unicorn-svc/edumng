"""폴백 전략 — LLM 장애 시 룰 기반 / 템플릿 기반 응답 생성"""
from __future__ import annotations

import time

from models.schemas import (
    AiMetadata,
    AiSource,
    CoursePageDraft,
    CurriculumSession,
    DraftStatus,
    ParseStatus,
    TokenUsage,
)


def _empty_meta(source: AiSource = AiSource.rule, latency_ms: int = 0) -> AiMetadata:
    return AiMetadata(
        source=source,
        model_used="fallback",
        latency_ms=latency_ms,
        token_usage=TokenUsage(),
    )


# ---------------------------------------------------------------------------
# 입금 매칭 룰 기반 폴백
# ---------------------------------------------------------------------------


def rule_based_payment_match(
    depositor_name: str,
    amount: int,
    candidates: list[dict],
) -> tuple[str | None, float, str, AiMetadata]:
    """
    간단한 룰로 최선 후보 선택.
    반환: (selected_enrollment_id, confidence, reason, metadata)
    """
    start = time.monotonic()
    best_id: str | None = None
    best_score = 0.0
    best_reason = "자동 매칭에 실패함. 수동 확인이 필요함."

    for c in candidates:
        score = 0.0
        reasons = []

        # 입금자명 일치
        if c.get("depositorName", "") == depositor_name:
            score += 0.5
            reasons.append("입금자명 일치")
        elif depositor_name in c.get("studentName", ""):
            score += 0.3
            reasons.append("신청자명 부분 일치")

        # 금액 일치
        if c.get("expectedAmount", 0) == amount:
            score += 0.4
            reasons.append("금액 일치")

        if score > best_score:
            best_score = score
            best_id = c.get("enrollmentId")
            best_reason = ", ".join(reasons) + "함" if reasons else "근거 없음"

    # 신뢰도 낮으면 null 반환
    if best_score < 0.4:
        best_id = None
        best_reason = "일치 근거가 충분하지 않아 수동 확인이 필요함."

    latency_ms = int((time.monotonic() - start) * 1000)
    meta = _empty_meta(AiSource.rule, latency_ms)
    return best_id, round(best_score, 2), best_reason, meta


# ---------------------------------------------------------------------------
# 소개페이지 템플릿 폴백
# ---------------------------------------------------------------------------


def template_course_page_drafts(
    course_title: str,
    schedule_summary: str,
    instructor_name: str,
) -> tuple[list[CoursePageDraft], AiMetadata]:
    drafts = [
        CoursePageDraft(
            draftNo=1,
            headline=f"{course_title} — 실습 중심 Zoom 라이브 강의",
            body=f"{instructor_name}와 함께하는 {course_title}. {schedule_summary} 일정으로 진행됩니다. "
                 "실시간 Q&A와 실습으로 빠르게 배울 수 있습니다.",
            targetAudience="처음 시작하는 분도 따라올 수 있는 입문자",
        ),
        CoursePageDraft(
            draftNo=2,
            headline=f"지금 바로 시작하는 {course_title}",
            body=f"{schedule_summary} 일정으로 {instructor_name}와 함께 배웁니다. "
                 "매 회차 실습 과제로 실력을 쌓을 수 있습니다.",
            targetAudience="바쁜 직장인을 위한 짧고 집중적인 과정",
        ),
        CoursePageDraft(
            draftNo=3,
            headline=f"{course_title}: 강사와 함께 완성하는 실전 스킬",
            body=f"Zoom 라이브로 진행되는 {course_title}. {instructor_name}이 직접 피드백합니다. "
                 f"{schedule_summary} 동안 집중적으로 배울 수 있습니다.",
            targetAudience="현장에서 바로 쓸 수 있는 스킬을 원하는 분",
        ),
    ]
    return drafts, _empty_meta(AiSource.rule)


# ---------------------------------------------------------------------------
# 커리큘럼 파싱 폴백
# ---------------------------------------------------------------------------


def fallback_curriculum_sessions(rows: list[dict]) -> tuple[list[CurriculumSession], list[str], AiMetadata]:
    """파싱 실패 행을 기본값으로 채워 반환"""
    sessions = []
    warnings = ["LLM 보조 정규화 실패 — 기본값으로 대체함"]
    for i, row in enumerate(rows):
        sessions.append(
            CurriculumSession(
                sessionNo=row.get("sessionNo", i + 1),
                topic=row.get("topic", f"{i + 1}회차"),
                learningGoal=row.get("learningGoal", "학습 목표를 수동으로 입력해 주세요."),
            )
        )
    return sessions, warnings, _empty_meta(AiSource.rule)
