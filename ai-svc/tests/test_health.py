"""헬스체크 API 테스트"""
from __future__ import annotations

import contextlib
from unittest.mock import AsyncMock, patch

import pytest

pytestmark = pytest.mark.asyncio


async def test_health_all_ok(client):
    """모든 의존성 정상 — status=ok"""
    res = await client.get("/health")
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "ok"
    assert body["service"] == "ai-svc"
    assert body["dependencies"]["redis"] == "ok"
    assert body["dependencies"]["db"] == "ok"
    assert body["dependencies"]["llm"] == "ok"


async def test_health_redis_down():
    """Redis 장애 시 status=degraded"""
    from httpx import ASGITransport, AsyncClient
    from main import app
    from clients.llm_client import llm_client

    mock_db = AsyncMock()

    async def mock_get_db():
        yield mock_db

    patches = [
        patch("database.get_db", mock_get_db),
        patch("cache.redis_client.redis_ping", AsyncMock(return_value=False)),
        patch("routers.health._db_ping", AsyncMock(return_value=True)),
        patch.object(llm_client, "ping", AsyncMock(return_value=True)),
        patch("database.init_db", AsyncMock()),
        patch("cache.redis_client.close_redis", AsyncMock()),
    ]
    with contextlib.ExitStack() as stack:
        for p in patches:
            stack.enter_context(p)
        async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as ac:
            res = await ac.get("/health")

    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "degraded"
    assert body["dependencies"]["redis"] == "error"


async def test_health_llm_down():
    """LLM 장애 시 status=degraded"""
    from httpx import ASGITransport, AsyncClient
    from main import app
    from clients.llm_client import llm_client

    mock_db = AsyncMock()

    async def mock_get_db():
        yield mock_db

    patches = [
        patch("database.get_db", mock_get_db),
        patch("cache.redis_client.redis_ping", AsyncMock(return_value=True)),
        patch("routers.health._db_ping", AsyncMock(return_value=True)),
        patch.object(llm_client, "ping", AsyncMock(return_value=False)),
        patch("database.init_db", AsyncMock()),
        patch("cache.redis_client.close_redis", AsyncMock()),
    ]
    with contextlib.ExitStack() as stack:
        for p in patches:
            stack.enter_context(p)
        async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as ac:
            res = await ac.get("/health")

    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "degraded"
    assert body["dependencies"]["llm"] == "error"
