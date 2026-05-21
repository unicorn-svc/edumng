# 논리 아키텍처 설계서

## 1. 개요

### 1.1 설계 원칙

- MVP 서비스 수는 `enroll-svc`, `edumng-svc`, `ai-svc` 3개로 제한함
- 강사의 핵심 가치인 입금 매칭, 자동 흐름, 콕핏 1뷰를 우선 보호함
- 동기 호출은 즉시 응답이 필요한 조회·판단 경로로 제한함
- 장시간 작업과 외부 API 호출은 이벤트와 큐로 분리함
- 서비스 간 데이터베이스 직접 조회와 조인은 금지함
- AI 결과는 핵심 거래 흐름의 필수 의존성이 아니라 보강 정보로 취급함

### 1.2 핵심 컴포넌트 정의

| 컴포넌트 | 책임 |
|----------|------|
| Web/Mobile Frontend | 강사 콕핏, 강좌 관리, 신청 화면, 수강생 진행 화면 제공 |
| API Gateway | 인증, 라우팅, 요청 제한, 공통 로깅의 단일 진입점 |
| enroll-svc | 신청, 대기열, 입금 매칭, 확정, 환불, 증빙, CRM 책임 |
| edumng-svc | 온보딩, 강좌, 라이브, 출결, 수료, 알림, 콕핏, Saga 책임 |
| ai-svc | 입금 근거, 소개페이지, 엑셀 파싱, AI 피드백·버전 관리 책임 |
| Event Backbone | 도메인 이벤트 발행·구독, DLQ, 이벤트 추적 책임 |
| Redis Cache | 콕핏 요약, 매칭 큐, AI 응답, 코드성 설정 캐시 책임 |
| Configuration Store | 시크릿, OAuth 토큰, 프롬프트, 채널 설정 보관 책임 |
| External Adapters | Zoom, 디스코드, 거래내역, 알림 채널의 의미 차이 흡수 |

### 1.3 논리 경계

| 경계 | 소유 서비스 | 주요 데이터 |
|------|-------------|-------------|
| 모집·입금 | enroll-svc | 신청, 대기열, 거래내역, 매칭 후보, 환불, 증빙 |
| 교육 운영 | edumng-svc | 강사, 강좌, 회차, 출결, 수료, 알림, Saga |
| AI 추론 | ai-svc | 추론 요청, 프롬프트 버전, 모델 버전, 피드백, 사용량 |
| 이벤트 | Event Backbone | 이벤트, DLQ, 스키마, 상관관계 식별자 |

## 2. 서비스 아키텍처

### 2.1 서비스별 책임

#### enroll-svc

- 수강신청 접수, 좌석 점유 락, 대기열 자동 승급 처리
- 거래내역 수신, 서명검증, Inbox 적재, 멱등성 검사 처리
- 2축 매칭 룰, 동명이인 충돌 큐, 1클릭 입금 확정 처리
- 입금 접수 즉시 안내 요청, 증빙 발행 큐, 환불 요청 처리
- 수강생 마스터, 세그먼트, 재구매 추적 데이터 소유
- 주요 이벤트: `EnrollmentSubmitted`, `PaymentMatched`, `PaymentConfirmed`, `RefundRequested`

#### edumng-svc

- 강사 온보딩, 자격증명 연결, 약관·강사 프로필 사전 등록 처리
- 강좌 통합 등록, 회차 일정, 수료 기준, 공개 소개페이지 상태 관리
- Zoom 미팅·초대, D-1 리마인더, 출결 웹훅, 수료 산정 처리
- PDF 수료증 발급 요청, 디스코드 권한 부여·회수 처리
- 다채널 알림 요청, 상태머신, 야간 차단, DLQ, 도달률 모니터링 처리
- 콕핏 BFF Aggregator, SSE 갱신, 운영 사고 뱃지, 종료 리포트 처리
- 환불·확정·수료 후속 Saga 상태머신과 보상 트랜잭션 처리
- 주요 이벤트: `CoursePublished`, `ZoomInviteIssued`, `AttendanceCalculated`,  
  `CompletionConfirmed`, `NotificationFailed`, `SagaFailed`

#### ai-svc

- 입금자 매칭 근거 생성과 비동기 LLM enrichment 처리
- 강좌 일정, 커리큘럼, 강사 프로필 기반 소개페이지 초안 3안 생성
- 커리큘럼 엑셀 파싱과 구조화 JSON 변환 처리
- AI 추론 피드백, 프롬프트 버전, 모델 버전, 회귀 게이트 관리
- AI 사용량·비용 한도 확인과 Rate Limiting 처리
- Phase 1.5 후보로 STT 요약, 후기 분류, SNS 카피 추출 보존
- 주요 이벤트: `AICardEnriched`, `CourseCopyGenerated`, `AIUsageRecorded`

