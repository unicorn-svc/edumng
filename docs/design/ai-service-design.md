# AI 서비스 설계서

> 작성자: 마법사 (AI 엔지니어)  
> 작성일: 2026-05-19  
> 근거: 논리 아키텍처, API 설계, 클래스 설계, 데이터 설계, HighLevel 아키텍처

## 1. AI 기능 확인 및 우선순위

### 1.1 이전 단계 식별 AI 기능 목록

| 기능 | 관련 유저스토리 | 호출 서비스 | 산출물 반영 |
|------|----------------|-------------|-------------|
| 입금 매칭 근거 생성 | UFR-AI-010 | enroll-svc | API, 시퀀스, 클래스, DB |
| 소개페이지 초안 3안 생성 | UFR-CRS-020, UFR-AI-060 | edumng-svc | API, 시퀀스, 클래스, DB |
| 커리큘럼 엑셀 파싱 | UFR-AI-080 | edumng-svc | API, 클래스, DB |
| AI 피드백·버전 관리 | UFR-AI-040, UFR-AI-050 | enroll-svc, edumng-svc | API, 클래스, DB |
| AI 사용량·비용 한도 | UFR-AI-070 | edumng-svc | API, 클래스, DB |
| STT 요약·후기 분류 | UFR-AI-020, UFR-AI-030 | edumng-svc, enroll-svc | Phase 1.5 보류 |

### 1.2 우선순위 정리

| 우선순위 | 기능 | 판단 |
|:--------:|------|------|
| P1 | 입금 매칭 근거 생성 | 강사의 입금 확인 시간을 줄이는 핵심 가치 |
| P1 | 소개페이지 초안 생성 | 강좌 등록 시간을 줄이는 핵심 가치 |
| P1 | 커리큘럼 엑셀 파싱 | 강좌 등록 통합 흐름의 입력 자동화 |
| P1 | AI 피드백·버전 관리 | 프롬프트 품질 회귀 차단 |
| P1 | AI 사용량·비용 한도 | 1인 SaaS 비용 폭주 방지 |
| P2 | STT 요약 | 녹화본 가치 확장, MVP 필수는 아님 |
| P2 | 후기 분류·SNS 카피 | 마케팅 보강, MVP 필수는 아님 |
| P3 | 디스코드 어시스턴트 RAG | 자료 검색 요구 확인 후 도입 |

### 1.3 MVP vs 향후 확장

- MVP 포함: 입금 근거, 소개페이지 초안, 커리큘럼 파싱, 피드백, 사용량
- Phase 1.5: STT 요약, 후기 분류, SNS 카피
- Phase 2 이후: RAG, 멀티턴 어시스턴트, MCP 기반 외부 도구 표준화

## 2. AI 모델 선정

### 2.1 기능별 모델 매핑

| 기능 | 기본 모델 | 폴백 | 선정 근거 |
|------|-----------|------|-----------|
| 입금 매칭 근거 | Amazon Nova Micro/Lite | 룰 기반 근거 | 짧은 JSON 판단, 500ms 제한 |
| 소개페이지 초안 | Nova Pro | Nova Lite/Claude Sonnet | 한국어 카피 품질과 비용 균형 |
| 커리큘럼 파싱 | 규칙 기반 Parser | Nova Lite 보조 | 표준 엑셀 구조는 결정론적 파싱 우선 |
| 피드백 저장 | 모델 없음 | 없음 | 저장·버전 판단 기능 |
| 사용량 조회 | 모델 없음 | Redis stale 값 | 집계 조회 기능 |

### 2.2 Provider 비교

| 항목 | Amazon Nova | Anthropic Claude on Bedrock | OpenAI API |
|------|-------------|-----------------------------|------------|
| 운영 위치 | AWS Bedrock | AWS Bedrock | 외부 API |
| 장점 | AWS 통합, 가격 성능, 모델 라우팅 | 고품질 긴 문장 생성 | 모델 선택 폭과 생태계 |
| 단점 | 품질 검증 필요 | 비용과 접근 승인 부담 | AWS 계정 밖 비용·보안 경계 |
| MVP 판단 | 기본 선택 | 품질 폴백 후보 | 비상 폴백 후보 |

### 2.3 모델 선정 근거

