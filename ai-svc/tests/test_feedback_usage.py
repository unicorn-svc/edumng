"""피드백·사용량 API 테스트"""
from __future__ import annotations

from unittest.mock import AsyncMock, patch

import pytest

pytestmark = pytest.mark.asyncio

FEEDBACK_REQUEST = {
    "inferenceId": "inf_match_20260601_001",
    "feature": "PAYMENT_MATCH_REASON",
    "rating": "HELPFUL",
    "correctedText": None,
    "submittedBy": "inst_yet_001",
}


async def test_feedback_submit_success(client):
    """피드백 저장 성공 — 201 반환"""
    from models.schemas import InferenceFeedbackResponse

    mock_response = InferenceFeedbackResponse(
        feedbackId="fb_test_001",
        stored=True,
        promptVersionPinned=None,
    )
    with patch("services.feedback_service.save_feedback", AsyncMock(return_value=mock_response)):
        res = await client.post(
            "/api/v1/internal/feedback/inferences",
            json=FEEDBACK_REQUEST,
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 201
    body = res.json()
    assert body["feedbackId"] == "fb_test_001"
    assert body["stored"] is True


async def test_feedback_wrong_rating_returns_pinned_version(client):
    """WRONG 피드백 시 프롬프트 버전 고정 반환"""
    from models.schemas import InferenceFeedbackResponse

    mock_response = InferenceFeedbackResponse(
        feedbackId="fb_wrong_001",
        stored=True,
        promptVersionPinned="match-reason-v2",
    )
    wrong_req = {**FEEDBACK_REQUEST, "rating": "WRONG"}
    with patch("services.feedback_service.save_feedback", AsyncMock(return_value=mock_response)):
        res = await client.post(
            "/api/v1/internal/feedback/inferences",
            json=wrong_req,
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 201
    body = res.json()
    assert body["promptVersionPinned"] == "match-reason-v2"


async def test_usage_get_current_month(client):
    """사용량 조회 — 현재 월 기본값"""
    from models.schemas import AiUsageResponse, TokenUsage

    mock_usage = AiUsageResponse(
        instructorId="inst_yet_001",
        month="2026-06",
        requestCount=42,
        tokenUsage=TokenUsage(input_tokens=5000, output_tokens=1500),
        estimatedCostKrw=14250,
        limitExceeded=False,
    )
    with patch("routers.usage.get_usage", AsyncMock(return_value=mock_usage)):
        res = await client.get(
            "/api/v1/internal/usage/inst_yet_001",
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 200
    body = res.json()
    assert body["instructorId"] == "inst_yet_001"
    assert body["requestCount"] == 42
    assert body["limitExceeded"] is False


async def test_usage_get_specific_month(client):
    """사용량 조회 — 특정 월 파라미터"""
    from models.schemas import AiUsageResponse, TokenUsage

    mock_usage = AiUsageResponse(
        instructorId="inst_yet_001",
        month="2026-05",
        requestCount=10,
        tokenUsage=TokenUsage(input_tokens=1000, output_tokens=300),
        estimatedCostKrw=2850,
        limitExceeded=False,
    )
    with patch("routers.usage.get_usage", AsyncMock(return_value=mock_usage)):
        res = await client.get(
            "/api/v1/internal/usage/inst_yet_001?month=2026-05",
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 200
    body = res.json()
    assert body["month"] == "2026-05"


async def test_usage_invalid_month_format(client):
    """잘못된 월 형식 — 422 반환"""
    res = await client.get(
        "/api/v1/internal/usage/inst_yet_001?month=2026/06",
        headers={"Authorization": "Bearer test-token"},
    )
    assert res.status_code == 422