### 2.2 서비스 간 통신 전략

| 통신 | 방향 | 목적 | 방식 |
|------|------|------|------|
| REST | Frontend → API Gateway → 서비스 | 화면 조회·명령 실행 | 동기 |
| REST | edumng-svc.cockpit → enroll-svc | 콕핏 신청·입금 요약 집계 | 동기, 캐시 폴백 |
| REST | enroll-svc → ai-svc | 입금 매칭 근거 요청 | 동기 500ms 제한 |
| REST | edumng-svc.course → ai-svc | 소개페이지 초안 요청 | 동기 또는 비동기 |
| Event | enroll-svc → Event Backbone | 신청·입금·환불 이벤트 발행 | 비동기 |
| Event | edumng-svc → Event Backbone | 초대·출결·수료·알림·Saga 이벤트 발행 | 비동기 |
| Event | ai-svc → Event Backbone | AI 보강 결과와 사용량 이벤트 발행 | 비동기 |
| Queue | Event Backbone → Worker | PDF, 알림, AI enrichment 처리 | 비동기 |

### 2.3 이벤트 표준

| 항목 | 표준 |
|------|------|
| 발행 보장 | Transactional Outbox 사용 |
| 중복 방지 | `event_id`, 업무별 멱등성 키, Inbox 사용 |
| 추적 | `correlation_id`, `tenant_id`, `occurred_at` 필수 포함 |
| 스키마 | JSON Schema 또는 Avro, BACKWARD 호환 정책 |
| DLQ | 토픽별 `.dlq` 보관, 강사 콕핏 운영 사고와 연결 |
| 재시도 | 1분, 5분, 30분, 2시간, 24시간 지수백오프 |

### 2.4 외부 시스템 경계

| 외부 시스템 | 소유 서비스 | 경계 전략 |
|-------------|-------------|-----------|
| 거래내역 Gateway | enroll-svc | Anti-Corruption Layer, 서명검증, Inbox |
| Zoom | edumng-svc | OAuth 토큰 격리, 웹훅 서명검증, 재시도 |
| 디스코드 | edumng-svc | 역할 부여 멱등성, 실패 시 수기 가이드 |
| 이메일·SMS·알림톡 | edumng-svc | 채널 어댑터, 야간 차단, 동의 필터 |
| LLM/STT API | ai-svc | Circuit Breaker, Rate Limiting, 캐시·룰 폴백 |

## 3. AI 서비스 아키텍처

### 3.1 AI 서비스 책임

`ai-svc`는 제품 핵심 가치인 입금 매칭 근거와 강좌 등록 시간 단축에 직접 기여함.  
Java 서비스와 다른 Python/FastAPI 생태계, 외부 LLM 지연, 비용 한도 관리를 분리함.  
이 때문에 `ai-svc`를 독립 서비스로 둠.

### 3.2 AI 핵심 기능

| 기능 | 우선순위 | 관련 유저스토리 | 호출 서비스 |
|------|:-------:|----------------|-------------|
| 입금 매칭 근거 생성 | P1 | UFR-AI-010 | enroll-svc |
| 소개페이지 초안 생성 | P1 | UFR-CRS-020 | edumng-svc |
| 커리큘럼 엑셀 파싱 | P1 | UFR-AI-080 | edumng-svc |
| AI 피드백·버전 관리 | P1 | UFR-AI-040, UFR-AI-050 | enroll-svc, edumng-svc |
| AI 장애 대응·큐잉 | P1 | UFR-AI-060 | 공통 |
| AI 사용량·비용 한도 | P1 | UFR-AI-070 | edumng-svc |
| STT 요약·후기 분류 | P2 | UFR-AI-020, UFR-AI-030 | edumng-svc, enroll-svc |

### 3.3 AI 기술 요소

| 요소 | 논리 선택 |
|------|-----------|
| LLM API | 외부 LLM Provider 추상화, 상세 모델은 AI 서비스 설계에서 확정 |
| AI Framework | LangChain 기반 체인과 직접 구현 유틸 혼합 가능 |
| RAG | MVP에서는 필수 아님, Phase 1.5 디스코드 어시스턴트에서 재검토 |
| Function Calling | 엑셀 파싱·템플릿 조립 등 내부 도구 호출에 제한적으로 검토 |
| MCP | MVP 범위 제외, 외부 도구 표준화가 필요해질 때 재검토 |
| Cache | AI 응답, 프롬프트 템플릿, 임베딩 결과 캐시 |

### 3.4 AI 통신 방식

