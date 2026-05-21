"""LLM 클라이언트 — LangChain init_chat_model + Groq 팩토리 패턴"""
from __future__ import annotations

import asyncio
import logging
import time
from typing import Optional

from langchain.chat_models import init_chat_model
from langchain_core.language_models import BaseChatModel
from langchain_core.messages import HumanMessage, SystemMessage

from config import settings
from models.schemas import AiMetadata, AiSource, TokenUsage

logger = logging.getLogger(__name__)

# Groq에서 gpt-oss-120b 모델명을 지원하지 않으므로 실제 사용 가능한 모델로 매핑
_GROQ_MODEL_ALIAS: dict[str, str] = {
    "gpt-oss-120b": "llama-3.3-70b-versatile",
    "gpt-oss-120b-fast": "llama-3.1-8b-instant",
}


def _resolve_model_name(model_name: str) -> str:
    """설정값 모델명 → 실제 Provider 지원 모델명 변환"""
    return _GROQ_MODEL_ALIAS.get(model_name, model_name)


def _build_model(temperature: float = 0.7, max_tokens: int = 4096) -> BaseChatModel:
    """LangChain init_chat_model 팩토리"""
    resolved = _resolve_model_name(settings.llm_model_name)
    return init_chat_model(
        model=resolved,
        model_provider=settings.llm_provider,
        temperature=temperature,
        max_tokens=max_tokens,
        api_key=settings.groq_api_key,
    )


class LlmClient:
    """단일 인스턴스 LLM 클라이언트 (per-feature 온도 설정 지원)"""

    async def invoke(
        self,
        system_prompt: str,
        user_prompt: str,
        temperature: float = 0.7,
        timeout_ms: int = 5000,
        model_name: Optional[str] = None,
    ) -> tuple[str, AiMetadata]:
        """
        LLM 호출 후 (응답 텍스트, AiMetadata) 반환.
        timeout_ms 초과 시 asyncio.TimeoutError 발생 → 호출자가 폴백 처리.
        """
        resolved = _resolve_model_name(model_name or settings.llm_model_name)
        model = init_chat_model(
            model=resolved,
            model_provider=settings.llm_provider,
            temperature=temperature,
            max_tokens=settings.llm_max_tokens,
            api_key=settings.groq_api_key,
        )

        messages = [
            SystemMessage(content=system_prompt),
            HumanMessage(content=user_prompt),
        ]

        start = time.monotonic()
        timeout_sec = timeout_ms / 1000.0

        response = await asyncio.wait_for(
            model.ainvoke(messages),
            timeout=timeout_sec,
        )

        latency_ms = int((time.monotonic() - start) * 1000)
        content = str(response.content)

        # usage_metadata 필드 안전 접근
        usage = getattr(response, "usage_metadata", None) or {}
        input_tokens = usage.get("input_tokens", 0) if isinstance(usage, dict) else 0
        output_tokens = usage.get("output_tokens", 0) if isinstance(usage, dict) else 0

        metadata = AiMetadata(
            source=AiSource.llm,
            model_used=resolved,
            latency_ms=latency_ms,
            token_usage=TokenUsage(input_tokens=input_tokens, output_tokens=output_tokens),
        )

        logger.info(
            "LLM 호출 완료: model=%s latency_ms=%d tokens=%d+%d",
            resolved,
            latency_ms,
            input_tokens,
            output_tokens,
        )
        return content, metadata

    async def ping(self) -> bool:
        """헬스체크용 LLM 연결 확인"""
        try:
            resolved = _resolve_model_name(settings.llm_model_name)
            model = init_chat_model(
                model=resolved,
                model_provider=settings.llm_provider,
                temperature=0.0,
                max_tokens=10,
                api_key=settings.groq_api_key,
            )
            resp = await asyncio.wait_for(
                model.ainvoke([HumanMessage(content="ping")]),
                timeout=5.0,
            )
            return bool(resp.content)
        except Exception as exc:
            logger.error("LLM ping 실패: %s", exc)
            return False


llm_client = LlmClient()
