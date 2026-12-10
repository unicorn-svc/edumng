"""커리큘럼 파싱 API 테스트"""
from __future__ import annotations

from unittest.mock import AsyncMock, patch

import pytest

pytestmark = pytest.mark.asyncio

PARSE_REQUEST = {
    "fileId": "file_curriculum_001",
    "instructorId": "inst_yet_001",
    "expectedTemplate": "KTDS_STANDARD",
}

# S3(MinIO) 엑셀 대신 사용하는 회차 행 (_load_workbook_from_s3 반환 형식)
ROWS_WITH_GOAL = [
    {"sessionNo": 1, "topic": "오리엔테이션", "learningGoal": "강의 목표와 일정을 이해함"},
    {"sessionNo": 2, "topic": "핵심 개념 이해", "learningGoal": "핵심 개념을 설명할 수 있음"},
]
ROWS_WITHOUT_GOAL = [
    {"sessionNo": 1, "topic": "오리엔테이션"},
    {"sessionNo": 2, "topic": "핵심 개념 이해"},
    {"sessionNo": 3, "topic": "실습 프로젝트"},
    {"sessionNo": 4, "topic": "Q&A 및 마무리"},
]


def _mock_workbook(rows):
    return patch("services.curriculum_service._load_workbook_from_s3", return_value=(None, rows, []))


async def test_curriculum_parse_rule_based(client):
    """규칙 기반 파싱 — 학습목표 있는 행은 LLM 미호출"""
    with (
        _mock_workbook(ROWS_WITH_GOAL),
        patch("services.curriculum_service.settings.groq_api_key", ""),
        patch("services.curriculum_service.llm_client.invoke", AsyncMock()) as llm_invoke,
        patch("services.curriculum_service.save_inference_result", AsyncMock()),
        patch("services.curriculum_service.upsert_usage", AsyncMock()),
    ):
        res = await client.post(
            "/api/v1/internal/parse/curriculum",
            json=PARSE_REQUEST,
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 200
    body = res.json()
    assert body["fileId"] == "file_curriculum_001"
    assert body["parseStatus"] in ("COMPLETED", "NEEDS_MANUAL_INPUT")
    assert isinstance(body["sessions"], list)
    assert len(body["sessions"]) > 0
    for s in body["sessions"]:
        assert "sessionNo" in s
        assert "topic" in s
        assert "learningGoal" in s
    llm_invoke.assert_not_called()


async def test_curriculum_parse_with_llm_assist(client):
    """학습목표 누락 시 LLM 보조 정규화 호출"""
    import json
    from models.schemas import AiMetadata, AiSource, TokenUsage

    llm_result = json.dumps([
        {"sessionNo": 1, "topic": "오리엔테이션", "learningGoal": "강의 목표와 일정을 이해함"},
        {"sessionNo": 2, "topic": "핵심 개념 이해", "learningGoal": "핵심 개념을 설명할 수 있음"},
        {"sessionNo": 3, "topic": "실습 프로젝트", "learningGoal": "프로젝트를 직접 완성함"},
        {"sessionNo": 4, "topic": "Q&A 및 마무리", "learningGoal": "학습 내용을 정리하고 질문함"},
    ])
    llm_meta = AiMetadata(
        source=AiSource.llm,
        model_used="llama-3.3-70b-versatile",
        latency_ms=800,
        token_usage=TokenUsage(input_tokens=500, output_tokens=200),
    )
    with (
        _mock_workbook(ROWS_WITHOUT_GOAL),
        patch("services.curriculum_service.settings.groq_api_key", "test-key"),
        patch("services.curriculum_service.llm_client.invoke", AsyncMock(return_value=(llm_result, llm_meta))),
        patch("services.curriculum_service.save_inference_result", AsyncMock()),
        patch("services.curriculum_service.upsert_usage", AsyncMock()),
    ):
        res = await client.post(
            "/api/v1/internal/parse/curriculum",
            json=PARSE_REQUEST,
            headers={"Authorization": "Bearer test-token"},
        )
    assert res.status_code == 200
    body = res.json()
    assert len(body["sessions"]) == 4
    # LLM 보조 시 learningGoal 채워져야 함
    for s in body["sessions"]:
        assert s["learningGoal"] != ""


async def test_curriculum_rule_parser_unit():
    """파서 단위 테스트 — 컬럼명 별칭 지원"""
    from parsers.curriculum_parser import parse_rows

    rows = [
        {"회차": 1, "주제": "첫 번째 세션", "학습목표": "목표 A"},
        {"no": 2, "title": "두 번째 세션", "goal": ""},
    ]
    sessions, warnings = parse_rows(rows)
    assert len(sessions) == 2
    assert sessions[0].session_no == 1
    assert sessions[0].topic == "첫 번째 세션"
    assert sessions[0].learning_goal == "목표 A"
    assert sessions[1].session_no == 2
    # 학습목표 비어있으면 보정 경고
    assert any("보정" in w for w in warnings)
