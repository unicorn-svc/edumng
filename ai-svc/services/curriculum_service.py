"""커리큘럼 파싱 서비스 — 규칙 기반 우선, LLM 보조 정규화"""
from __future__ import annotations

import asyncio
import io
import json
import logging
import time

from sqlalchemy.ext.asyncio import AsyncSession

from cache.redis_client import rate_limit_check, usage_incr
from clients.llm_client import llm_client
from clients import s3_client
from config import settings
from fallback.strategies import fallback_curriculum_sessions
from models.schemas import (
    AiMetadata,
    AiSource,
    CurriculumBasicInfo,
    CurriculumParseRequest,
    CurriculumParseResponse,
    CurriculumSession,
    ParseStatus,
    TokenUsage,
)
from parsers.curriculum_parser import parse_json_string, parse_rows
from prompts.templates import build_curriculum_normalize_prompt
from repositories.inference_repo import save_inference_result, upsert_usage

logger = logging.getLogger(__name__)


def _clean_cell(value: object) -> str:
    return str(value or "").replace("\r\n", "\n").strip()


def _parse_duration_min(value: object) -> int | None:
    if isinstance(value, (int, float)):
        numeric = float(value)
        return int(numeric if numeric >= 30 else numeric * 60)
    raw = _clean_cell(value).upper()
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


def _derive_title(education_goal: str | None) -> str | None:
    if not education_goal:
        return None
    title = education_goal.strip()
    for suffix in (" 역량 향상", " 능력 향상", " 이해", " 습득"):
        if title.endswith(suffix):
            title = title[: -len(suffix)].strip()
            break
    return title or education_goal.strip()


def _extract_keywords(basic_info: dict, rows: list[dict]) -> list[str]:
    candidates: list[str] = []
    for value in [
        basic_info.get("교육 목표"),
        basic_info.get("추천 수강대상"),
        basic_info.get("필요 선수지식"),
    ]:
        if value:
            candidates.extend(_clean_cell(value).replace("\n", " ").split())
    for row in rows:
        for key in ("topic", "detail", "practice"):
            candidates.extend(_clean_cell(row.get(key)).replace("\n", " ").split())

    stopwords = {"및", "기본", "이해", "사용법", "개요", "실습", "개발", "이용", "모든", "직원"}
    keywords: list[str] = []
    for raw in candidates:
        word = raw.strip("■-:(),.·+[] ")
        for suffix in ("으로", "에서", "에게", "을", "를", "은", "는", "이", "가", "에"):
            if word.endswith(suffix) and len(word) > len(suffix) + 1:
                word = word[: -len(suffix)]
                break
        if len(word) < 2 or word in stopwords:
            continue
        if any(token in word for token in ("AI", "MAS", "Claude", "Codex", "DMAP", "LangGraph", "Abra", "업무자동화", "멀티에이전트")):
            if word not in keywords:
                keywords.append(word)
        if len(keywords) >= 8:
            break
    return keywords


def _build_basic_info(meta: dict, rows: list[dict]) -> CurriculumBasicInfo:
    total_min = sum(int(r.get("durationMin") or 0) for r in rows)
    education_goal = meta.get("교육 목표")
    return CurriculumBasicInfo(
        title=_derive_title(education_goal),
        educationGoal=education_goal,
        targetAudience=meta.get("추천 수강대상"),
        prerequisite=meta.get("필요 선수지식"),
        sessionCount=len(rows) or None,
        totalDurationHours=(round(total_min / 60, 1) if total_min else None),
        keywords=_extract_keywords(meta, rows),
    )


