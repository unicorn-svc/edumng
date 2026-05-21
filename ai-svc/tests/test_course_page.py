"""소개페이지 초안 생성 API 테스트"""
from __future__ import annotations

from unittest.mock import AsyncMock, patch

import pytest

pytestmark = pytest.mark.asyncio

COURSE_REQUEST = {
    "requestId": "ai_copy_20260601_001",
    "instructorId": "inst_yet_001",
    "course": {
        "title": "AI 업무자동화 기초",
        "price": 79000,
        "capacity": 30,
        "scheduleSummary": "2주간 총 4회, 매주 수·금 20시",
    },
    "curriculum": [
        {"sessionNo": 1, "topic": "반복 업무 자동화 개요", "learningGoal": "자동화 후보를 찾음"},
        {"sessionNo": 2, "topic": "노코드 자동화 도구 실습", "learningGoal": "첫 워크플로우 구성"},
    ],
    "instructorProfile": {
        "displayName": "이해경 강사",
        "careerSummary": "AI 업무자동화 교육 5년",
        "proofPoints": ["실무 템플릿 20종 제공", "수강 만족도 4.8"],
    },
}


async def test_course_page_llm_success(client, mock_llm_course_page_response):
    """LLM 정상 응답 시 초안 3안 반환"""
    raw_text, meta = mock_llm_course_page_response
    with (
        patch("services.course_page_service.llm_client.invoke", AsyncMock(return_value=(raw_text, meta))),
        patch("services.course_page_service.save_inference_result", AsyncMock()),
        patch("services.course_page_service.upsert_usage", AsyncMock()),
    ):
        res = await client.post(
            "/api/v1/internal/content/course-pages",
            json=COURSE_REQUEST,
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 202
    body = res.json()
    assert body["requestId"] == "ai_copy_20260601_001"
    assert body["status"] == "COMPLETED"
    assert isinstance(body["drafts"], list)
    assert len(body["drafts"]) == 3
    for draft in body["drafts"]:
        assert "headline" in draft
        assert "body" in draft
        assert "targetAudience" in draft


async def test_course_page_fallback_on_llm_error(client):
    """LLM 장애 시 템플릿 폴백 — status=FALLBACK"""
    with (
        patch(
            "services.course_page_service.llm_client.invoke",
            AsyncMock(side_effect=Exception("LLM unavailable")),
        ),
        patch("services.course_page_service.save_inference_result", AsyncMock()),
        patch("services.course_page_service.upsert_usage", AsyncMock()),
    ):
        res = await client.post(
            "/api/v1/internal/content/course-pages",
            json=COURSE_REQUEST,
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 202
    body = res.json()
    assert body["status"] == "FALLBACK"
    assert len(body["drafts"]) == 3


async def test_course_page_cache_hit(client):
    """캐시 적중 시 LLM 호출 없이 즉시 반환 — source=cache"""
    cached = {
        "drafts": [
            {"draftNo": 1, "headline": "캐시 헤드라인1", "body": "캐시 바디1", "targetAudience": "캐시 대상1"},
            {"draftNo": 2, "headline": "캐시 헤드라인2", "body": "캐시 바디2", "targetAudience": "캐시 대상2"},
            {"draftNo": 3, "headline": "캐시 헤드라인3", "body": "캐시 바디3", "targetAudience": "캐시 대상3"},
        ],
        "model_used": "cached",
        "token_usage": {"input_tokens": 0, "output_tokens": 0},
        "prompt_version": "course-page-copy-v1.0",
    }
    with patch("services.course_page_service.cache_get", AsyncMock(return_value=cached)):
        res = await client.post(
            "/api/v1/internal/content/course-pages",
            json=COURSE_REQUEST,
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 202
    body = res.json()
    assert body["metadata"]["source"] == "cache"
    assert body["status"] == "COMPLETED"