- 입금 매칭 근거는 `enroll-svc → ai-svc` 동기 호출 500ms 제한 적용
- 500ms 초과 또는 장애 시 `enroll-svc`의 룰 기반 근거를 즉시 표시함
- LLM 근거는 `AICardEnriched` 이벤트로 비동기 발행하고 콕핏 SSE로 갱신함
- 소개페이지 초안은 강좌 등록 직후 큐잉하고 생성 완료 이벤트로 상태를 갱신함
- AI 사용량은 `AIUsageRecorded` 이벤트와 Redis 카운터로 한도 판단에 사용함

### 3.5 AI API 경계

| 엔드포인트 | 목적 | 호출자 |
|------------|------|--------|
| `POST /infer/match` | 입금 매칭 근거 생성 | enroll-svc |
| `POST /content/course-pages` | 소개페이지 초안 생성 | edumng-svc.course |
| `POST /parse/curriculum` | 커리큘럼 엑셀 구조화 | edumng-svc.course |
| `POST /feedback/inferences` | 추론 피드백 적재 | enroll-svc, edumng-svc |
| `GET /usage/{instructorId}` | 강사별 AI 사용량 조회 | edumng-svc.subscription |

### 3.6 AI 폴백 전략

| 장애 상황 | 폴백 |
|-----------|------|
| LLM 지연 | 룰 기반 근거 즉시 표시, LLM 근거는 나중에 갱신 |
| LLM 장애 | 캐시된 유사 요청 결과 또는 기본 템플릿 사용 |
| 엑셀 파싱 실패 | 수기 입력 폼으로 전환하고 실패 사유 표시 |
| 비용 한도 초과 | AI 생성 비활성화, 기본 템플릿과 업그레이드 CTA 표시 |
| 프롬프트 회귀 실패 | 직전 정상 프롬프트 버전으로 고정 |

## 4. 주요 사용자 플로우

### 4.1 강사 온보딩·강좌 등록

1. 강사가 계정과 자격증명, 약관, 강사 프로필을 `edumng-svc`에 등록함
2. `edumng-svc`가 시크릿과 OAuth 토큰을 Configuration Store에 저장함
3. 강사가 강좌와 회차, 커리큘럼 엑셀을 등록함
4. `edumng-svc.course`가 `ai-svc`에 엑셀 파싱과 소개페이지 초안 생성을 요청함
5. 생성 완료 후 `CoursePublished` 이벤트가 발행되고 공개 URL 상태가 갱신됨

### 4.2 수강 신청·입금 확정

1. 수강생이 공개 소개페이지에서 신청하고 `enroll-svc`가 좌석을 점유함
2. `enroll-svc`가 신청 완료와 입금 안내 이벤트를 발행함
3. 거래내역 Gateway 웹훅이 들어오면 Inbox, 서명검증, 멱등성 검사를 수행함
4. `enroll-svc`가 2축 매칭 후 `ai-svc`에 매칭 근거를 500ms 제한으로 요청함
5. 강사가 1클릭 확정하면 `PaymentConfirmed` 이벤트가 발행됨
6. `edumng-svc`가 확정 후속 Saga로 Zoom 초대, 안내, 증빙 요청을 처리함

### 4.3 라이브 출결·수료

1. `edumng-svc.live`가 Zoom 미팅과 고유 입장 링크를 발급함
2. D-1 리마인더는 `edumng-svc.notification` 모듈이 예약·발송함
3. Zoom 출결 웹훅은 Inbox와 서명검증을 거쳐 회차별 출석으로 집계됨
4. 마지막 회차 종료 후 수료 기준을 계산하고 경계값 카드를 생성함
5. PDF 수료증은 큐로 비동기 발급하고 진행률은 콕핏 SSE로 갱신함
6. 디스코드 권한 부여 실패 시 Saga 보상과 운영 사고 카운터가 함께 갱신됨

### 4.4 강사 콕핏 1뷰

1. Frontend가 `GET /cockpit/summary`를 호출함
2. `edumng-svc.cockpit`이 Redis 캐시를 우선 확인함
3. 필요한 경우 `enroll-svc`와 edumng 내부 모듈에 병렬 fan-out을 수행함
4. 일부 서비스 실패 시 stale 캐시와 마지막 성공 시각을 표시함
5. 이벤트가 들어오면 SSE로 카드 단위 갱신을 수행함

### 4.5 환불·청약철회 Saga

1. 수강생 환불 요청을 `enroll-svc`가 접수하고 환불 조건을 판정함
2. `RefundRequested` 이벤트가 발행되고 `edumng-svc.saga`가 보상 단계를 실행함
3. 신청 취소, 정원 복원, 대기 승급, 증빙 취소, Zoom 회수, 디스코드 회수를 처리함
4. 실패한 단계는 멱등성 키를 유지한 채 재시도하고 DLQ 적재 시 강사에게 알림함