def _load_workbook_from_s3(file_id: str) -> tuple[CurriculumBasicInfo | None, list[dict], list[str]]:
    """
    S3(MinIO)에서 xlsx 파일을 다운로드해 기본정보와 표준 회차 행으로 변환.

    헤더 행을 자동 탐지하고, 회차 번호는 표의 표시 순서대로 부여한다.
    파일이 없거나 오류 시 빈 목록 반환 — 호출 측에서 NEEDS_MANUAL_INPUT 폴백 처리.
    """
    try:
        from openpyxl import load_workbook

        data = s3_client.download_bytes(f"curriculum/{file_id}.xlsx")
        wb = load_workbook(io.BytesIO(data), read_only=True)
        ws = wb.active
        rows: list[dict] = []
        meta: dict[str, str] = {}
        warnings: list[str] = []
        header_row_idx: int | None = None
        headers: dict[int, str] = {}
        current_day_label: str | None = None
        session_no = 0

        for idx, row in enumerate(ws.iter_rows(values_only=True)):
            if header_row_idx is None:
                cells = [_clean_cell(v) for v in row]
                row_txt = " ".join(cells)
                if ("회차" in row_txt and "주제" in row_txt) or "topic" in row_txt.lower():
                    header_row_idx = idx
                    for i, v in enumerate(row):
                        s = _clean_cell(v)
                        if s:
                            headers[i] = s
                    if not headers:
                        warnings.append("헤더 행을 찾았지만 컬럼명을 읽지 못함")
                else:
                    for i in range(0, len(cells) - 1):
                        key = cells[i]
                        val = cells[i + 1]
                        if key and val:
                            meta[key.replace("\n", "")] = val
                continue

            values = {headers.get(i, f"col{i}"): row[i] for i in range(len(row)) if i in headers}
            day_value = _clean_cell(values.get("회차"))
            topic = values.get("주제") or values.get("topic")
            if not topic:
                continue
            if day_value:
                current_day_label = day_value
            session_no += 1
            detail = values.get("세부 내용") or values.get("세부내용") or values.get("학습목표")
            practice = values.get("주요 실습 및 결과물") or values.get("실습") or values.get("결과물")
            duration_min = _parse_duration_min(values.get("시수"))
            row_data = {
                "sessionNo": session_no,
                "dayLabel": current_day_label,
                "topic": _clean_cell(topic).replace("\n", " ")[:200],
                "learningGoal": _clean_cell(detail)[:500],
                "detail": _clean_cell(detail),
                "practice": _clean_cell(practice),
                "durationMin": duration_min,
            }
            rows.append(row_data)
        return _build_basic_info(meta, rows), rows, warnings
    except Exception as e:
        logger.warning("S3 커리큘럼 파일 로드 실패: file_id=%s, error=%s", file_id, e)
        return None, [], ["커리큘럼 파일을 읽지 못해 수동 입력이 필요함"]


def _coerce_basic_info(value: object, fallback: CurriculumBasicInfo | None) -> CurriculumBasicInfo | None:
    if not isinstance(value, dict):
        return fallback
    base = fallback.model_dump(by_alias=True) if fallback else {}
    base.update({k: v for k, v in value.items() if v not in (None, "", [])})
    return CurriculumBasicInfo(**base)


def _coerce_sessions(value: object, fallback: list[CurriculumSession]) -> list[CurriculumSession]:
    if not isinstance(value, list):
        return fallback
    sessions: list[CurriculumSession] = []
    for i, item in enumerate(value):
        if not isinstance(item, dict):
            continue
        sessions.append(
            CurriculumSession(
                sessionNo=item.get("sessionNo", i + 1),
                topic=item.get("topic", fallback[i].topic if i < len(fallback) else f"{i + 1}회차"),
                learningGoal=item.get("learningGoal", fallback[i].learning_goal if i < len(fallback) else ""),
                dayLabel=item.get("dayLabel", fallback[i].day_label if i < len(fallback) else None),
                detail=item.get("detail", fallback[i].detail if i < len(fallback) else None),
                practice=item.get("practice", fallback[i].practice if i < len(fallback) else None),
                durationMin=item.get("durationMin", fallback[i].duration_min if i < len(fallback) else None),
            )
        )
    return sessions or fallback


