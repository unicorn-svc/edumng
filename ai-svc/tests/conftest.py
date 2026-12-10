"""pytest 공통 픽스처"""
from __future__ import annotations

import contextlib
import json

import pytest
import pytest_asyncio
from httpx import ASGITransport, AsyncClient
from unittest.mock import AsyncMock, patch

from models.schemas import AiMetadata, AiSource, TokenUsage


@pytest_asyncio.fixture
async def client():
    """FastAPI 테스트 클라이언트 — DB/Redis/LLM 전체 mock"""
    from main import app

    mock_db = AsyncMock()

    async def mock_get_db():
        yield mock_db

    patches = [
        patch("database.get_db", mock_get_db),
        # match_service 내부 cache/rate 함수
        patch("services.match_service.cache_get", AsyncMock(return_value=None)),
        patch("services.match_service.cache_set", AsyncMock()),
        patch("services.match_service.rate_limit_check", AsyncMock(return_value=True)),
        patch("services.match_service.usage_incr", AsyncMock()),
        patch("services.match_service.save_inference_result", AsyncMock()),
        patch("services.match_service.upsert_usage", AsyncMock()),
        # course_page_service 내부
        patch("services.course_page_service.cache_get", AsyncMock(return_value=None)),
        patch("services.course_page_service.cache_set", AsyncMock()),
        patch("services.course_page_service.rate_limit_check", AsyncMock(return_value=True)),
        patch("services.course_page_service.usage_incr", AsyncMock()),
        patch("services.course_page_service.save_inference_result", AsyncMock()),
        patch("services.course_page_service.upsert_usage", AsyncMock()),
        # curriculum_service 내부
        patch("services.curriculum_service.rate_limit_check", AsyncMock(return_value=True)),
        patch("services.curriculum_service.usage_incr", AsyncMock()),
        patch("services.curriculum_service.save_inference_result", AsyncMock()),
        patch("services.curriculum_service.upsert_usage", AsyncMock()),
        # usage_service 내부
        patch("services.usage_service.usage_get", AsyncMock(return_value=None)),
        # health router
        patch("cache.redis_client.redis_ping", AsyncMock(return_value=True)),
        # health 라우터는 redis_ping을 직접 import하므로 사용 위치도 패치
        patch("routers.health.redis_ping", AsyncMock(return_value=True)),
        patch("routers.health._db_ping", AsyncMock(return_value=True)),
        # LLM ping — 인스턴스 메서드 패치
        patch.object(__import__("clients.llm_client", fromlist=["llm_client"]).llm_client, "ping", AsyncMock(return_value=True)),
        # lifespan hooks
        patch("database.init_db", AsyncMock()),
        patch("cache.redis_client.close_redis", AsyncMock()),
    ]

    with contextlib.ExitStack() as stack:
        for p in patches:
            stack.enter_context(p)
        async with AsyncClient(
            transport=ASGITransport(app=app), base_url="http://test"
        ) as ac:
            yield ac


@pytest.fixture
def mock_llm_match_response():
    response_json = json.dumps({
        "selectedEnrollmentId": "enr_20260601_001",
        "confidence": 0.94,
        "reason": "신청자명, 입금자명, 금액이 모두 일치함",
    })
    meta = AiMetadata(
        source=AiSource.llm,
        model_used="llama-3.3-70b-versatile",
        latency_ms=320,
        token_usage=TokenUsage(input_tokens=821, output_tokens=42),
        prompt_version="payment-match-reason-v1.0",
    )
    return response_json, meta


@pytest.fixture
def mock_llm_course_page_response():
    response_json = json.dumps([
        {
            "draftNo": 1,
            "headline": "2주 만에 내 업무를 자동화하는 AI 입문",
            "body": "반복 업무를 직접 줄여보는 실습형 Zoom 라이브 강의",
            "targetAudience": "매일 반복 문서와 보고서 작업이 많은 실무자",
        },
        {
            "draftNo": 2,
            "headline": "지금 바로 시작하는 AI 업무자동화",
            "body": "노코드 도구로 첫 자동화 워크플로우를 구성하는 강의",
            "targetAudience": "코딩 없이 자동화하고 싶은 직장인",
        },
        {
            "draftNo": 3,
            "headline": "강사와 함께 완성하는 실전 AI 자동화",
            "body": "Zoom 라이브로 진행되며 강사가 직접 피드백함",
            "targetAudience": "현장에서 바로 쓸 수 있는 스킬을 원하는 분",
        },
    ])
    meta = AiMetadata(
        source=AiSource.llm,
        model_used="llama-3.3-70b-versatile",
        latency_ms=1200,
        token_usage=TokenUsage(input_tokens=2800, output_tokens=900),
        prompt_version="course-page-copy-v1.0",
    )
    return response_json, meta
