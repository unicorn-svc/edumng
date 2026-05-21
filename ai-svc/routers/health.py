"""헬스체크 라우터 — Redis·DB·LLM 의존성 포함"""
from __future__ import annotations

import logging

from fastapi import APIRouter

from cache.redis_client import redis_ping
from clients.llm_client import llm_client
from database import engine

logger = logging.getLogger(__name__)

router = APIRouter()


async def _db_ping() -> bool:
    try:
        async with engine.connect() as conn:
            await conn.execute(__import__("sqlalchemy", fromlist=["text"]).text("SELECT 1"))
        return True
    except Exception as exc:
        logger.error("DB ping 실패: %s", exc)
        return False


@router.get("/health", tags=["health"])
async def health_check() -> dict:
    """서비스 헬스체크 — Redis·DB·LLM 상태 포함"""
    redis_ok = await redis_ping()
    db_ok = await _db_ping()
    llm_ok = await llm_client.ping()

    overall = "ok" if (redis_ok and db_ok and llm_ok) else "degraded"

    return {
        "status": overall,
        "service": "ai-svc",
        "dependencies": {
            "redis": "ok" if redis_ok else "error",
            "db": "ok" if db_ok else "error",
            "llm": "ok" if llm_ok else "error",
        },
    }
