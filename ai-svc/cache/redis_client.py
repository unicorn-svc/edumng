"""Redis 비동기 클라이언트 — AI 응답·프롬프트·사용량·Rate Limit 캐시"""
from __future__ import annotations

import json
import logging
from typing import Any, Optional

import redis.asyncio as aioredis

from config import settings

logger = logging.getLogger(__name__)

_pool: Optional[aioredis.Redis] = None


async def get_redis() -> aioredis.Redis:
    global _pool
    if _pool is None:
        _pool = aioredis.from_url(
            settings.redis_url,
            encoding="utf-8",
            decode_responses=True,
            max_connections=20,
        )
    return _pool


async def close_redis() -> None:
    global _pool
    if _pool is not None:
        await _pool.aclose()
        _pool = None


# ---------------------------------------------------------------------------
# 범용 get / set / delete
# ---------------------------------------------------------------------------


async def cache_get(key: str) -> Optional[Any]:
    """JSON 역직렬화하여 반환. 없으면 None."""
    r = await get_redis()
    raw = await r.get(key)
    if raw is None:
        return None
    try:
        return json.loads(raw)
    except json.JSONDecodeError:
        logger.warning("Redis JSON decode 실패: key=%s", key)
        return None


async def cache_set(key: str, value: Any, ttl: int = 3600) -> None:
    """JSON 직렬화 후 저장. ttl 초 단위."""
    r = await get_redis()
    await r.setex(key, ttl, json.dumps(value, ensure_ascii=False))


async def cache_delete(key: str) -> None:
    r = await get_redis()
    await r.delete(key)


# ---------------------------------------------------------------------------
# Rate Limit
# ---------------------------------------------------------------------------


async def rate_limit_check(key: str, limit: int, window_sec: int = 60) -> bool:
    """True = 허용, False = 한도 초과"""
    r = await get_redis()
    pipe = r.pipeline()
    pipe.incr(key)
    pipe.expire(key, window_sec)
    results = await pipe.execute()
    count = results[0]
    return count <= limit


# ---------------------------------------------------------------------------
# 사용량 Redis 카운터 (월별 집계 보조)
# ---------------------------------------------------------------------------


async def usage_incr(instructor_id: str, month: str, tokens_in: int, tokens_out: int) -> None:
    """Redis 사용량 카운터 증가 (TTL 2시간 — DB 집계 후 보조용)"""
    r = await get_redis()
    base = f"ai:usage:{instructor_id}:{month}"
    pipe = r.pipeline()
    pipe.hincrby(base, "request_count", 1)
    pipe.hincrby(base, "input_tokens", tokens_in)
    pipe.hincrby(base, "output_tokens", tokens_out)
    pipe.expire(base, 7200)
    await pipe.execute()


async def usage_get(instructor_id: str, month: str) -> Optional[dict]:
    r = await get_redis()
    base = f"ai:usage:{instructor_id}:{month}"
    data = await r.hgetall(base)
    if not data:
        return None
    return {
        "request_count": int(data.get("request_count", 0)),
        "input_tokens": int(data.get("input_tokens", 0)),
        "output_tokens": int(data.get("output_tokens", 0)),
    }


# ---------------------------------------------------------------------------
# 헬스 ping
# ---------------------------------------------------------------------------


async def redis_ping() -> bool:
    try:
        r = await get_redis()
        return await r.ping()
    except Exception as exc:
        logger.error("Redis ping 실패: %s", exc)
        return False
