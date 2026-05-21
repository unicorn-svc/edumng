# 종합 개발 계획서

> 작성: 아키 (소프트웨어 아키텍트)  
> 작성일: 2026-05-20  
> 프로젝트: edumng (1인 Zoom 라이브 강사 모집·출결·수료 통합 관리 SaaS)  
> 근거 문서: high-level-architecture.md, logical-architecture.md, ai-service-design.md,  
> docs/design/api/*.yaml, docs/design/class/*.puml, docs/design/database/*.md, userstory.md

## 0. 개발 범위

- **선택된 개발 단계**: Phase 2 — Materialized View, CQRS 일부, Bulkhead 고도화  
  (조회·운영 부하 대응)
- **선택 이유**: high-level-architecture.md §14에서 Phase 2는 콕핏 1뷰 P95 1.5초·  
  통계 대시보드 응답성·외부 API 장애 격리를 강화하는 단계로 명시됨.  
  운영 사고 카운터·DLQ 대응 등 Phase 1 MVP 운영 중 식별된 병목 해소가 목표임.
- **범위 요약**:
  - **신규 구현 시 Phase 2 패턴 통합 적용**: Phase 1 MVP 코드베이스가 부재하므로  
    3개 서비스 신규 구축 시 MV·CQRS Read Model·Bulkhead 설계를 처음부터 반영함
  - **Materialized View**: edumng-svc 콕핏 집계용 Read Model 테이블/뷰 도입  
    (신청·입금·출결·수료 요약)
  - **CQRS 일부**: enroll-svc·edumng-svc 조회 전용 Read DAO 분리, Outbox 이벤트 기반 Read Side 갱신
  - **Bulkhead 고도화**: Resilience4j ThreadPoolBulkhead 적용 — 콕핏 fan-out, Zoom/Discord 외부 API,  
    ai-svc 호출 경로별 스레드풀 격리
- **제외 범위**:
  - Phase 1 단독 MVP 진행 (Phase 2 통합 구현으로 대체)
  - Phase 1.5: STT 요약(UFR-AI-020), 후기 분류(UFR-AI-030), SNS 카피(UFR-AI-040 일부), 미수료자  
    위로(UFR-LIV-070), 다음 기수 우선 안내(UFR-ENR-090)
  - Phase 3: Event Sourcing, Deployment Stamps, Multi-Region

## 1. 마이크로서비스 목록

| 서비스명 | 설명 | 주요 API 수 | 의존 서비스 | 아키텍처 패턴 | 포트 | 언어 |
|---------|------|------------|-----------|-------------|------|------|
| enroll-svc | 수강신청·대기열·거래내역·입금 매칭·확정·환불·CRM | 8개 | edumng-svc(이벤트), ai-svc(동기) | Clean Architecture | 8080 | Java 25 / Spring Boot 4.0 |
| edumng-svc | 강사온보딩·강좌·Zoom·출결·수료·알림·콕핏·Saga | 12개 | enroll-svc(동기), ai-svc(동기), 외부(Zoom/Discord) | Layered Architecture | 8081 | Java 25 / Spring Boot 4.0 |
| ai-svc | AI 추론(입금 근거·소개페이지·커리큘럼)·피드백·사용량 | 5개 | Bedrock, MSK | FastAPI Router-Service | 8000 | Python 3.14 / FastAPI 0.136 |

- 공통 모듈: `com.unicorn.edumng.common` (BaseTimeEntity, ApiResponse, ErrorCode, EventEnvelope 등)
- ADR-001 기준 MVP 서비스 수 3개로 제한

## 2. 서비스 간 의존관계

```mermaid
graph LR
  FE["Web/Mobile Frontend<br/>Next.js 16.2"] --> GW["API Gateway<br/>AWS API Gateway"]
  GW --> ENR["enroll-svc :8080<br/>Clean Architecture"]
  GW --> EDU["edumng-svc :8081<br/>Layered Architecture"]
  GW --> AI["ai-svc :8000<br/>FastAPI"]

  ENR -->|"POST /infer/match (동기 500ms)"| AI
  EDU -->|"POST /content/course-pages (동기/비동기)"| AI
  EDU -->|"POST /parse/curriculum (동기 2s)"| AI
  EDU -->|"GET /cockpit 집계 (800ms, 캐시 폴백)"| ENR

  ENR -->|"EnrollmentSubmitted, PaymentConfirmed, RefundRequested"| EVT["Event Backbone<br/>MSK Serverless"]
  EDU -->|"CoursePublished, ZoomInviteIssued, AttendanceCalculated, CompletionConfirmed"| EVT
  AI -->|"AICardEnriched, CourseCopyGenerated, AIUsageRecorded"| EVT

  EVT -->|"입금 안내·확정 후속 Saga"| EDU
  EVT -->|"수강생 이력 반영"| ENR

  ENR --> BANK["거래내역 Gateway (외부 웹훅)"]
  EDU --> ZOOM["Zoom API (외부)"]
  EDU --> DISCORD["Discord API (외부)"]
  EDU --> NOTI["Email/SMS/알림톡 (외부)"]
  EDU --> PG["PG API (외부)"]
  AI --> BEDROCK["Amazon Bedrock"]

  ENR --> REDIS1["ElastiCache Redis DB1"]
  EDU --> REDIS2["ElastiCache Redis DB2"]
  AI --> REDIS3["ElastiCache Redis DB3"]
  ENR --> RDS1["RDS PostgreSQL<br/>enroll_svc"]
  EDU --> RDS2["RDS PostgreSQL<br/>edumng_svc"]
  AI --> RDS3["RDS PostgreSQL<br/>ai_svc"]
  EDU --> SQS["SQS + DLQ<br/>PDF 발급"]
```

### 동기 호출 관계 요약

| 호출자 | 피호출자 | 경로 | 제약 |
|--------|---------|------|------|
| enroll-svc | ai-svc | POST /api/v1/internal/infer/match | 500ms 타임아웃, 룰 기반 폴백 |
| edumng-svc | ai-svc | POST /api/v1/internal/content/course-pages | 3s 타임아웃, 동기/비동기 |
| edumng-svc | ai-svc | POST /api/v1/internal/parse/curriculum | 2s 타임아웃 |
| edumng-svc | enroll-svc | GET 콕핏 집계 fan-out | 800ms, stale cache 폴백 |
| edumng-svc | enroll-svc | 환불 Saga 보상(신청 취소·정원 복원) | 동기, 재시도 |

### 비동기 이벤트 관계

- enroll-svc → edumng-svc: `EnrollmentSubmitted`, `PaymentConfirmed`, `RefundRequested`
- edumng-svc → enroll-svc: `CompletionConfirmed`, `CourseSagaCompleted`
- ai-svc → 양 서비스: `AICardEnriched`, `CourseCopyGenerated`, `AIUsageRecorded`

## 3. 백킹서비스 요구사항

| 백킹서비스 | 종류 | 필요 여부 | 용도 | 사용 서비스 | 설정 정보 |
|-----------|------|---------|------|-----------|---------|
| PostgreSQL | RDBMS | O | 업무 데이터, Outbox/Inbox, 트랜잭션 | enroll-svc, edumng-svc, ai-svc | ver 15+, 포트 5432, 스키마: enroll_svc/edumng_svc/ai_svc |
| Redis | Cache | O | 콕핏 캐시, 매칭 큐, 멱등성, Saga 상태, 세션 | 3개 서비스 전체 | ver 7.x, 포트 6379, DB0(공통)·DB1(enroll)·DB2(edumng)·DB3(ai)·DB4(이벤트) |
| MSK (Kafka) | Message Broker | O | 도메인 이벤트 Pub/Sub, Outbox relay, DLQ | 3개 서비스 전체 | MSK Serverless, Avro/JSON Schema, BACKWARD 호환 |
| SQS | Work Queue | O | PDF 수료증 발급, AI enrichment 비동기 | edumng-svc Worker | SQS + DLQ 쌍, KEDA depth 기반 스케일 |
| S3 | Object Storage | O | 수료증 PDF, 업로드 파일, 정적 자산 | edumng-svc | KMS 암호화, versioning |
| Secrets Manager | Secret Store | O | 계좌 자격증명, OAuth 토큰, 외부 API 키 | 3개 서비스 전체 | IRSA 기반 접근, KMS CMK |
| SSM Parameter Store | Config Store | O | LLM 모델 alias, 환경 설정 | ai-svc 중심 | `/edumng/ai-svc/...` prefix |
| Bedrock | LLM Runtime | O | LLM 추론 | ai-svc | Converse API, ap-northeast-2 |
| Prism Mock | API Mock | O | 백엔드 미구현 시 계약 기반 목 서버 | FE, 서비스 간 계약 테스트 | ai-svc-api.yaml 마운트, 포트 4010 |

## 4. AI 서비스 범위

- **포함 여부**: 포함 (MVP 3개 서비스 중 하나, ADR-001/004)
- **판단 근거**:  
  - ai-service-design.md §1.2 P1 우선순위 5종 기능 모두 MVP 포함  
  - HighLevel §1.2/§4.3에서 ai-svc는 MVP 필수 서비스로 확정  
  - ADR-004: 핵심 거래 흐름의 필수 의존성에서는 제외 (Bulkhead·폴백 적용 대상)
- **Phase 2 관련성**:
  - **Bulkhead 고도화**: Circuit Breaker(slidingWindow 20, failureRate 50%) + Rate Limit으로  
    LLM 장애를 enroll-svc/edumng-svc에서 격리
  - **CQRS 일부**: 사용량 조회는 Redis 카운터(쓰기) + PostgreSQL `ai_usage_record` 월별 집계(읽기)  
    분리 — P95 200ms 보장
  - **Materialized View 간접 적용**: `ai_usage_record` 월별 사전 집계가 조회 응답성 역할 수행
- **포함 엔드포인트 (5종, 모두 `/api/v1/internal` prefix)**:

| 엔드포인트 | 메서드 | 설명 | 우선순위 | Timeout |
|-----------|--------|------|---------|:-------:|
| /api/v1/internal/infer/match | POST | 입금 매칭 근거 생성 | P1 | 500ms |
| /api/v1/internal/content/course-pages | POST | 강좌 소개페이지 초안 3안 생성 | P1 | 3s |
| /api/v1/internal/parse/curriculum | POST | 커리큘럼 엑셀 구조화 JSON 변환 | P1 | 2s |
| /api/v1/internal/feedback/inferences | POST | AI 추론 결과 피드백 적재 | P1 | 200ms |
| /api/v1/internal/usage/{instructorId} | GET | 강사별 AI 사용량·비용 한도 조회 | P1 | 200ms |

- **사용 모델**:
  - 입금 매칭 근거: Amazon Nova Micro/Lite (폴백: 룰 기반 근거)
  - 소개페이지 초안: Amazon Nova Pro (폴백: Nova Lite / Claude Sonnet)
  - 커리큘럼 파싱: 규칙 기반 Parser 우선, 보조 Nova Lite
  - 피드백·사용량: LLM 미사용
- **Provider**: Amazon Bedrock Runtime (Converse API 우선), EKS IRSA 기반 IAM Role 인증
- **Phase 1.5 제외**: STT 요약, 후기 분류, SNS 카피 — 본 개발 범위 제외

## 5. 프론트엔드 범위

| 페이지 | 주요 기능 | 연동 API | 우선순위 | 프로토타입 |
|-------|----------|---------|---------|----------|
| 홈 (강사 콕핏) | D-Day 액션 카드, 운영 지표 4종, SSE 실시간 피드 | GET /api/v1/cockpit/summary, GET /api/v1/cockpit/events | P1 | 01-home.html |
| 강의 목록 | 카드 목록, 상태 4종 필터, KPI 3개 | GET /api/v1/courses | P1 | 02-course-list.html |
| 강의 개설 (1-step 통합) | 기본정보·회차일정·커리큘럼·강사 프로필·약관·7종 자동점검·AI 소개페이지 | POST /api/v1/courses, /subscriptions/usage-check, /internal/parse/curriculum, /internal/content/course-pages | P1 | 03-course-create.html |
| 강의 상세 (모집 현황) | 정원 진행률, 채널 유입 표, Swipe-to-Confirm 입금 큐, AI 매칭 근거 | GET /enrollment-summary, GET /payments/matches, POST /payments/matches/{id}/confirm | P1 | 04-course-detail.html |
| 수강생 목록·검색 | 통합 검색, 상태 5종 필터, 강좌·기수 필터 | GET /api/v1/students | P1 | 05-student-list.html |
| 수강생 상세 | 수강 이력, 회차별 출결 셀, 결제·환불·디스코드·알림 이력 | GET /students/{id}/profile, POST /refunds | P1 | 06-student-detail.html |
| 회차 출결 체크 | Zoom 자동 수집, 결석자 녹화본, 강사 재량 보정 | POST /webhooks/zoom/attendance, GET /attendance | P1 | 07-attendance.html |
| 통계 대시보드 | 핵심 지표 4종, 기수별 LTV 코호트, 채널 전환, 사고 카운터 | GET /api/v1/cockpit/summary | P2 | 08-stats.html |
| 강의 소개페이지 (공개) | AI 헤드라인, 커리큘럼 표, 강사 카드, 약관 6종 푸터, Sticky CTA | GET /courses/{id}/public, GET /internal/content/course-pages | P1 | 09-public-course.html |
| 신청 폼 (수강생용) | 3단계, 좌석 5분 락 타이머, 6종+선택 동의, 만 13세 검증 | POST /api/v1/enrollments | P1 | 10-enroll-form.html |
| 마이페이지 | 강사 온보딩(계좌·Zoom·Discord·알림), 약관·프로필 사전 등록, 구독·추천코드·AI 사용량 | POST /onboarding/instructors, POST /subscriptions/payments | P1 | 11-my.html |
| 후기·SNS 카드 (Phase 1.5) | AI 분류, 카드 템플릿 3종, SNS 카피 3안 | GET /internal/feedback/inferences | P2 | 12-reviews.html |

- **프로토타입 경로**: `docs/plan/design/uiux/prototype/`
- **Phase 2 적용**: 콕핏 P95 1.5초 달성을 위한 SWR/React Query stale-while-revalidate, Bulkhead별  
  타임아웃·에러 핸들링 분리, MV 기반 통계 응답 수신 구조 정렬

## 6. 개발 순서 (Phase별)

> **본 절의 "Phase 1~4"는 개발 진행 단계**(환경 구성 → 병렬 개발 → 통합 → QA)를  
> 의미하며, 로드맵의 "Phase 2"(MV·CQRS·Bulkhead) 범위와는 별개임.

### Phase 1: 환경 구성

#### 백엔드
- Gradle 멀티모듈 프로젝트 생성 (`common`, `enroll-svc`, `edumng-svc`)
- `common` 모듈 구현 (BaseTimeEntity, ApiResponse, ErrorCode, BusinessException, EventEnvelope 등)
- PostgreSQL 스키마 생성 (`enroll_svc`, `edumng_svc`)
- Redis 논리 DB 할당 (DB 0~4)
- MSK 토픽 생성 (서비스별 도메인 이벤트 + `.dlq` 토픽)
- Prism Mock 서버 기동 (`ai-svc-api.yaml` 마운트)
- SecurityConfig, JwtTokenProvider 구현

#### 프론트엔드
- Next.js 16.2.x / TypeScript 6.0.x / React 19.2.x 프로젝트 초기화
- 디렉토리 구조 (`app/`, `components/`, `lib/`, `hooks/`, `types/`)
- 디자인 토큰 (Teal #0E9F8E, common.css 기반)
- API 클라이언트 (Axios, JWT Bearer 자동 주입)
- 환경 변수 (`.env.local`: API Gateway URL, Prism Mock 포트)
- ESLint·Prettier·Husky pre-commit

#### AI
- Python 3.14.x / FastAPI 0.136.x / Pydantic 2.13.x 초기화 (`ai-svc/app/ai_svc/`)
- 패키지 구조: `routers/`, `services/`, `prompts/`, `parsers/`, `clients/`, `repositories/`, `cache/`, `models/`
- PostgreSQL `ai_svc` 스키마 + 4개 테이블 DDL  
  (`prompt_template`, `ai_inference_result`, `inference_feedback`, `ai_usage_record`)
- Redis DB 3 연결 + 키 prefix 정책
- service-jwt 검증 미들웨어, IRSA 기반 Bedrock 클라이언트, SSM/Secrets Manager 연동
- OpenTelemetry, 헬스체크, correlation_id 미들웨어

#### 백킹서비스
- RDS PostgreSQL 15 Multi-AZ 인스턴스 (서비스별 스키마 분리)
- ElastiCache Redis 7.x Multi-AZ
- MSK Serverless 클러스터, Schema Registry
- SQS + DLQ (PDF 발급 전용 큐)
- S3 버킷 (수료증·업로드), Secrets Manager, SSM Parameter Store

### Phase 2: API 계약 기반 병렬 개발

#### 백엔드 서비스 개발 순서: `enroll-svc` → `edumng-svc` (부분 병렬)

**enroll-svc 구현 순서**

| 순서 | 레이어 | 주요 대상 |
|------|--------|----------|
| 1 | Domain | Enrollment, PaymentMatch, Refund, SeatLockPolicy, RefundPolicy |
| 2 | UseCase (in port) | SubmitEnrollmentUseCase, ReceiveTransactionWebhookUseCase, ConfirmPaymentMatchUseCase |
| 3 | Gateway (out port) | EnrollmentGateway, TransactionInboxGateway, PaymentMatchGateway |
| 4 | Infra Entity/Repository | EnrollmentEntity, PaymentMatchEntity, TransactionInboxEntity |
| 5 | Application Service | EnrollmentApplicationService, PaymentApplicationService |
| 6 | Controller | EnrollmentController, PaymentController, TransactionWebhookController |
| 7 | Outbox/Event | EventBackboneGateway, Outbox relay |
| 8 | Cache (Redis DB1) | cockpit:enrollment, cockpit:payment-match, idempotency:* |
| 9 | 환불 흐름 | RefundApplicationService, RefundController, 보상 UseCase |
| 10 | CQRS Read Model | EnrollmentReadDao, PaymentMatchReadDao (Outbox 기반 갱신) |
| 11 | 테스트 | 단위(Domain/UseCase), 통합(Controller+DB), 계약(Prism) |

**edumng-svc 구현 순서**

| 순서 | 레이어 | 주요 대상 |
|------|--------|----------|
| 1 | Domain | Instructor, Course, CourseSession, LiveMeeting, SagaInstance |
| 2 | Service | OnboardingService, CourseService, LiveMeetingService |
| 3 | Repository/Entity | InstructorEntity, CourseEntity, LiveMeetingEntity, AttendanceRecordEntity |
| 4 | Controller | InstructorOnboardingController, CourseController, LiveMeetingController |
| 5 | External Client | ZoomClient, AiSvcClient, EnrollSvcClient, SecretStoreClient |
| 6 | 출결/수료 흐름 | AttendanceService, CompletionService, ZoomAttendanceWebhookController |
| 7 | 알림·Saga | NotificationService, SagaService, SagaController |
| 8 | 콕핏 BFF | CockpitService (fan-out + stale cache + Bulkhead), CockpitController, SSE |
| 9 | 구독/결제 | SubscriptionService, SubscriptionController |
| 10 | Cache (Redis DB2) | cockpit:live, cockpit:completion, saga:status |
| 11 | Materialized View | cockpit_summary_mv (Outbox 이벤트 기반 갱신) |
| 12 | Outbox/Event | EventPublisher, MSK 구독 리스너 |
| 13 | Bulkhead | Resilience4j ThreadPoolBulkhead (cockpit-fanout, zoom, discord, ai-svc 풀 분리) |
| 14 | 테스트 | 단위(Service/Domain), 통합(Controller+DB), 계약(Prism) |

#### 프론트엔드 페이지 개발 순서 (Prism Mock 기반)

마이페이지(11) → 홈 콕핏(01) → 강의 개설(03) → 강의 상세(04) → 수강생 목록(05)  
→ 수강생 상세(06) → 회차 출결(07) → 공개 소개(09) → 신청 폼(10) → 통계 대시보드(08)

#### AI 서비스 개발 순서

1. FastAPI skeleton + service-jwt 검증 (5개 라우터 + Pydantic 모델)
2. 커리큘럼 Excel Parser (`/parse/curriculum`): 규칙 기반 우선, `NEEDS_MANUAL_INPUT` 폴백
3. 입금 근거 룰 폴백 + 캐시 (`/infer/match`): CacheManager, `ai:response:payment-match:{hash}` 24h TTL
4. Bedrock LLMClient + PromptRepository: ProviderRegistry, CircuitBreaker, Converse API, 프롬프트 10분 캐시
5. 소개페이지 초안 (`/content/course-pages`): 3안 JSON 구조화, 금칙어 검증, `CourseCopyGenerated` 발행
6. 피드백 + 프롬프트 버전 (`/feedback/inferences`): WRONG 비율 5% 초과 시 직전 stable 자동 고정
7. 사용량 + 비용 한도 (`/usage/{instructorId}`): Redis 카운터 + PostgreSQL 월별 집계
8. 모니터링·알림·회귀 테스트 배치

### Phase 3: 통합 연동

- Prism Mock URL → 실제 API Gateway URL 환경 변수 전환
- JWT 인증 플로우 연동 (로그인 → Access Token → Authorization 헤더 자동 주입)
- SSE 실제 연결 (`GET /api/v1/cockpit/events`) 및 EventSource 재연결 로직
- 엑셀 업로드 → `POST /api/v1/internal/parse/curriculum` 실연동
- 수료증 PDF 폴링 → `POST /api/v1/courses/{courseId}/completion-calculations`
- 이벤트 백본 통합: Outbox relay 가동, edumng-svc Saga 리스너 활성
- 외부 어댑터 통합: Zoom OAuth·웹훅, Discord 봇, 거래내역 Gateway 서명검증

### Phase 4: 테스트 및 QA

- 단위 테스트: Domain/UseCase/Service 100% 커버, Mockito·pytest 기반
- 통합 테스트: Testcontainers(PostgreSQL/Redis/LocalStack) 기반 Controller+DB 검증
- 계약 테스트: Prism 기반 OpenAPI 계약 검증, swagger-cli validate 통과
- E2E 테스트: Playwright + auth mock 패턴 (MEMORY.md project_e2e_strategy 참조)
- 부하 테스트: 콕핏 P95 1.5초, AI 동기 500ms 폴백 동작 검증 (k6 또는 Gatling)
- Phase 2 검증: Materialized View 갱신 지연, CQRS Read Model 일관성, Bulkhead 격리 동작
- 보안 리뷰: PII 마스킹, 웹훅 서명검증, JWT 만료·갱신
- DR 리허설: RDS 백업 복원, S3 versioning 복원, IaC 재생성

## 7. 아키텍처 결정사항 (ADR 요약)

### 7.1 기존 ADR (high-level-architecture.md §13.1)

| ID | 결정 사항 | 상태 | 이유 | Phase 2 영향 |
|----|-----------|------|------|------------|
| ADR-001 | MVP 서비스 수를 3개로 제한 | Accepted | 운영 복잡도·배포 비용 최소화 | Phase 2 구현 시에도 서비스 수 유지 |
| ADR-002 | enroll-svc는 Clean Architecture | Accepted | 입금·환불·멱등성 도메인 규칙 보호 | CQRS Read Model을 Adapter 계층으로 격리 |
| ADR-003 | edumng-svc는 Layered Architecture | Accepted | MVP 통합 운영 서비스 구현 속도 우선 | Service 계층에 Bulkhead 적용 |
| ADR-004 | AI를 핵심 거래 흐름의 필수 의존성에서 제외 | Accepted | LLM 장애 격리 | Bulkhead·Circuit Breaker 핵심 적용 대상 |
| ADR-005 | Event Sourcing은 MVP 보류 | Accepted | Inbox/Outbox/Saga로 감사·복구 충족 | Phase 2에서도 미적용, Phase 3 검토 |
| ADR-006 | AWS 관리형 서비스 우선 | Accepted | 1인 SaaS 운영 부담 감소 | Materialized View는 RDS PostgreSQL native MV |

### 7.2 Phase 2 신규 ADR

| ID | 결정 사항 | 상태 | 근거 |
|----|-----------|------|------|
| ADR-007 | CQRS Read Model 적용 범위는 enroll-svc·edumng-svc 콕핏·통계 조회 경로에 한정 | Accepted | 쓰기 도메인 복잡도 보호 유지, 조회 부하만 분리 |
| ADR-008 | Read Model 동기화는 Outbox 이벤트 기반 비동기 갱신 | Accepted | 단일 트랜잭션 부담 회피, 최종 일관성 허용 (콕핏 stale cache 정책과 정합) |
| ADR-009 | Materialized View는 RDS PostgreSQL 네이티브 MV + Read Model 테이블 혼합 | Accepted | 콕핏 요약은 빈번 갱신 → 테이블, 통계 대시보드 코호트는 → MV |
| ADR-010 | Bulkhead는 Resilience4j ThreadPoolBulkhead 사용, 풀 분리 정책: cockpit-fanout / external-zoom / external-discord / external-ai-svc / external-bank | Accepted | 외부 API 장애가 핵심 거래 흐름 스레드풀을 잠식하지 않도록 격리 |
| ADR-011 | ai-svc는 자체 Bulkhead 비적용, 호출자(enroll-svc/edumng-svc)의 Bulkhead 풀로 격리 | Accepted | ai-svc는 폴백·캐시 보유, ADR-004 정책과 정합 |
| ADR-012 | MV/Read Model 갱신 지연 허용 SLA: 콕핏 60초, 통계 5분 | Accepted | 응답성 P95 1.5초 우선, 정합성은 SSE 카드 단위 보정 |

## 8. 서비스별 입력 파일 매핑

| 서비스 | API 명세 | DB 설계 | 패키지 구조 | 클래스 설계 | 시퀀스 |
|--------|---------|---------|-----------|-----------|-------|
| enroll-svc | docs/design/api/enroll-svc-api.yaml | docs/design/database/enroll-svc.md, enroll-svc-erd.puml, enroll-svc-schema.md | docs/design/class/package-structure.md §3 | docs/design/class/enroll-svc.puml, enroll-svc-summary.md | docs/design/sequence/inner/enroll-svc-*.puml |
| edumng-svc | docs/design/api/edumng-svc-api.yaml | docs/design/database/edumng-svc.md, edumng-svc-erd.puml, edumng-svc-schema.md | docs/design/class/package-structure.md §4 | docs/design/class/edumng-svc.puml, edumng-svc-summary.md | docs/design/sequence/inner/edumng-svc-*.puml |
| ai-svc | docs/design/api/ai-svc-api.yaml | docs/design/database/ai-svc.md, ai-svc-erd.puml, ai-svc-schema.md | docs/design/class/package-structure.md §5 | docs/design/class/ai-svc.puml, ai-svc-summary.md | docs/design/sequence/inner/ai-svc-*.puml |
| 공통 | — | docs/design/database/cache-db-design.md | docs/design/class/package-structure.md §1-2 | docs/design/class/common.puml | docs/design/sequence/outer/*.puml |

### 행위 계약 테스트 파일 경로 (Phase 4 작성)

| 서비스 | 단위 테스트 | 통합 테스트 | 계약 테스트 |
|--------|-----------|-----------|----------|
| enroll-svc | `enroll-svc/src/test/java/.../domain/` | `enroll-svc/src/test/java/.../controller/` | `enroll-svc/src/test/contract/` (Prism) |
| edumng-svc | `edumng-svc/src/test/java/.../service/` | `edumng-svc/src/test/java/.../controller/` | `edumng-svc/src/test/contract/` (Prism) |
| ai-svc | `ai-svc/tests/unit/` | `ai-svc/tests/integration/` | `ai-svc/tests/contract/` |
| frontend | `frontend/__tests__/` (Jest) | `frontend/e2e/` (Playwright) | Prism Mock 경유 |

## 9. 테스트 시나리오 (유저스토리 기반)

### Must Have 유저스토리 커버리지 (★ 표시 + P1 핵심)

| TC-ID | 유저스토리 | 시나리오 | 검증 포인트 | 관련 시퀀스 |
|-------|-----------|---------|-----------|-----------|
| TC-01 | UFR-ONB-010~090 강사 온보딩 | 회원가입 → 계좌 등록 → Zoom OAuth → Discord 봇 → 알림 인증 → 약관 사전 등록 → 프로필 다중 등록 → Early Bird 기준 등록 | 각 단계 자격증명 Secrets Manager 저장, 약관 변경 이력, 프로필 최소 1건 필수 | 강사온보딩-강좌등록.puml |
| TC-02 | UFR-CRS-010·020 강좌 1-step 통합 등록 | 기본정보 + 회차일정 + 커리큘럼 엑셀 + 강사 프로필 선택 + 약관 자동첨부 + 7종 자동점검 → AI 소개페이지 3안 비동기 생성 | 구독 한도 사전 검증, 엑셀 파싱 결과 미리보기, AI 폴백(템플릿), CoursePublished 이벤트 | 강사온보딩-강좌등록.puml, ai-svc-content.puml |
| TC-03 | UFR-ENR-010·020 수강신청 + 대기열 | 신청 폼 3단계 진행 → 좌석 5분 점유 락 → 6종 분리 동의 → 만 13세 검증 → 정원 초과 시 대기열 자동 승급 | Redis 락 TTL, EnrollmentSubmitted 이벤트, 대기열 승급 시 신규 알림 | 수강신청-입금확정.puml |
| TC-04 | UFR-ENR-030a~d 거래내역 매칭 | 거래내역 Gateway 웹훅 수신 → Inbox 멱등성 → 서명검증 → 2축 매칭(금액·이름) → 동명이인 충돌 큐 표시 | provider_transaction_id 유니크, 서명 실패 시 401, 매칭 카드 30초 내 노출 | 수강신청-입금확정.puml |
| TC-05 | UFR-ENR-040·050·060 1클릭 입금 확정 ★ | 강사 Swipe-to-Confirm → 입금 확정 → 즉시 안내 → 증빙 발행 큐 enqueue | PaymentConfirmed 이벤트, 알림 발송, 증빙 4종(현금영수증·세금계산서 등) 발행 | 수강신청-입금확정.puml |
| TC-06 | UFR-ENR-070 환불·청약철회 Saga | 환불 요청 → 정원 복원 보상 → Zoom 권한 회수 → Discord 권한 회수 → 알림 발송 | Saga 단계별 idempotency key, 실패 시 DLQ 격리, 수기 처리 가이드 노출 | 환불청약철회-Saga.puml |
| TC-07 | UFR-ENR-080 수강생 마스터 CRM | 수강생 목록 통합 검색(이름·이메일·연락처) → 상태 5종 필터 → 강좌·기수 필터 → 수강생 상세에서 누적 이력 확인 | 검색 P95 200ms, 출결 셀 시각화, 환불 이력 표시 | enroll-svc-student.puml |
| TC-08 | UFR-LIV-010·020·030 Zoom 라이브·출결 | 강좌 회차 생성 시 Zoom 미팅 자동 발급 → D-1 리마인더 예약 → 라이브 종료 후 Zoom 웹훅으로 출결 자동 수집 | Zoom OAuth 토큰 갱신, 웹훅 서명검증, AttendanceCalculated 이벤트 | 라이브출결-수료증.puml |
| TC-09 | UFR-LIV-050·060·080 수료 산정·수료증 | 수료 산정 → 경계값 강사 재량 카드 → PDF 수료증 일괄 발급(50명 5분) → Discord 권한 자동 부여(만 13세 검증) | SQS 큐 depth 기반 KEDA 스케일, PDF 면책 문구, 디스코드 재시도 DLQ | 라이브출결-수료증.puml |
| TC-10 | UFR-COC-010·020·030 콕핏 1뷰 ★ | 홈 진입 → 운영 지표 4종 fan-out 집계 → SSE 카드 단위 실시간 갱신 | P95 1.5초, P99 3초, 부분 타임아웃 800ms, stale cache 폴백, Bulkhead 격리 | 강사콕핏1뷰.puml |
| TC-11 | UFR-COC-040 운영 사고 카운터·종료 리포트 ★ | DLQ 적재·Saga 실패 카운터 누적 → 강좌 종료 시 리포트 자동 생성 | CloudWatch Alarm 연동, 사고 뱃지 표시 | 강사콕핏1뷰.puml |
| TC-12 | UFR-SUB-010·020·030 구독·추천·인센티브 | 트라이얼 활성화 → 플랜 선택·결제 → 정기 갱신·그레이스 7일 → 추천 코드 보상 | 한도 검증, 그레이스 자동 차단, 추천 보상 정합성 | 구독결제-플랜한도.puml |
| TC-13 | UFR-AI-080 커리큘럼 엑셀 파싱 | 강좌 개설 시 엑셀 업로드 → ai-svc 규칙 기반 파싱 → 실패 시 LLM 보조 → 그래도 실패 시 NEEDS_MANUAL_INPUT 폴백 | KTDS 표준 컬럼 인식, 폴백 동작, P95 2초 | ai-svc-curriculum.puml |
| TC-14 | UFR-AI-010 입금 매칭 근거 (AI) | 입금 매칭 카드 노출 시 ai-svc 호출 → 500ms 초과 시 룰 폴백 → 1줄 근거 표시 | Circuit Breaker 동작, 폴백 즉시 반환, AIUsageRecorded 이벤트 | ai-svc-match.puml |
| TC-15 | UFR-AI-050·060·070 AI 모델·버전·한도 ★ | 프롬프트 회귀 게이트 통과 → 사용량 카운터 누적 → 90% 도달 시 경고 → 한도 초과 시 차단 | WRONG 비율 5% 초과 시 직전 stable 자동 고정, Rate Limit 동작 | ai-svc-usage.puml |
| TC-16 | UFR-NTF-010~040 알림 발송 | 발송 요청 API → 상태머신(REQUESTED→SENT→DELIVERED→FAILED) → 외부 어댑터(Email/SMS/알림톡) | 알림 발신자 인증 사전 검증, 재시도 DLQ, 발송 이력 누적 | edumng-svc-notification.puml |
| TC-17 | UFR-SAG-020·030 Saga 모니터링 | Saga 진행 상태 추적 → 실패 단계 식별 → 보상 재시도 → 관리자 수기 처리 진입 | 단계별 멱등성 키, DLQ 가시화, 수기 처리 UI | edumng-svc-saga.puml |
| TC-18 (Phase 2) | 콕핏 Materialized View 적용 | 신청·입금·출결·수료 이벤트 발생 → Outbox relay → cockpit_summary_mv 갱신 → 조회 시 사전 집계 반환 | MV 갱신 지연 60초 이내, 조회 P95 200ms | 콕핏 시퀀스 + Outbox |
| TC-19 (Phase 2) | CQRS Read Model 일관성 | 쓰기 도메인 변경 → 이벤트 발행 → Read DAO 갱신 → 조회 응답에 반영 | 최종 일관성 SLA, 쓰기 트랜잭션 부담 없음 | enroll-svc·edumng-svc Outbox |
| TC-20 (Phase 2) | Bulkhead 외부 API 격리 | Zoom API 장애 시뮬레이션 → external-zoom 풀만 saturated → 콕핏·신청 흐름 정상 동작 확인 | 풀 격리, Circuit Breaker 동작, 핵심 거래 흐름 영향 없음 | Resilience4j 메트릭 |

## 10. 환경 구성 정보

### 10-1. 공통 모듈 구성

패키지 루트: `com.unicorn.edumng.common`

| 컴포넌트 | 클래스명 | 설명 |
|----------|---------|------|
| 공통 응답 DTO | ApiResponse | success/failure 팩토리, correlationId 포함 |
| 페이지 응답 DTO | PageResponse | 페이지네이션 공통 래퍼 |
| 에러 응답 DTO | ErrorResponse | 에러 코드·메시지·correlationId |
| 이벤트 봉투 DTO | EventEnvelope | eventId, eventType, tenantId, correlationId, occurredAt, payload |
| 도메인 인터페이스 | Identifiable, Auditable, Versionable | getId/getCreatedAt/getVersion 계약 |
| 도메인 이벤트 추상 클래스 | BaseDomainEvent | eventId, aggregateId, occurredAt, correlationId, toEnvelope() |
| JPA 기본 엔티티 | BaseTimeEntity | createdAt, updatedAt, markCreated/markUpdated |
| JPA 버전 엔티티 | BaseVersionEntity | version, increaseVersion |
| 이벤트 발행 인터페이스 | DomainEventPublisher | publish/publishAll |
| 멱등성 검사 | IdempotencyChecker | isProcessed/markProcessed |
| Outbox 메시지 | OutboxMessage | outboxId, eventType, payloadJson, status, retryCount |
| Inbox 메시지 | InboxMessage | inboxId, source, idempotencyKey, payloadJson, processed |
| 캐시 관리 | CacheManager, CacheKeyBuilder | get/put/evict, cockpit/ai/subscription 키 빌더 |
| 에러 코드 | ErrorCode | VALIDATION_ERROR, NOT_FOUND, CONFLICT, UNAUTHORIZED, EXTERNAL_TIMEOUT, RATE_LIMITED |
| 비즈니스/인프라 예외 | BusinessException, InfraException | errorCode, detail |
| 사용자 주체 | UserPrincipal | userId, tenantId, roles, hasRole |
| 추적 ID 홀더 | CorrelationIdHolder | ThreadLocal get/set/clear |

### 10-2. 백킹서비스 요구사항 (상세)

| 백킹서비스 | 필요 여부 | 판단 근거 | 설정 정보 |
|-----------|----------|----------|---------|
| PostgreSQL | O | 서비스별 스키마 소유, 서비스 간 FK 금지, 트랜잭션 보장. enroll-svc(enrollment, payment_match, transaction_inbox, refund, student_profile, outbox), edumng-svc(instructor, course, live_meeting, attendance_record, completion_result, subscription, notification_request, saga_instance, cockpit_summary_mv), ai-svc(prompt_template, ai_inference_result, inference_feedback, ai_usage_record) | ver 15+, 포트 5432, Multi-AZ |
| Redis | O | 콕핏 캐시(30~60초 TTL), 매칭 큐(10초), 멱등성 키(24h), Saga 상태(300초), 세션. DB 0~4 논리 분리 | ver 7.x, 포트 6379, ElastiCache Multi-AZ |
| MSK | O | Transactional Outbox 기반 발행, 토픽별 `.dlq`, 지수백오프 재시도. EnrollmentSubmitted/PaymentConfirmed/CoursePublished/RefundRequested 등 | MSK Serverless, 9092 내부, Avro/JSON Schema BACKWARD |
| SQS | O | PDF 수료증 발급 50명 5분, Queue-Based Load Leveling | SQS + DLQ 쌍, KEDA depth 기반 |
| Prism Mock | O | ai-svc 미구현 구간 + FE 백엔드 미구현 구간 계약 기반 목 서버 | ai-svc-api.yaml 마운트, 포트 4010 |

### 10-3. 보안 구성

| 항목 | 설정 | 근거 |
|------|------|------|
| 인증 방식 | JWT (Bearer Token), 내부 통신 service-jwt | API Gateway에서 JWT 검증·correlation_id 주입 |
| 인증 전처리 위치 | API Gateway | JWT 검증, Rate Limiting, correlation_id 주입 |
| Security 클래스 | SecurityConfig, JwtTokenProvider (enroll-svc/infra/config/jwt/, edumng-svc/config/jwt/, ai-svc/middlewares/) | package-structure.md |
| 보호 대상 API | `/api/v1/**` 전체. 공개 소개·신청 엔드포인트는 별도 정책 | logical-architecture.md §7 tenant_id 기반 접근 |
| PII 처리 | 계좌·연락처·OAuth 토큰 암호화, 이메일 해시 인덱스, AI 입력 PII 마스킹 | HighLevel §11.3 |
| 웹훅 보안 | 거래내역 Gateway·Zoom 웹훅 서명검증 + provider_transaction_id 멱등성 | 수강신청·라이브출결 시퀀스 |
| 테넌트 격리 | 모든 쿼리에 instructor_id(tenant_id) 조건 필수 | logical-architecture.md §7 |
| 감사 로그 | PII 조회 주체·시간·목적·필드 단위 기록 | HighLevel §11.1 |
| 시크릿 관리 | AWS Secrets Manager + KMS CMK, IRSA 기반 접근 | HighLevel §11.3 |

### 10-4. AI 서비스 구조

| 항목 | 값 | 근거 |
|------|------|------|
| 주요 클래스 (Router) | MatchInferenceRouter, CoursePageRouter, CurriculumParserRouter, InferenceFeedbackRouter, AiUsageRouter | ai-svc.puml |
| 주요 클래스 (Service) | MatchInferenceService, CoursePageService, CurriculumParserService, FeedbackService, UsageService | ai-svc.puml |
| 주요 클래스 (Prompt) | PromptBuilder(abstract), MatchReasonPromptBuilder, CoursePagePromptBuilder | ai-svc.puml |
| 주요 클래스 (Parser) | ResponseParser(interface), MatchReasonParser, CoursePageParser, CurriculumExcelParser | ai-svc.puml |
| 주요 클래스 (Client) | LLMClient, ProviderRegistry, LLMProvider(interface), EventPublisher | ai-svc.puml |
| 주요 클래스 (Repository) | PromptRepository, FeedbackRepository, UsageRepository | ai-svc.puml |
| 주요 클래스 (Cache·Resilience) | CacheManager, UsageLimiter, CircuitBreaker | ai-svc.puml |
| 의존성 방향 | Router → Service → (PromptBuilder, LLMClient, ResponseParser, CacheManager, UsageLimiter, Repository) → 외부 LLM·DB·Redis | 클래스 설계서 |
| 아키텍처 패턴 | FastAPI Router-Service (Python) | HighLevel §6.2 |
| LLM 제공자 | Amazon Bedrock (Nova Micro/Lite/Pro 기본, Claude Sonnet 폴백) | ai-service-design.md §2 |
| 호출 API | Bedrock Converse API 우선 | ai-service-design.md §2.4 |
| 인증 | EKS IRSA + service-jwt(내부) | ai-service-design.md §2.4 |
| 데이터 소유 | PostgreSQL `ai_svc` 스키마 4개 테이블 + Redis DB 3 | database/ai-svc.md |
| 이벤트 발행 | `AIUsageRecorded`, `CourseCopyGenerated` (MSK Serverless) | 시퀀스 inner |
| 포트 | 8000 (FastAPI) | ai-svc-api.yaml servers |
| 폴백 전략 | 룰(입금 근거), 템플릿(소개), 수기(커리큘럼), 캐시(공통) | API yaml AiFallbackResponse |

### 10-5. 기술스택 정보 (통합)

| 영역 | 항목 | 값 | 근거 |
|------|------|------|------|
| **백엔드** | 언어 | Java 25 LTS | HighLevel §6.1 |
| 백엔드 | 프레임워크 | Spring Boot 4.0.x | HighLevel §6.1 |
| 백엔드 | 빌드 도구 | Gradle (멀티모듈) | ADR-002/003 |
| 백엔드 | API 명세 | OpenAPI 3.0.3 | HighLevel §6.1 |
| 백엔드 | ORM | Spring Data JPA (Hibernate) | DB별 DataSource 분리 |
| 백엔드 | 캐시 클라이언트 | Spring Data Redis (Lettuce) | ElastiCache Redis 7.x |
| 백엔드 | MQ 클라이언트 | Spring Kafka | MSK Serverless, Outbox relay |
| 백엔드 | Resilience | Resilience4j (Bulkhead, CircuitBreaker, Retry, RateLimiter) | ADR-010 |
| 백엔드 | 패키지 루트 | com.unicorn.edumng | package-structure.md |
| 백엔드 | enroll-svc 패턴 | Clean Architecture | ADR-002 |
| 백엔드 | edumng-svc 패턴 | Layered Architecture | ADR-003 |
| **프론트엔드** | 언어 | TypeScript 6.0.x | HighLevel §6.1 |
| 프론트엔드 | 프레임워크 | Next.js 16.2.x | HighLevel §6.1, SSR/CSR 혼합 |
| 프론트엔드 | UI 라이브러리 | React 19.2.x | HighLevel §6.1 |
| 프론트엔드 | 배포 방식 | CloudFront + S3 또는 Next.js 컨테이너 | HighLevel §7.3 |
| 프론트엔드 | CDN | Amazon CloudFront | HighLevel §7.2 |
| 프론트엔드 | 브랜드 컬러 | Teal #0E9F8E, Red #DC2626 | uiux.md §5.1 |
| 프론트엔드 | 반응형 기준 | Mobile First (375px → 태블릿 → 데스크톱) | uiux.md §1.5 |
| 프론트엔드 | 접근성 기준 | WCAG 2.1 AA | uiux.md §6 |
| 프론트엔드 | 실시간 통신 | SSE (Server-Sent Events) | HighLevel §5.3 |
| 프론트엔드 | 데이터 페치·캐시 | SWR 또는 React Query (stale-while-revalidate) | Phase 2 콕핏 응답성 |
| **AI** | 언어 | Python 3.14.x | HighLevel §6.1 |
| AI | 프레임워크 | FastAPI 0.136.x | HighLevel §6.1 |
| AI | 데이터 검증 | Pydantic 2.13.x | HighLevel §6.1 |
| AI | LLM Provider | Amazon Bedrock Runtime | ai-service-design.md §2.4 |
| AI | 기본 모델(입금 근거) | Amazon Nova Micro/Lite | ai-service-design.md §2.1 |
| AI | 기본 모델(소개페이지) | Amazon Nova Pro | ai-service-design.md §2.1 |
| AI | 품질 폴백 모델 | Anthropic Claude Sonnet on Bedrock | ai-service-design.md §2.1 |
| AI | 호출 API | Bedrock Converse API | ai-service-design.md §2.4 |
| AI | 인증 | EKS IRSA + service-jwt | ai-service-design.md §2.4 |
| AI | 시크릿 | AWS Secrets Manager | HighLevel §7.1 |
| AI | 설정 저장 | AWS SSM Parameter Store | ai-service-design.md §2.4 |
| AI | 패키지 루트 | `ai_svc` | HighLevel §6.2 |
| **인프라** | DB | Amazon RDS/Aurora PostgreSQL 15 Multi-AZ | HighLevel §7.2 |
| 인프라 | Cache | Amazon ElastiCache for Redis 7.x Multi-AZ | HighLevel §8.2 |
| 인프라 | MQ | Amazon MSK Serverless | HighLevel §8.2 |
| 인프라 | Work Queue | Amazon SQS + DLQ | HighLevel §8.2 |
| 인프라 | Object Storage | Amazon S3 (KMS 암호화) | HighLevel §8.2 |
| 인프라 | 컨테이너 | Amazon EKS (Fargate 또는 Managed Node) | HighLevel §7.3 |
| 인프라 | API Gateway | Amazon API Gateway + ALB Ingress | HighLevel §8.1 |
| 인프라 | CDN | Amazon CloudFront + WAF | HighLevel §7.2 |
| 인프라 | DNS | Amazon Route 53 | HighLevel §7.2 |
| 인프라 | 관측성 | OpenTelemetry + AWS X-Ray + CloudWatch + Prometheus + Grafana | HighLevel §8.3 |
| 인프라 | CI | GitHub Actions | HighLevel §10.1 |
| 인프라 | CD | Argo CD (GitOps) | HighLevel §10.1 |
| 인프라 | 이미지 | Amazon ECR | HighLevel §10.1 |
| **Phase 2** | Materialized View | PostgreSQL native MV + Read Model 테이블 혼합 | ADR-009 |
| Phase 2 | CQRS | 조회 전용 DAO 분리, Outbox 이벤트 기반 갱신 | ADR-007/008 |
| Phase 2 | Bulkhead | Resilience4j ThreadPoolBulkhead (cockpit-fanout, external-zoom, external-discord, external-ai-svc, external-bank 풀 분리) | ADR-010 |

### 10-6. 환경 변수 명세

| 환경 변수명 | 용도 | 관련 서비스 | 비고 |
|------------|------|-----------|------|
| **DB (공통)** | | | |
| DB_HOST | PostgreSQL 호스트 | 전체 | .env / Secrets Manager |
| DB_PORT | PostgreSQL 포트 (5432) | 전체 | .env |
| DB_USER | PostgreSQL 사용자 (서비스별 분리) | 전체 | Secrets Manager |
| DB_PASSWORD | PostgreSQL 비밀번호 | 전체 | Secrets Manager |
| DB_NAME | DB 이름 | 전체 | .env |
| DB_SCHEMA_ENROLL | enroll-svc 스키마 | enroll-svc | enroll_svc |
| DB_SCHEMA_EDUMNG | edumng-svc 스키마 | edumng-svc | edumng_svc |
| DB_SCHEMA_AI | ai-svc 스키마 | ai-svc | ai_svc |
| **Redis (공통)** | | | |
| REDIS_HOST | ElastiCache 호스트 | 전체 | .env / Secrets Manager |
| REDIS_PORT | Redis 포트 (6379) | 전체 | .env |
| REDIS_PASSWORD | Redis 비밀번호 (선택) | 전체 | Secrets Manager |
| REDIS_DB_COMMON | 공통 캐시 (DB 0) | 전체 | 0 |
| REDIS_DB_ENROLL | enroll-svc 캐시 (DB 1) | enroll-svc | 1 |
| REDIS_DB_EDUMNG | edumng-svc 캐시 (DB 2) | edumng-svc | 2 |
| REDIS_DB_AI | ai-svc 캐시 (DB 3) | ai-svc | 3 |
| REDIS_DB_EVENT | 이벤트 공통 (DB 4) | 전체 | 4 |
| **MSK / Kafka** | | | |
| MSK_BOOTSTRAP_SERVERS | MSK 브로커 주소 | 전체 | .env / Secrets Manager |
| MSK_SCHEMA_REGISTRY_URL | Glue Schema Registry | 전체 | .env |
| MSK_TOPIC_PREFIX | 토픽 prefix (`edumng.`) | 전체 | .env |
| **JWT / 보안** | | | |
| JWT_SECRET | 외부 JWT 서명 키 | enroll-svc, edumng-svc | Secrets Manager |
| JWT_EXPIRY | JWT 만료 시간 (초) | enroll-svc, edumng-svc | 3600 |
| SERVICE_JWT_PUBLIC_KEY | 내부 service-jwt 검증 공개키 | ai-svc | Secrets Manager |
| SERVICE_JWT_PRIVATE_KEY | 내부 service-jwt 발급 개인키 | enroll-svc, edumng-svc | Secrets Manager |
| **AWS** | | | |
| AWS_REGION | AWS 리전 | 전체 | ap-northeast-2 |
| AWS_S3_BUCKET_CERTIFICATE | 수료증 PDF 버킷 | edumng-svc | .env |
| AWS_SQS_PDF_QUEUE_URL | PDF 발급 큐 URL | edumng-svc | .env |
| AWS_SQS_PDF_DLQ_URL | PDF DLQ URL | edumng-svc | .env |
| **AI 서비스 (LLM/Bedrock)** | | | |
| LLM_PROVIDER | LLM 제공자 (`bedrock`) | ai-svc | 로컬 시 mock |
| LLM_PRIMARY_MODEL_MATCH | 입금 근거 모델 ID alias | ai-svc | SSM Parameter Store |
| LLM_PRIMARY_MODEL_COURSE_PAGE | 소개페이지 모델 ID alias | ai-svc | SSM Parameter Store |
| LLM_FALLBACK_MODEL | 폴백 모델 ID (Claude Sonnet) | ai-svc | SSM Parameter Store |
| BEDROCK_INFERENCE_PROFILE | cross-region inference profile | ai-svc | 선택 |
| SSM_PROMPT_PARAM_PREFIX | 프롬프트 파라미터 prefix | ai-svc | `/edumng/ai-svc/prompts/` |
| **AI 서비스 (Resilience)** | | | |
| CIRCUIT_BREAKER_FAILURE_RATE | Circuit Breaker 실패율 (%) | ai-svc | 50 |
| CIRCUIT_BREAKER_SLIDING_WINDOW | Sliding window 크기 | ai-svc | 20 |
| AI_RATE_LIMIT_MATCH_PER_MIN | 분당 매칭 요청 한도 | ai-svc | 30 |
| AI_RATE_LIMIT_COURSE_PAGE_PER_MIN | 분당 소개페이지 한도 | ai-svc | 5 |
| AI_RATE_LIMIT_CURRICULUM_PER_MIN | 분당 커리큘럼 한도 | ai-svc | 10 |
| AI_MONTHLY_BUDGET_KRW | 강사 월 예산 한도 (KRW) | ai-svc | 90% 경고 |
| **외부 API (edumng-svc)** | | | |
| ZOOM_CLIENT_ID | Zoom OAuth Client ID | edumng-svc | Secrets Manager |
| ZOOM_CLIENT_SECRET | Zoom OAuth Client Secret | edumng-svc | Secrets Manager |
| ZOOM_WEBHOOK_SECRET | Zoom 웹훅 서명검증 | edumng-svc | Secrets Manager |
| DISCORD_BOT_TOKEN | Discord 봇 토큰 | edumng-svc | Secrets Manager |
| DISCORD_GUILD_ID | Discord 서버 ID | edumng-svc | Secrets Manager |
| NOTIFICATION_EMAIL_API_KEY | 이메일 발송 API 키 | edumng-svc | Secrets Manager |
| NOTIFICATION_SMS_API_KEY | SMS 발송 API 키 | edumng-svc | Secrets Manager |
| NOTIFICATION_KAKAO_API_KEY | 알림톡 API 키 | edumng-svc | Secrets Manager |
| **외부 API (enroll-svc)** | | | |
| BANK_GATEWAY_WEBHOOK_SECRET | 거래내역 Gateway 서명검증 | enroll-svc | Secrets Manager |
| PG_API_KEY | PG API 키 (구독 결제) | enroll-svc | Secrets Manager |
| **관측성** | | | |
| OTEL_EXPORTER_OTLP_ENDPOINT | OpenTelemetry 엔드포인트 | 전체 | X-Ray collector |
| OTEL_SERVICE_NAME | 서비스 이름 | 전체 | enroll-svc / edumng-svc / ai-svc |
| LOG_LEVEL | 로그 레벨 | 전체 | INFO (운영) / DEBUG (로컬) |
| **프론트엔드** | | | |
| NEXT_PUBLIC_API_BASE_URL | API Gateway URL | frontend | .env.local |
| NEXT_PUBLIC_SSE_URL | SSE 엔드포인트 | frontend | .env.local |
| NEXT_PUBLIC_PRISM_MOCK_URL | Prism Mock URL (개발) | frontend | http://localhost:4010 |

## 문서 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|------|------|--------|-----------|
| v1.0 | 2026-05-20 | 아키 | Phase 4/Step 1 종합 개발 계획서 최초 작성 (백엔드·프론트엔드·AI 통합) |