## 5. 데이터 흐름 및 캐싱 전략

### 5.1 데이터 소유권

| 데이터 | 소유 서비스 | 공유 방식 |
|--------|-------------|-----------|
| 신청·입금·환불·증빙 | enroll-svc | 이벤트, REST 요약 API |
| 강사·강좌·회차·출결·수료 | edumng-svc | 이벤트, 내부 모듈 호출 |
| 알림 상태·Saga 상태 | edumng-svc | 이벤트, 콕핏 조회 |
| AI 추론·피드백·사용량 | ai-svc | 이벤트, 내부 API |

### 5.2 캐시 대상

| 대상 | 키 예시 | TTL | 폴백 |
|------|---------|-----|------|
| 신청 요약 | `cockpit:enrollment:{courseId}` | 30초 | stale 5분 |
| 입금 매칭 큐 | `cockpit:payment-match:{courseId}` | 10초 | stale 1분 |
| 확정 카운트 | `cockpit:confirmed:{courseId}` | 30초 | stale 5분 |
| 라이브·출결 요약 | `cockpit:live:{courseId}` | 60초 | stale 10분 |
| 수료 진행률 | `cockpit:completion:{courseId}` | 60초 | stale 10분 |
| 구독 사용량 | `subscription:usage:{instructorId}` | 300초 | stale 1시간 |
| 알림 도달률 | `notification:delivery:{courseId}` | 60초 | stale 10분 |
| AI 응답 | `ai:response:{feature}:{hash}` | 24시간 | 기본 템플릿 |

### 5.3 Redis 논리 영역

| DB | 영역 | 사용 서비스 |
|:--:|------|-------------|
| 0 | 세션, 인증 토큰, 공통 설정 캐시 | API Gateway, 공통 |
| 1 | 신청·입금·매칭 큐 캐시 | enroll-svc |
| 2 | 콕핏, 라이브, 출결, 수료 요약 캐시 | edumng-svc |
| 3 | AI 응답, 프롬프트, 사용량 카운터 캐시 | ai-svc |
| 4 | 이벤트 중복 방지와 Saga 빠른 조회 | edumng-svc, enroll-svc |

### 5.4 이벤트 데이터 흐름

- 각 서비스는 업무 DB 저장과 Outbox 적재를 같은 트랜잭션에서 수행함
- 이벤트 발행기는 Outbox를 읽어 Event Backbone에 발행함
- 소비자는 Inbox와 멱등성 키로 중복 처리를 차단함
- DLQ 이벤트는 콕핏 운영 사고 카운터와 연결함
- 이벤트 페이로드에는 PII 원문을 넣지 않고 식별자와 필요한 최소 필드만 포함함

## 6. 확장성 및 성능 고려사항

| 요구 | 설계 대응 |
|------|-----------|
| API P95 200ms | 서비스별 REST 경계 단순화, DB 인덱스, 캐시 사용 |
| 콕핏 P95 1.5초 | BFF 병렬 fan-out, 800ms 부분 타임아웃, stale 캐시 표시 |
| 입금 카드 P95 30초 | 거래내역 Inbox, 매칭 워커, SSE 카드 갱신 |
| AI 동기 500ms | 룰 즉시 응답, LLM 비동기 enrichment |
| PDF 50명 5분 | Queue-Based Load Leveling과 worker 병렬 처리 |
| 외부 API 장애 | Circuit Breaker, Retry, DLQ, 수기 가이드 |
| 500명 동시 강사 | Stateless 서비스, Redis 캐시, 이벤트 소비자 수평 확장 |

## 7. 보안 고려사항

- API Gateway에서 인증, 권한, Rate Limiting, 요청 추적을 수행함
- 모든 데이터는 `tenant_id`와 `instructor_id` 기준으로 접근 범위를 제한함
- 계좌, 연락처, OAuth 토큰, 디스코드 ID는 암호화 저장함
- 이메일 검색은 해시 인덱스로 처리하고 원문 검색을 피함
- Zoom, 거래내역, 알림 웹훅은 서명검증과 재전송 멱등성 검사를 수행함
- 개인정보 국외이전, 광고성 수신, STT 활용 동의는 분리 저장함
- AI 입력에는 PII 마스킹을 적용하고 추론 로그에는 원문 개인정보를 남기지 않음
- Configuration Store는 서비스별 최소 권한으로 접근함
- access audit는 PII 조회 주체, 시간, 목적, 필드 단위로 남김

## 8. 논리 아키텍처 다이어그램

- 다이어그램 파일: `docs/design/logical-architecture.mmd`
- 관점: 서비스 간 관계, 이벤트 흐름, 캐시와 외부 시스템 경계
- 범위: 물리 배포 구조와 인스턴스 개수는 포함하지 않음
