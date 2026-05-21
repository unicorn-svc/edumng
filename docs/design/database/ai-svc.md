# ai-svc 데이터 설계서

## 데이터설계 요약

| 항목 | 내용 |
|------|------|
| 서비스 | ai-svc |
| DBMS | PostgreSQL 15 |
| 스키마 | ai_svc |
| 소유 데이터 | 프롬프트 버전, 추론 결과, 피드백, 사용량 |
| 캐시 영역 | Redis DB 3 |
| 벡터 DB | MVP 미사용, Phase 1.5 RAG 도입 시 별도 설계 |
| 설계 기준 | `docs/design/class/ai-svc.puml`, 논리 아키텍처 AI 서비스 정의 |

## 1. 설계 원칙

- AI 응답은 핵심 거래 흐름을 막지 않도록 캐시와 폴백을 우선함
- 모든 AI 응답에 `source`, `model_used`, `latency_ms`, `token_usage` 메타데이터 저장 가능
- 프롬프트 템플릿은 버전별로 보존하고 활성 버전을 명시
- 강사별 사용량과 비용 한도 판단은 Redis 카운터와 PostgreSQL 월별 집계를 병행
- RAG는 MVP 범위 제외이므로 벡터 테이블 생성 없음

## 2. 테이블 목록

| 테이블 | 매핑 클래스·저장소 | 설명 |
|--------|--------------------|------|
| `prompt_template` | PromptRepository | 기능별 프롬프트 템플릿 버전 |
| `ai_inference_result` | MatchInferenceService, CoursePageService | 추론 요청과 응답 결과 |
| `inference_feedback` | FeedbackRepository | 강사 피드백과 교정 텍스트 |
| `ai_usage_record` | UsageRepository | 강사별 토큰·비용 사용량 |

## 3. 테이블 상세

### 3.1 prompt_template

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| prompt_id | varchar(40) | PK | 프롬프트 ID |
| feature | varchar(40) | NOT NULL | 기능 구분 |
| version | varchar(40) | NOT NULL | 프롬프트 버전 |
| template_text | text | NOT NULL | 템플릿 본문 |
| model_name | varchar(80) | NOT NULL | 기본 모델 |
| active | boolean | NOT NULL | 활성 여부 |
| regression_passed | boolean | NOT NULL | 회귀 게이트 통과 여부 |

### 3.2 ai_inference_result

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| inference_id | varchar(80) | PK | 추론 ID |
| instructor_id | varchar(40) | NOT NULL | 강사 ID |
| feature | varchar(40) | NOT NULL | 기능 구분 |
| request_hash | varchar(128) | NOT NULL | 요청 해시 |
| request_json | jsonb | NOT NULL | 요청 전문 |
| response_json | jsonb | NOT NULL | 응답 전문 |
| source | varchar(20) | NOT NULL | LLM, CACHE, RULE, PARSER |
| model_used | varchar(80) | NOT NULL | 사용 모델 |
| latency_ms | integer | NOT NULL | 응답 시간 |
| input_tokens | integer | NOT NULL | 입력 토큰 |
| output_tokens | integer | NOT NULL | 출력 토큰 |
| prompt_version | varchar(40) | NULL | 프롬프트 버전 |
| fallback_used | boolean | NOT NULL | 폴백 여부 |

### 3.3 inference_feedback

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| feedback_id | varchar(40) | PK | 피드백 ID |
| inference_id | varchar(80) | FK | 추론 ID |
| feature | varchar(40) | NOT NULL | 기능 구분 |
| rating | varchar(20) | NOT NULL | HELPFUL, NOT_HELPFUL, WRONG |
| corrected_text | text | NULL | 교정 문구 |
| submitted_by | varchar(40) | NOT NULL | 제출자 ID |

### 3.4 ai_usage_record

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| usage_id | varchar(40) | PK | 사용량 ID |
| instructor_id | varchar(40) | NOT NULL | 강사 ID |
| feature | varchar(40) | NOT NULL | 기능 구분 |
| usage_month | varchar(7) | NOT NULL | 사용 월 |
| request_count | integer | NOT NULL | 요청 수 |
| input_tokens | integer | NOT NULL | 입력 토큰 |
| output_tokens | integer | NOT NULL | 출력 토큰 |
| estimated_cost_krw | integer | NOT NULL | 추정 비용 |

## 4. 캐시 설계

| 캐시 키 | Redis DB | TTL | 설명 |
|---------|:--------:|-----|------|
| `ai:response:{feature}:{hash}` | 3 | 24시간 | AI 응답 캐시 |
| `ai:prompt:{feature}:active` | 3 | 10분 | 활성 프롬프트 |
| `ai:usage:{instructorId}:{yyyymm}` | 3 | 1시간 | 월별 사용량 카운터 |
| `ai:rate:{instructorId}:{feature}` | 3 | 1분 | 요청 속도 제한 |
| `ai:circuit:{provider}` | 3 | 30초 | LLM Provider Circuit 상태 |

## 5. 벡터 DB 검토

MVP의 AI 기능은 입금 근거, 소개페이지, 커리큘럼 파싱 중심임.  
문서 검색 기반 RAG가 필수 흐름이 아니므로 벡터 DB는 생성하지 않음.  
Phase 1.5에서 디스코드 어시스턴트 또는 강의 자료 검색이 범위에 포함될 때 별도 설계함.