- AWS 클라우드 기준이므로 Bedrock 우선 적용
- 공식 Bedrock 문서상 Nova와 Claude 계열 모두 지원 모델 목록에 포함됨
- Bedrock 가격은 모델·Provider·tier별로 변동되므로 운영 직전 가격표 재확인 필요
- 입금 근거는 판단과 설명이 짧아 최소 적합 모델과 룰 폴백이 적합함
- 소개페이지는 문장 품질 차이가 크므로 Nova Pro를 기본으로 두고 프롬프트 A/B 평가 수행
- Claude 계열은 품질 폴백으로 열어두되, 계정·리전 접근 승인과 예산 한도 확인 후  
  활성화함

### 2.4 LLM API 배포 설정

| 항목 | 설정 |
|------|------|
| Provider | Amazon Bedrock Runtime |
| 호출 API | Converse API 우선, 모델별 native API는 예외 케이스만 사용 |
| 인증 | EKS IRSA 기반 IAM Role |
| 리전 | ap-northeast-2 우선, 모델 미지원 시 us-east-1 inference profile 검토 |
| 모델 ID | SSM Parameter Store에서 기능별 alias로 관리 |
| 프롬프트 | `prompt_template` 테이블과 Redis 활성 프롬프트 캐시 사용 |
| Guardrails | 개인정보·광고성 문구 필터부터 단계 적용 |

## 3. AI API 연동 설계

### 3.1 엔드포인트

| Method | Path | 목적 | Timeout |
|--------|------|------|:-------:|
| POST | `/infer/match` | 입금 매칭 근거 생성 | 500ms |
| POST | `/content/course-pages` | 소개페이지 초안 3안 생성 | 3s |
| POST | `/parse/curriculum` | 커리큘럼 엑셀 구조화 | 2s |
| POST | `/feedback/inferences` | 추론 피드백 저장 | 200ms |
| GET | `/usage/{instructorId}` | 강사별 AI 사용량 조회 | 200ms |

상세 요청·응답 스키마는 `docs/design/api/ai-svc-api.yaml`을 기준으로 함.

### 3.2 공통 요청 헤더

| 헤더 | 설명 |
|------|------|
| `Authorization` | 내부 service-jwt |
| `X-Correlation-Id` | 서비스 간 추적 ID |
| `X-Instructor-Id` | 강사 ID |
| `X-Timeout-Ms` | 호출자 허용 timeout |
| `X-Feature-Key` | AI 기능 키 |

### 3.3 Rate Limiting 및 토큰 관리

| 키 | 기준 | 차단 시 응답 |
|----|------|--------------|
| `ai:rate:{instructorId}:match` | 분당 30회 | 룰 기반 근거 |
| `ai:rate:{instructorId}:course-copy` | 분당 5회 | 템플릿 초안 |
| `ai:rate:{instructorId}:curriculum` | 분당 10회 | 수기 입력 전환 |
| `ai:usage:{instructorId}:{yyyymm}` | 월 예산 90% 경고 | 업그레이드 CTA |

### 3.4 에러 핸들링 및 재시도

| 오류 | 처리 |
|------|------|
| 400 | 재시도 없음, 검증 오류 반환 |
| 429 | 즉시 폴백, 재시도 없음 |
| 500/503 | 1회 짧은 재시도 후 Circuit Breaker 카운트 |
| Timeout | 즉시 폴백 |
| JSON 파싱 실패 | 폴백, 프롬프트 회귀 알림 |

### 3.5 Circuit Breaker 설정

| 항목 | 값 |
|------|----|
| slidingWindowSize | 20 |
| failureRateThreshold | 50% |
| waitDurationInOpenState | 30초 |
| permittedCallsInHalfOpenState | 3 |
| slowCallDurationThreshold | 기능별 timeout의 80% |

## 4. 프롬프트 설계

### 4.1 입금 매칭 근거 프롬프트

| 항목 | 내용 |
|------|------|
| Prompt ID | `payment-match-reason-system-v1.0` |
| 기법 | 구조화 출력 + Few-shot 1개 |
| temperature | 0.1 |
| 출력 | JSON |
| 변수 | `transaction`, `candidates`, `rule_score`, `course_context` |

시스템 규칙:

```text
너는 무통장 입금 매칭 보조자임.
개인정보를 새로 추론하지 않고 입력값만 사용함.
가장 가능성 높은 신청 1건과 confidence, reason을 JSON으로 반환함.
근거는 80자 이내 한국어로 작성함.
불확실하면 selectedEnrollmentId를 null로 반환함.
```

