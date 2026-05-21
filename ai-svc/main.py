from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from cache.redis_client import close_redis
from config import settings
from database import init_db
from routers.health import router as health_router
from routers.match_inference import router as match_router
from routers.course_page import router as course_page_router
from routers.curriculum_parser import router as curriculum_router
from routers.feedback import router as feedback_router
from routers.usage import router as usage_router


@asynccontextmanager
async def lifespan(app: FastAPI):
    # 시작: DB 테이블 초기화
    await init_db()
    yield
    # 종료: Redis 연결 해제
    await close_redis()


app = FastAPI(
    title="ai-svc",
    version="0.1.0",
    description="edumng AI 파이프라인 내부 서비스",
    docs_url="/docs" if settings.app_env != "production" else None,
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(health_router)
app.include_router(match_router, prefix="/api/v1/internal")
app.include_router(course_page_router, prefix="/api/v1/internal")
app.include_router(curriculum_router, prefix="/api/v1/internal")
app.include_router(feedback_router, prefix="/api/v1/internal")
app.include_router(usage_router, prefix="/api/v1/internal")
