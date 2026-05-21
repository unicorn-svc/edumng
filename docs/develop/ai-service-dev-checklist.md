# AI 서비스 구현 체크리스트

> 작성: 마법사 (AI 엔지니어)  
> 작성일: 2026-05-20  
> 단계: Phase 2 / Step 3 — AI 서비스 구현

## 완료 기준 검증 결과

| 항목 | 기준 | 결과 |
|------|------|------|
| 엔드포인트 구현 | ai-svc-api.yaml 5개 전체 | 완료 |
| LLM 클라이언트 | LangChain init_chat_model + Groq | 완료 |
| 프롬프트 템플릿 | 설계서 섹션 4 기준 3종 | 완료 |
| pytest 전체 PASS | 18개 테스트 | 18/18 PASS |
| /health 정상 응답 | Redis·DB·LLM 의존성 포함 | 완료 (GROQ_API_KEY 미설정 시 degraded) |
| 핵심 API curl 성공 | /infer/match, /content/course-pages | 완료 |
| DB 영속화 | inference_result, ai_usage_record, inference_feedback | 완료 |
| TODO/FIXME 0건 | grep 검사 | 0건 |

## 구현 파일 목록

### 신규 생성

| 파일 | 역할 |
|------|------|
| `models/schemas.py` | Pydantic 요청/응답 스키마 (ai-svc-api.yaml 기준) |
| `models/orm.py` | SQLAlchemy ORM — prompt_template, inference_result, inference_feedback, ai_usage_record |
| `database.py` | AsyncEngine, 세션 팩토리, init_db |
| `cache/redis_client.py` | 비동기 Redis 클라이언트 — 캐시·Rate Limit·사용량 카운터·ping |
| `clients/llm_client.py` | LangChain init_chat_model + Groq 팩토리, gpt-oss-120b → llama-3.3-70b-versatile 자동 변환 |
| `prompts/templates.py` | 입금매칭·소개페이지·커리큘럼 프롬프트 템플릿 (설계서 섹션 4 기준) |
| `parsers/curriculum_parser.py` | 규칙 기반 커리큘럼 행 파서 — 컬럼명 별칭 지원 |
| `fallback/strategies.py` | 룰 기반·템플릿 기반 폴백 전략 |
| `repositories/inference_repo.py` | 추론결과·피드백·사용량 CRUD + WRONG 비율 자동 감지 |
| `services/match_service.py` | 입금 매칭 근거 생성 — 캐시·Rate Limit·LLM·폴백·DB 영속화 |
| `services/course_page_service.py` | 소개페이지 초안 3안 생성 |
| `services/curriculum_service.py` | 커리큘럼 파싱 — 규칙 우선, LLM 보조 정규화 |
| `services/feedback_service.py` | 피드백 저장 + WRONG 비율 초과 시 프롬프트 버전 고정 |
| `services/usage_service.py` | 사용량·비용 조회 — Redis 우선, DB 폴백 |
| `tests/conftest.py` | pytest 공통 픽스처 — DB/Redis/LLM 전체 mock |
| `tests/test_health.py` | 헬스체크 테스트 (3개) |
| `tests/test_match_inference.py` | 입금 매칭 테스트 (4개) |
| `tests/test_course_page.py` | 소개페이지 테스트 (3개) |
| `tests/test_curriculum.py` | 커리큘럼 파싱 테스트 (3개) |
| `tests/test_feedback_usage.py` | 피드백·사용량 테스트 (5개) |
| `pytest.ini` | asyncio_mode = auto |

### 수정

| 파일 | 변경 내용 |
|------|---------|
| `main.py` | lifespan 추가 (init_db, close_redis), stub → 실제 라우터 |
| `config.py` | DB 접속 정보 개별 필드 분리 + URL 인코딩 property 추가 |
| `routers/health.py` | Redis·DB·LLM 의존성 ping 포함 헬스체크 |
| `routers/match_inference.py` | stub → PaymentMatchInferenceRequest/Response 완전 구현 |
| `routers/course_page.py` | stub → CoursePageDraftRequest/Response 완전 구현 |
| `routers/curriculum_parser.py` | stub → CurriculumParseRequest/Response 완전 구현 |
| `routers/feedback.py` | stub → InferenceFeedbackRequest/Response 완전 구현 |
| `routers/usage.py` | stub → AiUsageResponse 완전 구현 |

## API 동작 검증 결과 (curl)

### /health
```
{"status":"degraded","service":"ai-svc",
 "dependencies":{"redis":"ok","db":"ok","llm":"error"}}
```
Redis·DB 정상, LLM error (GROQ_API_KEY 미설정 — 예상 동작)

### /api/v1/internal/infer/match
```json
{
  "inferenceId": "inf_match_20260601_001",
  "selectedEnrollmentId": "enr_20260601_001",
  "confidence": 0.94,
  "reason": "신청자명, 입금자명, 금액이 모두 일치함",
  "fallbackUsed": false,
  "metadata": {"source": "cache", "model_used": "llama-3.3-70b-versatile", ...}
}
```

### /api/v1/internal/content/course-pages
```json
{"requestId":"ai_copy_20260601_002","status":"FALLBACK",
 "drafts":[{"draftNo":1,"headline":"AI automation — 실습 중심 Zoom 라이브 강의",...},
           {"draftNo":2,...},{"draftNo":3,...}],
 "metadata":{"source":"rule",...}}
```
GROQ_API_KEY 미설정으로 템플릿 폴백 정상 동작

### /api/v1/internal/parse/curriculum
```json
{"fileId":"file_001","parseStatus":"COMPLETED","sessions":[...4개 세션...],"warnings":[...]}
```

### /api/v1/internal/feedback/inferences
```json
{"feedbackId":"fb_d0870e30abbf48eb","stored":true,"promptVersionPinned":null}
```

### /api/v1/internal/usage/{instructorId}
```json
{"instructorId":"inst_yet_001","month":"2026-05","requestCount":3,
 "tokenUsage":{"input_tokens":3621,"output_tokens":942},
 "estimatedCostKrw":9,"limitExceeded":false}
```

## 제약사항 준수 확인

| 제약 | 준수 여부 | 비고 |
|------|----------|------|
| /api/v1 prefix | O | main.py prefix="/api/v1/internal" |
| LLM API 키 하드코딩 금지 | O | .env → config.py Settings 경유 |
| /health 의존성 검증 | O | Redis·DB·LLM ping 포함 |
| DB 영속화 | O | inference_result, ai_usage_record, inference_feedback |
| Redis 캐시 | O | TTL 86400초 (응답 캐시), 7200초 (사용량 카운터) |
| TODO/FIXME 0건 | O | grep 검사 완료 |
| 시크릿 기본값 금지 | O | groq_api_key 기본값 빈 문자열 |

## 운영 전 필수 확인사항

- GROQ_API_KEY 설정 필요 (현재 빈값 — LLM 호출 불가)  
- 운영 환경에서 Bedrock 전환 시 langchain-aws 의존성 추가 필요  
- 월간 비용 단가 (_INPUT_KRW_PER_1K, _OUTPUT_KRW_PER_1K) 운영 직전 Bedrock 가격표 재확인 필요  
- usage.py Query `example` → `examples` 경고 (FastAPI 버전 차이, 기능 영향 없음)
