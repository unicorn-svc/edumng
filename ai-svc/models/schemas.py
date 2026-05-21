"""AI 서비스 요청/응답 Pydantic 스키마 — ai-svc-api.yaml 기준"""
from __future__ import annotations

from datetime import datetime
from enum import Enum
from typing import Optional

from pydantic import BaseModel, Field


# ---------------------------------------------------------------------------
# 공통
# ---------------------------------------------------------------------------


class AiSource(str, Enum):
    llm = "llm"
    cache = "cache"
    rule = "rule"
    parser = "parser"


class TokenUsage(BaseModel):
    input_tokens: int = 0
    output_tokens: int = 0


class AiMetadata(BaseModel):
    source: AiSource
    model_used: str
    latency_ms: int
    token_usage: TokenUsage
    prompt_version: Optional[str] = None


class AiErrorResponse(BaseModel):
    code: str
    message: str
    correlation_id: Optional[str] = None


class AiFallbackResponse(BaseModel):
    fallback_used: bool = True
    fallback_type: str  # CACHE | RULE | TEMPLATE
    message: str
    metadata: AiMetadata


# ---------------------------------------------------------------------------
# 입금 매칭 근거 — /infer/match
# ---------------------------------------------------------------------------


class PaymentTransaction(BaseModel):
    transaction_id: str = Field(alias="transactionId", serialization_alias="transactionId")
    depositor_name: str = Field(alias="depositorName", serialization_alias="depositorName")
    amount: int
    memo: Optional[str] = None
    transacted_at: Optional[str] = Field(
        default=None, alias="transactedAt", serialization_alias="transactedAt"
    )

    model_config = {"populate_by_name": True}


class EnrollmentCandidate(BaseModel):
    enrollment_id: str = Field(alias="enrollmentId", serialization_alias="enrollmentId")
    student_name: str = Field(alias="studentName", serialization_alias="studentName")
    depositor_name: str = Field(alias="depositorName", serialization_alias="depositorName")
    expected_amount: int = Field(
        alias="expectedAmount", serialization_alias="expectedAmount"
    )

    model_config = {"populate_by_name": True}


class PaymentMatchInferenceRequest(BaseModel):
    inference_id: str = Field(alias="inferenceId", serialization_alias="inferenceId")
    instructor_id: str = Field(alias="instructorId", serialization_alias="instructorId")
    timeout_ms: int = Field(default=500, alias="timeoutMs", serialization_alias="timeoutMs")
    transaction: PaymentTransaction
    candidates: list[EnrollmentCandidate]

    model_config = {"populate_by_name": True}


class PaymentMatchInferenceResponse(BaseModel):
    inference_id: str = Field(alias="inferenceId", serialization_alias="inferenceId")
    selected_enrollment_id: Optional[str] = Field(
        default=None,
        alias="selectedEnrollmentId",
        serialization_alias="selectedEnrollmentId",
    )
    confidence: float
    reason: str
    fallback_used: bool = Field(
        default=False, alias="fallbackUsed", serialization_alias="fallbackUsed"
    )
    metadata: AiMetadata

    model_config = {"populate_by_name": True}


# ---------------------------------------------------------------------------
# 소개페이지 초안 — /content/course-pages
# ---------------------------------------------------------------------------


class CourseContext(BaseModel):
    title: str
    price: int
    capacity: int
    schedule_summary: str = Field(
        alias="scheduleSummary", serialization_alias="scheduleSummary"
    )

    model_config = {"populate_by_name": True}


class CurriculumSession(BaseModel):
    session_no: int = Field(alias="sessionNo", serialization_alias="sessionNo")
    topic: str
    learning_goal: str = Field(alias="learningGoal", serialization_alias="learningGoal")
    day_label: Optional[str] = Field(
        default=None, alias="dayLabel", serialization_alias="dayLabel"
    )
    detail: Optional[str] = None
    practice: Optional[str] = None
    duration_min: Optional[int] = Field(
        default=None, alias="durationMin", serialization_alias="durationMin"
    )

    model_config = {"populate_by_name": True}


class CurriculumBasicInfo(BaseModel):
    title: Optional[str] = None
    education_goal: Optional[str] = Field(
        default=None, alias="educationGoal", serialization_alias="educationGoal"
    )
    target_audience: Optional[str] = Field(
        default=None, alias="targetAudience", serialization_alias="targetAudience"
    )
    prerequisite: Optional[str] = None
    session_count: Optional[int] = Field(
        default=None, alias="sessionCount", serialization_alias="sessionCount"
    )
    total_duration_hours: Optional[float] = Field(
        default=None, alias="totalDurationHours", serialization_alias="totalDurationHours"
    )
    keywords: list[str] = Field(default_factory=list)

    model_config = {"populate_by_name": True}