### 4.2 소개페이지 초안 프롬프트

| 항목 | 내용 |
|------|------|
| Prompt ID | `course-page-copy-system-v1.0` |
| 기법 | 구조화 출력 + Few-shot |
| temperature | 0.6 |
| 출력 | 초안 3개 JSON 배열 |
| 변수 | `course`, `curriculum`, `instructor_profile`, `target_segment` |

시스템 규칙:

```text
너는 1인 Zoom 라이브 강사의 강좌 소개페이지 초안을 작성함.
과장 광고, 보장 표현, 허위 이력 표현을 금지함.
각 초안은 headline, body, targetAudience를 포함함.
한국어로 작성하고 초보 수강생이 이해할 수 있는 표현을 사용함.
```

### 4.3 커리큘럼 파싱 프롬프트

| 항목 | 내용 |
|------|------|
| Prompt ID | `curriculum-normalize-system-v1.0` |
| 기법 | Zero-shot + 구조화 출력 |
| temperature | 0.0 |
| 출력 | sessions JSON |
| 변수 | `parsed_rows`, `expected_template`, `warnings` |

커리큘럼은 규칙 기반 Excel Parser를 기본으로 함.  
LLM은 컬럼명이 일부 다르거나 학습목표가 비어 있는 경우 보조 정규화에만 사용함.

### 4.4 프롬프트 버전 관리

- `prompt_template(feature, version, active, regression_passed)` 기준으로 관리함
- 활성 프롬프트는 Redis `ai:prompt:{feature}:active`에 10분 캐싱함
- 변경 시 최소 30건 회귀 케이스를 통과해야 active 전환 가능함
- 피드백 `WRONG` 비율이 5% 초과하면 직전 stable 버전으로 자동 고정함

## 5. AI 기능 아키텍처

### 5.1 AI 파이프라인 전체 흐름

```mermaid
flowchart LR
    A["Backend Request"] --> B["Router"]
    B --> C["UsageLimiter"]
    C --> D["CacheManager"]
    D -->|hit| R["Response + Metadata"]
    D -->|miss| P["PromptBuilder"]
    P --> L["LLMClient"]
    L --> V["ResponseParser"]
    V --> S["InferenceResult 저장"]
    S --> U["UsageService 기록"]
    U --> E["AIUsageRecorded 이벤트"]
    S --> R
    L -->|timeout/error| F["Fallback"]
    F --> R
```

### 5.2 입금 근거 흐름

```mermaid
sequenceDiagram
    participant ENR as enroll-svc
    participant AI as ai-svc
    participant Cache as Redis
    participant LLM as Bedrock

    ENR->>AI: POST /infer/match
    AI->>Cache: ai:response:payment-match:{hash}
    alt cache hit
        Cache-->>AI: cached reason
    else cache miss
        AI->>LLM: structured prompt, timeout 500ms
        alt success
            LLM-->>AI: JSON reason
        else timeout or error
            AI->>AI: rule fallback
        end
    end
    AI-->>ENR: reason + metadata
```

### 5.3 소개페이지 생성 흐름

```mermaid
sequenceDiagram
    participant EDU as edumng-svc
    participant AI as ai-svc
    participant Cache as Redis
    participant LLM as Bedrock
    participant EVT as Event Backbone

    EDU->>AI: POST /content/course-pages
    AI->>Cache: ai:response:course-page:{hash}
    AI->>LLM: course copy prompt
    LLM-->>AI: draft candidates
    AI->>Cache: cache 24h
    AI->>EVT: CourseCopyGenerated
    AI-->>EDU: drafts + metadata
```

### 5.4 서비스 구조

```text
ai-svc/app/ai_svc/
├── routers/
├── services/
├── prompts/
├── parsers/
├── clients/
├── repositories/
├── cache/
├── models/
└── config.py
```

상세 구조는 `docs/design/class/package-structure.md`와 `docs/design/class/ai-svc.puml`을 따름.

## 6. RAG 설계

MVP에서는 RAG를 적용하지 않음.  
입금 근거와 소개페이지 초안은 사용자 입력과 강좌 컨텍스트만으로 충분함.  
Phase 1.5에서 디스코드 어시스턴트 또는 강의 자료 검색이 요구될 때 재검토함.

재검토 시 기본안:

