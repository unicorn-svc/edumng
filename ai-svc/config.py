from pathlib import Path
from urllib.parse import quote_plus

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict

_PROJECT_ROOT = Path(__file__).resolve().parent.parent
_ENV_FILE = _PROJECT_ROOT / ".env"


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=str(_ENV_FILE),
        env_file_encoding="utf-8",
        case_sensitive=False,
        extra="ignore",
    )

    app_env: str = "development"
    app_port: int = 8000
    log_level: str = "INFO"

    llm_provider: str = "groq"
    llm_model_name: str = "gpt-oss-120b"
    llm_temperature: float = 0.7
    llm_max_tokens: int = 4096

    groq_api_key: str = ""

    # DB 접속 정보를 개별 필드로 수신 — URL의 특수문자 인코딩 문제 방지
    db_user: str = Field(default="edumng")
    db_password: str = Field(default="", description="DB_PASSWORD env var required")
    db_host: str = Field(default="localhost")
    db_port: int = Field(default=5432)

    redis_url: str = Field(default="redis://localhost:6379/3")
    otel_service_name: str = "ai-svc"

    # AI 가격표 (KRW per 1K tokens) — 운영 직전 Groq/Bedrock 가격표 재확인
    ai_pricing_input_krw_per_1k: float = Field(default=1.5)
    ai_pricing_output_krw_per_1k: float = Field(default=4.5)
    ai_monthly_budget_krw: int = Field(default=100_000)

    # 캐시 TTL (초)
    cache_ttl_sec: int = Field(default=86400)

    # Feature별 Rate Limit (분당)
    curriculum_rate_limit: int = Field(default=10)
    course_page_rate_limit: int = Field(default=5)
    match_rate_limit: int = Field(default=30)

    # Feature별 LLM 타임아웃 (밀리초)
    curriculum_llm_timeout_ms: int = Field(default=2000)
    course_page_llm_timeout_ms: int = Field(default=3000)
    match_llm_timeout_ms: int = Field(default=2000)

    # S3 / MinIO 파일 저장소
    s3_endpoint_url: str = Field(default="http://localhost:9000")
    s3_bucket: str = Field(default="edumng-files")
    s3_access_key: str = Field(default="minioadmin")
    s3_secret_key: str = Field(default="minioadmin")
    s3_region: str = Field(default="us-east-1")

    @property
    def postgres_url_ai(self) -> str:
        """특수문자를 URL 인코딩한 asyncpg 연결 URL"""
        encoded_pw = quote_plus(self.db_password)
        return (
            f"postgresql+asyncpg://{self.db_user}:{encoded_pw}"
            f"@{self.db_host}:{self.db_port}/ai_svc"
        )


settings = Settings()