class InstructorProfileContext(BaseModel):
    display_name: str = Field(alias="displayName", serialization_alias="displayName")
    career_summary: str = Field(alias="careerSummary", serialization_alias="careerSummary")
    proof_points: list[str] = Field(
        default_factory=list, alias="proofPoints", serialization_alias="proofPoints"
    )

    model_config = {"populate_by_name": True}


class CoursePageDraftRequest(BaseModel):
    request_id: str = Field(alias="requestId", serialization_alias="requestId")
    instructor_id: str = Field(alias="instructorId", serialization_alias="instructorId")
    course: CourseContext
    curriculum: list[CurriculumSession]
    instructor_profile: InstructorProfileContext = Field(
        alias="instructorProfile", serialization_alias="instructorProfile"
    )

    model_config = {"populate_by_name": True}


class DraftStatus(str, Enum):
    QUEUED = "QUEUED"
    COMPLETED = "COMPLETED"
    FALLBACK = "FALLBACK"


class CoursePageDraft(BaseModel):
    draft_no: int = Field(alias="draftNo", serialization_alias="draftNo")
    headline: str
    body: str
    target_audience: str = Field(
        alias="targetAudience", serialization_alias="targetAudience"
    )

    model_config = {"populate_by_name": True}


class CoursePageDraftResponse(BaseModel):
    request_id: str = Field(alias="requestId", serialization_alias="requestId")
    status: DraftStatus
    drafts: list[CoursePageDraft]
    metadata: AiMetadata

    model_config = {"populate_by_name": True}


# ---------------------------------------------------------------------------
# 커리큘럼 파싱 — /parse/curriculum
# ---------------------------------------------------------------------------


class CurriculumParseRequest(BaseModel):
    file_id: str = Field(alias="fileId", serialization_alias="fileId")
    instructor_id: str = Field(alias="instructorId", serialization_alias="instructorId")
    expected_template: Optional[str] = Field(
        default=None, alias="expectedTemplate", serialization_alias="expectedTemplate"
    )

    model_config = {"populate_by_name": True}


class ParseStatus(str, Enum):
    COMPLETED = "COMPLETED"
    NEEDS_MANUAL_INPUT = "NEEDS_MANUAL_INPUT"


class CurriculumParseResponse(BaseModel):
    file_id: str = Field(alias="fileId", serialization_alias="fileId")
    parse_status: ParseStatus = Field(
        alias="parseStatus", serialization_alias="parseStatus"
    )
    basic_info: Optional[CurriculumBasicInfo] = Field(
        default=None, alias="basicInfo", serialization_alias="basicInfo"
    )
    sessions: list[CurriculumSession]
    warnings: list[str] = Field(default_factory=list)
    metadata: AiMetadata

    model_config = {"populate_by_name": True}


# ---------------------------------------------------------------------------
# 피드백 — /feedback/inferences
# ---------------------------------------------------------------------------


class FeedbackFeature(str, Enum):
    PAYMENT_MATCH_REASON = "PAYMENT_MATCH_REASON"
    COURSE_PAGE_COPY = "COURSE_PAGE_COPY"
    CURRICULUM_PARSE = "CURRICULUM_PARSE"


class FeedbackRating(str, Enum):
    HELPFUL = "HELPFUL"
    NOT_HELPFUL = "NOT_HELPFUL"
    WRONG = "WRONG"


class InferenceFeedbackRequest(BaseModel):
    inference_id: str = Field(alias="inferenceId", serialization_alias="inferenceId")
    feature: FeedbackFeature
    rating: FeedbackRating
    corrected_text: Optional[str] = Field(
        default=None, alias="correctedText", serialization_alias="correctedText"
    )
    submitted_by: Optional[str] = Field(
        default=None, alias="submittedBy", serialization_alias="submittedBy"
    )

    model_config = {"populate_by_name": True}


class InferenceFeedbackResponse(BaseModel):
    feedback_id: str = Field(alias="feedbackId", serialization_alias="feedbackId")
    stored: bool
    prompt_version_pinned: Optional[str] = Field(
        default=None,
        alias="promptVersionPinned",
        serialization_alias="promptVersionPinned",
    )

    model_config = {"populate_by_name": True}


# ---------------------------------------------------------------------------
# 사용량 — /usage/{instructorId}
# ---------------------------------------------------------------------------


class AiUsageResponse(BaseModel):
    instructor_id: str = Field(alias="instructorId", serialization_alias="instructorId")
    month: str
    request_count: int = Field(
        default=0, alias="requestCount", serialization_alias="requestCount"
    )
    token_usage: TokenUsage = Field(
        alias="tokenUsage", serialization_alias="tokenUsage"
    )
    estimated_cost_krw: int = Field(
        default=0, alias="estimatedCostKrw", serialization_alias="estimatedCostKrw"
    )
    limit_exceeded: bool = Field(
        default=False, alias="limitExceeded", serialization_alias="limitExceeded"
    )

    model_config = {"populate_by_name": True}
