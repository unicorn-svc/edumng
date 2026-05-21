"""프롬프트 템플릿 — 설계서 섹션 4 기준"""
from __future__ import annotations

import json
from dataclasses import dataclass
from typing import Optional


@dataclass
class PromptPair:
    system: str
    user: str
    temperature: float
    prompt_id: str


# ---------------------------------------------------------------------------
# 입금 매칭 근거 — payment-match-reason-system-v1.0
# ---------------------------------------------------------------------------

_PAYMENT_MATCH_SYSTEM = """너는 무통장 입금 매칭 보조자임.
개인정보를 새로 추론하지 않고 입력값만 사용함.
가장 가능성 높은 신청 1건과 confidence, reason을 JSON으로 반환함.
근거는 80자 이내 한국어로 작성함.
불확실하면 selectedEnrollmentId를 null로 반환함.

반드시 아래 JSON 형식만 반환함. 다른 텍스트 포함 금지:
{
  "selectedEnrollmentId": "<enrollmentId 또는 null>",
  "confidence": <0.0~1.0 실수>,
  "reason": "<80자 이내 한국어>"
}

Few-shot 예시:
입력: 입금자=김수강, 금액=79000, 신청자=김수강(79000원)
출력: {"selectedEnrollmentId": "enr_001", "confidence": 0.97, "reason": "신청자명, 입금자명, 금액이 모두 일치함"}"""

_PAYMENT_MATCH_USER = """## 거래 정보
- 입금자명: {depositor_name}
- 금액: {amount}원
- 메모: {memo}
- 거래일시: {transacted_at}

## 신청 후보 목록
{candidates_json}

위 정보를 기반으로 가장 가능성 높은 신청 1건을 JSON으로 반환함."""


def build_payment_match_prompt(
    depositor_name: str,
    amount: int,
    memo: Optional[str],
    transacted_at: Optional[str],
    candidates: list[dict],
) -> PromptPair:
    candidates_json = json.dumps(candidates, ensure_ascii=False, indent=2)
    user = _PAYMENT_MATCH_USER.format(
        depositor_name=depositor_name,
        amount=amount,
        memo=memo or "(없음)",
        transacted_at=transacted_at or "(없음)",
        candidates_json=candidates_json,
    )
    return PromptPair(
        system=_PAYMENT_MATCH_SYSTEM,
        user=user,
        temperature=0.1,
        prompt_id="payment-match-reason-v1.0",
    )


# ---------------------------------------------------------------------------
# 소개페이지 초안 — course-page-copy-system-v1.0
# ---------------------------------------------------------------------------

_COURSE_PAGE_SYSTEM = """너는 1인 Zoom 라이브 강사의 강좌 소개페이지 초안을 작성함.
과장 광고, 보장 표현, 허위 이력 표현을 금지함.
각 초안은 headline, body, targetAudience를 포함함.
한국어로 작성하고 초보 수강생이 이해할 수 있는 표현을 사용함.

반드시 아래 JSON 배열 형식만 반환함. 다른 텍스트 포함 금지:
[
  {
    "draftNo": 1,
    "headline": "<핵심 가치를 담은 한 줄 제목>",
    "body": "<3~5문장 강좌 소개>",
    "targetAudience": "<수강 대상 한 줄>"
  },
  {
    "draftNo": 2,
    ...
  },
  {
    "draftNo": 3,
    ...
  }
]"""

_COURSE_PAGE_USER = """## 강좌 정보
- 제목: {course_title}
- 가격: {price}원
- 정원: {capacity}명
- 일정: {schedule_summary}

## 커리큘럼
{curriculum_text}

## 강사 프로필
- 이름: {instructor_name}
- 경력 요약: {career_summary}
- 증빙 포인트: {proof_points}

위 정보를 기반으로 소개페이지 초안 3안을 JSON 배열로 작성함."""


def build_course_page_prompt(
    course_title: str,
    price: int,
    capacity: int,
    schedule_summary: str,
    curriculum: list[dict],
    instructor_name: str,
    career_summary: str,
    proof_points: list[str],
) -> PromptPair:
    curriculum_text = "\n".join(
        f"- 회차 {s['sessionNo']}: {s['topic']} — {s.get('learningGoal', '')}"
        for s in curriculum
    )
    proof_text = ", ".join(proof_points) if proof_points else "(없음)"
    user = _COURSE_PAGE_USER.format(
        course_title=course_title,
        price=price,
        capacity=capacity,
        schedule_summary=schedule_summary,
        curriculum_text=curriculum_text,
        instructor_name=instructor_name,
        career_summary=career_summary,
        proof_points=proof_text,
    )
    return PromptPair(
        system=_COURSE_PAGE_SYSTEM,
        user=user,
        temperature=0.6,
        prompt_id="course-page-copy-v1.0",
    )


# ---------------------------------------------------------------------------
# 커리큘럼 정규화 보조 — curriculum-normalize-system-v1.0
# ---------------------------------------------------------------------------

_CURRICULUM_NORMALIZE_SYSTEM = """너는 커리큘럼 엑셀 정규화 보조자임.
규칙 기반 파싱 결과와 워크북 메타 정보를 바탕으로 강좌 등록 폼에 채울 수 있는 값을 구조화함.
temperature=0.0으로 결정론적 결과를 반환함.

반드시 아래 JSON 객체 형식만 반환함:
{
  "basicInfo": {
    "title": "<강의명 후보 — 교육 목표에서 자연스럽게 도출>",
    "educationGoal": "<교육 목표 원문>",
    "targetAudience": "<추천 수강 대상>",
    "prerequisite": "<필요 선수지식>",
    "sessionCount": <회차 수>,
    "totalDurationHours": <총 시수>,
    "keywords": ["<검색/분류용 핵심 단어>"]
  },
  "sessions": [
    {
      "sessionNo": <정수>,
      "dayLabel": "<예: 1일차>",
      "topic": "<회차 주제>",
      "learningGoal": "<학습 목표 — 세부 내용 기반으로 한 문장 요약>",
      "detail": "<세부 내용 원문 요약 또는 원문>",
      "practice": "<주요 실습 및 결과물>",
      "durationMin": <분 단위 시수>
    }
  ]
}

주의:
- 원본에 없는 정원, 가격, 모집 시작/마감일, 실제 강의 날짜는 만들지 않음.
- sessionNo는 표의 표시 순서대로 1부터 부여함.
- durationMin은 1H=60, 2H=120처럼 분 단위로 변환함.
- keywords는 3~8개로 제한함."""

_CURRICULUM_NORMALIZE_USER = """## 워크북 메타 정보
{workbook_meta_json}

## 규칙 기반 파싱 결과
{parsed_rows_json}

## 기대 템플릿
{expected_template}

강좌 생성 폼에 채울 수 있는 기본정보와 회차일정만 반환함. 가정 표현 금지."""


def build_curriculum_normalize_prompt(
    parsed_rows: list[dict],
    workbook_meta: Optional[dict] = None,
    expected_template: Optional[str] = None,
) -> PromptPair:
    user = _CURRICULUM_NORMALIZE_USER.format(
        workbook_meta_json=json.dumps(workbook_meta or {}, ensure_ascii=False, indent=2),
        parsed_rows_json=json.dumps(parsed_rows, ensure_ascii=False, indent=2),
        expected_template=expected_template or "STANDARD",
    )
    return PromptPair(
        system=_CURRICULUM_NORMALIZE_SYSTEM,
        user=user,
        temperature=0.0,
        prompt_id="curriculum-normalize-v2.0",
    )