| 항목 | 후보 |
|------|------|
| 데이터 소스 | 강의 자료, FAQ, 디스코드 Q&A |
| Embedding | Amazon Titan Text Embeddings 또는 Cohere Embed Multilingual |
| Vector DB | Aurora PostgreSQL pgvector 또는 OpenSearch Serverless |
| 평가 | RAGAS, 정답률, 출처 정확도 |

## 7. Function Calling 설계

MVP에서는 LLM Function Calling을 적용하지 않음.  
외부 시스템 상태 변경은 Spring 서비스가 명시적 API와 이벤트로 수행함.  
AI 서비스는 구조화 JSON 생성과 내부 Parser 호출만 담당함.

Phase 2 검토 후보:

| 도구 | 목적 | 보안 기준 |
|------|------|-----------|
| `normalize_curriculum_rows` | 커리큘럼 행 정규화 | 파일 ID 범위 제한 |
| `validate_course_claims` | 소개페이지 과장 표현 점검 | 읽기 전용 |

## 8. MCP 설계

MVP에서는 MCP 서버를 제공하지 않음.  
표준화된 외부 도구 연동이 필요한 시점에 별도 MCP 서버를 검토함.

## 9. MAS 설계

MVP에서는 Multi-Agent System을 적용하지 않음.  
기능별 단일 체인과 명시적 서비스 로직으로 충분함.  
품질 평가 자동화가 필요해지면 `PromptEvaluator` 단일 워크플로우부터 도입함.

## 10. 멀티턴 대화 설계

MVP에는 대화형 AI 세션이 없음.  
Phase 2에서 강사 운영 어시스턴트를 도입할 경우 Redis 세션 30분 TTL을 기본으로 함.

## 11. 멀티모달 AI 설계

| 영역 | MVP 적용 | 전략 |
|------|:--------:|------|
| Excel | O | 규칙 기반 Parser, LLM 보조 정규화 |
| PDF | X | 수료증 생성은 템플릿 기반, AI 미사용 |
| STT | X | Phase 1.5 후보 |
| VLM | X | 강좌 이미지 분석 요구 없음 |
| TTS | X | 제품 가치와 직접 연결 없음 |

## 12. 외부 데이터 소스 통합 설계

웹검색, YouTube, 외부 실시간 데이터 소스는 MVP 범위 제외함.  
소개페이지 초안은 강사가 입력한 강좌 정보, 커리큘럼, 프로필만 사용함.  
허위 이력과 외부 사실 생성 위험을 줄이기 위함.

## 13. Local LLM 설계

MVP에서는 Local LLM을 적용하지 않음.  
1인 SaaS 초기 운영에서는 GPU 운영 부담이 비용 절감 효과보다 큼.  
개인정보 규제 또는 오프라인 요구가 생길 경우 Ollama/vLLM 기반 별도 배포를 검토함.

## 14. 성능 및 비용 최적화

### 14.1 토큰 사용량 예측

| 기능 | 입력 tokens | 출력 tokens | 월 호출 가정 | 최적화 |
|------|:-----------:|:-----------:|:------------:|--------|
| 입금 근거 | 800 | 120 | 30,000 | 캐시, 룰 폴백 |
| 소개페이지 | 3,000 | 1,200 | 2,000 | 사전 생성, 재생성 제한 |
| 커리큘럼 보조 | 1,500 | 800 | 1,000 | 규칙 파싱 우선 |
| 피드백 | 0 | 0 | 3,000 | 모델 미사용 |
| 사용량 조회 | 0 | 0 | 20,000 | Redis 캐시 |

정확한 월간 비용은 운영 직전 Bedrock 가격표와 실제 모델 ID 기준으로 재계산함.

### 14.2 캐싱 전략 상세

| 키 | TTL | 무효화 |
|----|-----|--------|
| `ai:response:payment-match:{hash}` | 24시간 | 거래 후보 변경 시 |
| `ai:response:course-page:{hash}` | 24시간 | 강좌·프로필·커리큘럼 변경 시 |
| `ai:prompt:{feature}:active` | 10분 | 프롬프트 active 변경 시 |
| `ai:usage:{instructorId}:{yyyymm}` | 1시간 | AIUsageRecorded |
| `ai:circuit:{provider}` | 30초 | half-open 성공 시 |

### 14.3 배치 처리 가능 영역

