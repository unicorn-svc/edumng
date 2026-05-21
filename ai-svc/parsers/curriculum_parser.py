"""커리큘럼 규칙 기반 파서 — 엑셀/JSON 행 구조화"""
from __future__ import annotations

import json
import logging
from typing import Any

from models.schemas import CurriculumSession

logger = logging.getLogger(__name__)

# 지원하는 컬럼명 별칭 목록
_SESSION_NO_ALIASES = {"sessionno", "session_no", "회차", "순서", "no", "번호"}
_TOPIC_ALIASES = {"topic", "주제", "제목", "title", "내용", "강의명"}
_GOAL_ALIASES = {"learninggoal", "learning_goal", "학습목표", "목표", "goal", "objectives"}
_DAY_ALIASES = {"daylabel", "day_label", "일차", "일정", "구분"}
_DETAIL_ALIASES = {"detail", "details", "세부내용", "세부", "강의내용"}
_PRACTICE_ALIASES = {"practice", "주요실습및결과물", "실습", "결과물"}
_DURATION_ALIASES = {"durationmin", "duration_min", "시수", "시간", "duration"}


def _normalize_key(key: str) -> str:
    return key.strip().lower().replace(" ", "").replace("_", "")


def _find_value(row: dict[str, Any], aliases: set[str]) -> Any:
    for k, v in row.items():
        if _normalize_key(k) in aliases:
            return v
    return None


def _parse_duration_min(value: Any) -> int | None:
    if value is None:
        return None
    if isinstance(value, (int, float)):
        numeric = float(value)
        return int(numeric if numeric >= 30 else numeric * 60)
    raw = str(value).strip().upper()
    if not raw:
        return None
    try:
        if raw.endswith("H"):
            return int(float(raw[:-1].strip()) * 60)
        if raw.endswith("시간"):
            return int(float(raw[:-2].strip()) * 60)
        if raw.endswith("분"):
            return int(float(raw[:-1].strip()))
        return int(float(raw) * 60)
    except ValueError:
        return None


def _clean_text(value: Any, limit: int | None = None) -> str:
    text = str(value or "").replace("\r\n", "\n").strip()
    text = "\n".join(line.rstrip() for line in text.splitlines()).strip()
    if limit and len(text) > limit:
        return text[:limit].rstrip()
    return text


def parse_rows(raw_rows: list[dict[str, Any]]) -> tuple[list[CurriculumSession], list[str]]:
    """
    규칙 기반 파싱.
    반환: (sessions, warnings)
    warnings: 보정된 행 목록
    """
    sessions: list[CurriculumSession] = []
    warnings: list[str] = []

    for i, row in enumerate(raw_rows):
        session_no_raw = _find_value(row, _SESSION_NO_ALIASES)
        topic_raw = _find_value(row, _TOPIC_ALIASES)
        goal_raw = _find_value(row, _GOAL_ALIASES)
        day_raw = _find_value(row, _DAY_ALIASES)
        if day_raw is None and session_no_raw and "일차" in str(session_no_raw):
            day_raw = session_no_raw
        detail_raw = _find_value(row, _DETAIL_ALIASES)
        practice_raw = _find_value(row, _PRACTICE_ALIASES)
        duration_raw = _find_value(row, _DURATION_ALIASES)

        # session_no 결정
        try:
            session_no = int(session_no_raw) if session_no_raw is not None else i + 1
        except (ValueError, TypeError):
            session_no = i + 1
            if not day_raw:
                warnings.append(f"{i + 1}행 회차 번호를 파싱하지 못해 순서 번호로 대체함")

        # topic 결정
        topic = _clean_text(topic_raw, 200) if topic_raw else f"{session_no}회차"
        if not topic_raw:
            warnings.append(f"{i + 1}행 주제가 비어 있어 기본값 사용함")

        # learningGoal 결정
        if goal_raw and str(goal_raw).strip():
            learning_goal = _clean_text(goal_raw, 500)
        elif detail_raw and str(detail_raw).strip():
            learning_goal = _clean_text(detail_raw, 500)
        else:
            # 제목 기반 보정
            learning_goal = f"{topic}에 대해 이해하고 실습함"
            warnings.append(f"{i + 1}행 학습목표가 비어 있어 제목 기반으로 보정함")

        duration_min = _parse_duration_min(duration_raw)
        if duration_raw and duration_min is None:
            warnings.append(f"{i + 1}행 시수를 파싱하지 못해 기본 진행 시간을 사용함")

        sessions.append(
            CurriculumSession(
                sessionNo=session_no,
                topic=topic,
                learningGoal=learning_goal,
                dayLabel=_clean_text(day_raw, 40) if day_raw else None,
                detail=_clean_text(detail_raw, 1200) if detail_raw else None,
                practice=_clean_text(practice_raw, 1200) if practice_raw else None,
                durationMin=duration_min,
            )
        )

    return sessions, warnings


def parse_json_string(content: str) -> list[dict[str, Any]]:
    """JSON 문자열 또는 줄바꿈 구분 JSON 행 파싱"""
    content = content.strip()
    if content.startswith("["):
        return json.loads(content)
    # JSONL 형식
    rows = []
    for line in content.splitlines():
        line = line.strip()
        if line:
            try:
                rows.append(json.loads(line))
            except json.JSONDecodeError:
                logger.warning("JSONL 행 파싱 실패: %s", line[:80])
    return rows
