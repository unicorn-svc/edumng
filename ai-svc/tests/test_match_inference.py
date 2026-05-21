"""입금 매칭 근거 생성 API 테스트"""
from __future__ import annotations

import json
from unittest.mock import AsyncMock, patch

import pytest
import pytest_asyncio

pytestmark = pytest.mark.asyncio


MATCH_REQUEST = {
    "inferenceId": "inf_match_20260601_001",
    "instructorId": "inst_yet_001",
    "timeoutMs": 500,
    "transaction": {
        "transactionId": "bank_tx_987654321",
        "depositorName": "김수강",
        "amount": 79000,
        "memo": "AI자동화기초",
        "transactedAt": "2026-06-01T11:58:00+09:00",
    },
    "candidates": [
        {
            "enrollmentId": "enr_20260601_001",
            "studentName": "김수강",
            "depositorName": "김수강",
            "expectedAmount": 79000,
        }
    ],
}


async def test_match_llm_success(client, mock_llm_match_response):
    """LLM 정상 응답 시 추론 결과 반환"""
    raw_text, meta = mock_llm_match_response
    with (
        patch("services.match_service.llm_client.invoke", AsyncMock(return_value=(raw_text, meta))),
        patch("services.match_service.save_inference_result", AsyncMock()),
        patch("services.match_service.upsert_usage", AsyncMock()),
    ):
        res = await client.post(
            "/api/v1/internal/infer/match",
            json=MATCH_REQUEST,
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 200
    body = res.json()
    assert body["inferenceId"] == "inf_match_20260601_001"
    assert body["selectedEnrollmentId"] == "enr_20260601_001"
    assert body["confidence"] == 0.94
    assert "일치" in body["reason"]
    assert body["fallbackUsed"] is False
    assert body["metadata"]["source"] == "llm"


async def test_match_llm_timeout_uses_rule_fallback(client):
    """LLM timeout 시 룰 기반 폴백 응답"""
    import asyncio
    with (
        patch("services.match_service.llm_client.invoke", AsyncMock(side_effect=asyncio.TimeoutError())),
        patch("services.match_service.save_inference_result", AsyncMock()),
        patch("services.match_service.upsert_usage", AsyncMock()),
    ):
        res = await client.post(
            "/api/v1/internal/infer/match",
            json=MATCH_REQUEST,
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 200
    body = res.json()
    assert body["fallbackUsed"] is True
    assert body["metadata"]["source"] == "rule"


async def test_match_cache_hit(client):
    """캐시 적중 시 LLM 호출 없이 반환"""
    cached_value = {
        "selectedEnrollmentId": "enr_20260601_001",
        "confidence": 0.94,
        "reason": "캐시 응답",
        "model_used": "cached",
        "token_usage": {"input_tokens": 0, "output_tokens": 0},
        "prompt_version": "payment-match-reason-v1.0",
    }
    with patch("services.match_service.cache_get", AsyncMock(return_value=cached_value)):
        res = await client.post(
            "/api/v1/internal/infer/match",
            json=MATCH_REQUEST,
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 200
    body = res.json()
    assert body["metadata"]["source"] == "cache"
    assert body["selectedEnrollmentId"] == "enr_20260601_001"


async def test_match_json_parse_failure_uses_fallback(client):
    """LLM JSON 파싱 실패 시 룰 폴백"""
    from models.schemas import AiMetadata, AiSource, TokenUsage
    bad_meta = AiMetadata(
        source=AiSource.llm,
        model_used="llama-3.3-70b-versatile",
        latency_ms=100,
        token_usage=TokenUsage(),
    )
    with (
        patch("services.match_service.llm_client.invoke", AsyncMock(return_value=("invalid json {{", bad_meta))),
        patch("services.match_service.save_inference_result", AsyncMock()),
        patch("services.match_service.upsert_usage", AsyncMock()),
    ):
        res = await client.post(
            "/api/v1/internal/infer/match",
            json=MATCH_REQUEST,
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 200
    body = res.json()
    assert body["fallbackUsed"] is True