- 소개페이지 초안은 강좌 등록 후 비동기 큐 처리 가능
- 프롬프트 회귀 테스트는 nightly batch로 실행
- 사용량 집계는 Redis 카운터를 월별 PostgreSQL 레코드로 병합

## 15. 모니터링 및 품질 관리

### 15.1 AI 응답 품질 지표

| 지표 | 목표 | Alert |
|------|:----:|-------|
| AI 생성 성공률 | 95% 이상 | 90% 미만 10분 지속 |
| 입금 근거 timeout 비율 | 5% 이하 | 10% 초과 |
| JSON 파싱 실패율 | 1% 이하 | 5% 초과 |
| 피드백 WRONG 비율 | 3% 이하 | 5% 초과 |
| 월 예산 사용률 | 80% 이하 | 90% 초과 |

### 15.2 프롬프트 성능 추적

- feature, prompt_version, model_used, latency_ms, token_usage 저장
- 프롬프트 변경 전후 성공률, WRONG 비율, 평균 토큰 비교
- 소개페이지 초안은 강사의 선택률과 재생성률을 품질 신호로 사용

### 15.3 A/B 테스트 전략

| 대상 | 방식 | 승격 기준 |
|------|------|-----------|
| 소개페이지 초안 | 강사 10%에 variant 노출 | 선택률 +10%, WRONG 증가 없음 |
| 입금 근거 문구 | 내부 샘플 100건 오프라인 평가 | 정확도 98% 이상 |
| 커리큘럼 정규화 | 표준 엑셀 30건 회귀 평가 | 파싱 실패 0건 |

### 15.4 장애 대응 시나리오

| 시나리오 | 감지 | 자동 대응 | 수동 대응 |
|----------|------|-----------|-----------|
| Bedrock timeout 증가 | p95 latency | 룰·템플릿 폴백 | 모델·리전 전환 |
| 파싱 실패 증가 | parser_error_rate | 이전 프롬프트 고정 | 실패 샘플 분석 |
| 비용 급증 | usage budget | 기능별 Rate Limit | 플랜 한도 조정 |
| Provider 장애 | Circuit Open | fallback model 비활성/전환 | 장애 공지 확인 |

## 16. HighLevel 아키텍처 일치성 검증

| 기존 산출물 항목 | 본 설계서 구현 | 일치 |
|------------------|----------------|:----:|
| AI는 핵심 흐름의 필수 의존성 아님 | 모든 LLM 호출에 폴백 정의 | O |
| Bedrock 우선 AWS 설계 | Bedrock Runtime, IRSA, SSM 사용 | O |
| API 경계 | `ai-svc-api.yaml`의 5개 API 유지 | O |
| 클래스 구조 | Router, Service, PromptBuilder, LLMClient 유지 | O |
| 데이터 구조 | prompt, inference, feedback, usage 저장 | O |
| Redis DB 3 | AI 응답·프롬프트·사용량 캐시 사용 | O |
| RAG MVP 제외 | Phase 1.5 이후 재검토 | O |

## 17. 구현 우선순위 및 일정

| 순서 | 작업 | 산출물 |
|:---:|------|--------|
| 1 | FastAPI 기본 구조와 service-jwt 검증 | ai-svc skeleton |
| 2 | 커리큘럼 Excel Parser | `/parse/curriculum` |
| 3 | 입금 근거 룰 폴백과 캐시 | `/infer/match` 기본 동작 |
| 4 | Bedrock LLMClient와 PromptRepository | LLM 호출 공통화 |
| 5 | 소개페이지 초안 생성 | `/content/course-pages` |
| 6 | 피드백·프롬프트 버전 관리 | `/feedback/inferences` |
| 7 | 사용량·비용 한도 | `/usage/{instructorId}` |
| 8 | 모니터링·알림·회귀 테스트 | 운영 품질 게이트 |

## 18. 참고 공식 문서

| 항목 | 경로 |
|------|------|
| Bedrock 모델 사용 | https://docs.aws.amazon.com/bedrock/latest/userguide/foundation-models-reference.html |
| Bedrock 모델 목록 | https://docs.aws.amazon.com/bedrock/latest/userguide/model-cards.html |
| Bedrock 가격 | https://aws.amazon.com/bedrock/pricing/ |
| Claude on Bedrock | https://docs.claude.com/en/api/claude-on-amazon-bedrock |