async def parse_curriculum(
    req: CurriculumParseRequest,
    db: AsyncSession,
) -> CurriculumParseResponse:
    start = time.monotonic()

    # Rate Limit 체크
    rate_key = f"ai:rate:{req.instructor_id}:curriculum"
    allowed = await rate_limit_check(rate_key, settings.curriculum_rate_limit, window_sec=60)
    if not allowed:
        sessions, warnings, meta = fallback_curriculum_sessions([])
        return CurriculumParseResponse(
            fileId=req.file_id,
            parseStatus=ParseStatus.NEEDS_MANUAL_INPUT,
            sessions=sessions,
            warnings=["요청 속도 한도 초과 — 수동 입력으로 전환함"],
            metadata=meta,
        )

    # 파일에서 기본정보와 회차 행 로드
    basic_info, raw_rows, load_warnings = _load_workbook_from_s3(req.file_id)

    # 1단계: 규칙 기반 파싱
    sessions, warnings = parse_rows(raw_rows)
    warnings = [*load_warnings, *warnings]

    if not basic_info and raw_rows:
        basic_info = _build_basic_info({}, raw_rows)

    # 2단계: Groq LLM 보조 정규화
    # 기존에는 학습목표 누락 시에만 LLM을 호출했지만, 이제 엑셀 전체를
    # 강좌 생성 폼에 맞는 basicInfo + sessions로 정규화할 때 사용한다.
    needs_llm = bool(settings.groq_api_key and sessions)
    fallback_used = False
    model_used = "rule-parser"
    input_tokens = 0
    output_tokens = 0
    latency_ms = int((time.monotonic() - start) * 1000)

    if needs_llm:
        prompt = build_curriculum_normalize_prompt(
            parsed_rows=[s.model_dump(by_alias=True) for s in sessions],
            workbook_meta=basic_info.model_dump(by_alias=True) if basic_info else {},
            expected_template=req.expected_template,
        )
        try:
            raw_text, llm_meta = await llm_client.invoke(
                system_prompt=prompt.system,
                user_prompt=prompt.user,
                temperature=prompt.temperature,
                timeout_ms=settings.curriculum_llm_timeout_ms,
            )
            parsed_payload = json.loads(raw_text.strip())
            if isinstance(parsed_payload, list):
                sessions = _coerce_sessions(parsed_payload, sessions)
            else:
                basic_info = _coerce_basic_info(parsed_payload.get("basicInfo"), basic_info)
                sessions = _coerce_sessions(parsed_payload.get("sessions"), sessions)
            model_used = llm_meta.model_used
            input_tokens = llm_meta.token_usage.input_tokens
            output_tokens = llm_meta.token_usage.output_tokens
            latency_ms = llm_meta.latency_ms
        except (asyncio.TimeoutError, json.JSONDecodeError, Exception) as exc:
            logger.warning("LLM 정규화 실패(%s), 규칙 파싱 결과 유지", type(exc).__name__)
            warnings.append(f"LLM 보조 정규화 실패 — 규칙 파싱 결과 사용: {type(exc).__name__}")
            fallback_used = True

    parse_status = (
        ParseStatus.COMPLETED
        if not any("수동" in w for w in warnings)
        else ParseStatus.NEEDS_MANUAL_INPUT
    )

    source = AiSource.rule if (not needs_llm or fallback_used) else AiSource.llm
    metadata = AiMetadata(
        source=source,
        model_used=model_used,
        latency_ms=latency_ms,
        token_usage=TokenUsage(input_tokens=input_tokens, output_tokens=output_tokens),
        prompt_version="curriculum-normalize-v1.0" if needs_llm and not fallback_used else None,
    )

    # DB 영속화
    inference_id = f"parse_{req.file_id}_{int(time.time())}"
    month = time.strftime("%Y-%m")
    try:
        await save_inference_result(
            db, inference_id, req.instructor_id, "CURRICULUM_PARSE", metadata, fallback_used
        )
        await upsert_usage(
            db, req.instructor_id, month, "CURRICULUM_PARSE", input_tokens, output_tokens
        )
        if input_tokens or output_tokens:
            await usage_incr(req.instructor_id, month, input_tokens, output_tokens)
    except Exception as exc:
        logger.error("DB 영속화 실패 (무시): %s", exc)

    return CurriculumParseResponse(
        fileId=req.file_id,
        parseStatus=parse_status,
        basicInfo=basic_info,
        sessions=sessions,
        warnings=warnings,
        metadata=metadata,
    )
