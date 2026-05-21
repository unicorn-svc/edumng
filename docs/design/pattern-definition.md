# 아키텍처 패턴 정의서

## 1. 요구사항 분석 결과

### 1.1 서비스 경계

| 서비스 | 기술 | 주요 책임 |
|--------|------|-----------|
| enroll-svc | Java/Spring Boot | 수강신청, 입금 매칭, 환불, 증빙, CRM |
| edumng-svc | Java/Spring Boot | 온보딩, 강좌, 라이브, 출결, 수료, 알림, 콕핏, Saga |
| ai-svc | Python/FastAPI | 입금 근거, 소개페이지, 엑셀 파싱, AI 운영 |

- `enroll-svc` 관련 흐름: UF02, UF03, UF09, UF10
- `edumng-svc` 관련 흐름: UF00, UF01, UF04~UF08, UF11
- `ai-svc` 관련 흐름: UF01, UF03, UF05, UF09
- `ai-svc` MVP 필수 범위: 입금 근거, 소개페이지, 커리큘럼 엑셀 파싱, AI 운영
- `ai-svc` Phase 1.5 후보: STT 요약, 후기 분류, SNS 카피 추출

MVP는 3개 서비스로 시작함.  
`enroll-svc`는 매출·입금·환불 책임을 격리함.  
`ai-svc`는 외부 LLM·STT 지연과 비용을 격리함.  
`edumng-svc`는 1인 강사용 MVP 운영 복잡도를 낮추기 위해 보조 도메인을 통합함.  
알림과 Saga는 별도 서비스가 아니라 `edumng-svc` 내부 모듈로 흡수함.

### 1.2 기능 요구사항 요약

| 영역 | 요구사항 | 설계 영향 |
|------|----------|-----------|
| 입금 매칭 | 거래내역 수신, 멱등성, 2축 매칭, LLM 근거 | Inbox, Retry, Circuit Breaker |
| 이벤트 체인 | 신청, 확정, 초대, 출결, 수료, 환불 자동 연결 | Pub/Sub, Saga, DLQ |
| 콕핏 | 1.5초 이내 요약, 부분 실패 캐시, SSE 갱신 | Aggregation, BFF, Cache |
| 외부 연동 | Zoom, 디스코드, 거래내역, 알림 채널 연동 | 어댑터 격리, Circuit Breaker |
| AI 기능 | 동기 500ms 폴백, 비동기 3초 갱신, 사용량 한도 | Rate Limiting, Queue |
| 보안·동의 | 개인정보 암호화, 서명검증, 국외이전 동의 | Gatekeeper, Config Store |

### 1.3 비기능 요구사항 요약

| 항목 | 목표 |
|------|------|
| API 응답 | P95 200ms 이내 |
| 콕핏 1뷰 | P95 1.5초 이내, P99 3초 이내 |
| 입금 카드 노출 | 거래내역 수신 후 P95 30초 이내 |
| AI 동기 추론 | 500ms 이내, 초과 시 룰 기반 근거 반환 |
| AI 비동기 갱신 | P95 3초 이내 SSE 갱신 |
| PDF 50명 일괄 발급 | 5분 이내 |
| 핵심 서비스 가용성 | 월간 99.5% |
| 발송 도달률 | 다채널 폴백 후 99% 이상 |
| 환불 Saga 부분 실패율 | 1% 이하 |

## 2. 기술적 도전과제

| 도전과제 | 설명 |
|----------|------|
| 입금 자동 매칭 신뢰성 | 중복 거래내역, 동명이인, 가족명의, 게이트웨이 재전송 대응 |
| 분산 흐름 일관성 | 확정 후 Zoom 초대, 증빙, 알림, 디스코드 권한 부여 실패 보상 |
| 콕핏 응답 속도 | 여러 도메인 상태를 한 화면에 빠르게 집계하고 부분 실패 허용 |
| AI 비용·지연 격리 | LLM 장애와 비용 폭주가 핵심 신청·입금 흐름을 막지 않도록 설계 |
| 외부 API 장애 격리 | Zoom·디스코드·거래내역·알림 채널 장애 전파 차단 |
| 개인정보·자격증명 보호 | 계좌, 연락처, OAuth 토큰, STT 원본 보호와 접근 감사 |

관련 유저스토리: UFR-ENR-030, UFR-SAG-010, UFR-SAG-020, UFR-COC-010,  
UFR-AI-010, UFR-AI-070, UFR-LIV-010, UFR-LIV-080, NFR-SEC-010, NFR-SEC-020.

## 3. 패턴 후보 스크리닝

### 3.1 카테고리-도전과제 매핑

| 도전과제 | 관련 카테고리 | 후보 패턴 |
|----------|---------------|-----------|
| 콕핏 1뷰 응답 | 핵심업무, 읽기 최적화 | Aggregation, BFF, Cache-Aside, Materialized View |
| 이벤트 체인 | 분산처리 | Pub/Sub, Saga, Choreography, Queue-Based Load Leveling |
| 외부 연동 장애 | 안정성, 핵심업무 | Circuit Breaker, Retry, Anti-Corruption Layer, Bulkhead |
| AI 지연·비용 | 안정성, 분산처리 | Rate Limiting, Queue-Based Load Leveling, Cache-Aside |
| 개인정보 보호 | 보안, 운영 | Gatekeeper, External Configuration Store |
| 운영 감시 | 운영 | Health Endpoint Monitoring |

### 3.2 스크리닝 결과

- 후보 패턴 수: 42개 → 13개
- 우선 평가 패턴: Gateway Routing, Gateway Aggregation, Backends for Frontends, Cache-Aside,  
  Materialized View, Publisher-Subscriber, Saga, Queue-Based Load Leveling, Circuit Breaker, Retry,  
  Rate Limiting, Anti-Corruption Layer, External Configuration Store
- 제외 카테고리: Sharding, Strangler Fig, Geodes, Deployment Stamps, Edge Workload Configuration
- 제외 사유: MVP 데이터 규모와 1차 국내 단일 리전 운영에는 과한 복잡도

## 4. 패턴 선정 매트릭스

### 4.1 적용 가중치

MVP/스타트업 가중치 적용.  
기능 적합성 35%, 성능 효과 10%, 운영 용이성 25%, 확장성 5% 적용.  
보안 적합성 10%, 비용 효율성 15% 적용.

| 패턴 | 기능 | 성능 | 운영 | 확장 | 보안 | 비용 | 총점 |
|------|:----:|:----:|:----:|:----:|:----:|:----:|:----:|
| Gateway Routing | 8 | 6 | 9 | 7 | 8 | 8 | 8.00 |
| Gateway Aggregation | 9 | 8 | 8 | 6 | 7 | 8 | 8.20 |
| Backends for Frontends | 8 | 8 | 7 | 7 | 7 | 7 | 7.55 |
| Cache-Aside | 8 | 9 | 8 | 7 | 6 | 9 | 8.05 |
| Materialized View | 7 | 9 | 6 | 6 | 6 | 7 | 7.00 |
| Publisher-Subscriber | 9 | 7 | 8 | 8 | 7 | 8 | 8.20 |
| Saga | 9 | 6 | 6 | 7 | 7 | 7 | 7.35 |
| Queue-Based Load Leveling | 8 | 8 | 7 | 8 | 7 | 8 | 7.75 |
| Circuit Breaker | 8 | 7 | 8 | 7 | 8 | 8 | 7.90 |
| Retry | 8 | 6 | 9 | 6 | 7 | 9 | 8.00 |
| Rate Limiting | 7 | 7 | 8 | 7 | 8 | 8 | 7.55 |
| Anti-Corruption Layer | 8 | 5 | 7 | 7 | 8 | 7 | 7.25 |
| External Configuration Store | 7 | 5 | 8 | 6 | 9 | 8 | 7.35 |

### 4.2 선정 패턴

| 우선순위 | 패턴 | 적용 위치 | 선정 이유 |
|:--------:|------|-----------|-----------|
| 1 | Publisher-Subscriber | 이벤트 백본 | 신청·확정·초대·출결·수료·환불의 느슨한 연결 |
| 2 | Gateway Aggregation | edumng-svc cockpit 모듈 | 콕핏 1뷰 집계 요청 수 축소 |
| 3 | Cache-Aside | 콕핏 요약, AI 응답, 코드성 설정 | 1.5초 응답과 부분 실패 폴백 달성 |
| 4 | Gateway Routing | API Gateway | 단일 진입점과 서비스 라우팅 단순화 |
| 5 | Retry | 외부 API, 메시지 소비자 | 일시 오류 복구와 발송 도달률 개선 |
| 6 | Circuit Breaker | Zoom, 디스코드, 거래내역, LLM | 외부 장애 전파 차단 |
| 7 | Queue-Based Load Leveling | PDF, 알림, AI enrichment | 장시간 작업의 부하 평탄화 |
| 8 | Saga | 환불, 확정 후속, 수료 후속 | 일부 실패 보상과 재시도 추적 |
| 9 | Rate Limiting | AI API, 공개 신청 API | 비용 폭주와 신청 스파이크 방어 |
| 10 | Anti-Corruption Layer | 외부 어댑터 | 외부 API 의미 차이를 내부 모델과 분리 |
| 11 | External Configuration Store | 시크릿, 프롬프트 | 재배포 없는 설정 변경과 보안 관리 |

### 4.3 MVP 복잡도 제어

| 구분 | 패턴 | 적용 이유 |
|------|------|-----------|
| 핵심 패턴 | Publisher-Subscriber, Saga, Gateway Aggregation, Cache-Aside | C1·C2·C3 직접 구현 |
| 안정성 패턴 | Retry, Circuit Breaker, Queue-Based Load Leveling | 외부 연동·AI 지연 격리 |
| 경계 패턴 | Gateway Routing, Anti-Corruption Layer, Config Store | 진입점·어댑터·설정 분리 |

MVP 구현 우선순위는 핵심 패턴 → 안정성 패턴 → 경계 패턴 순서임.  
단, Gateway Routing은 서비스 진입점이므로 Sprint 1 기반 작업에 포함함.

### 4.4 이벤트 백본 구현 표준

| 항목 | MVP 표준 |
|------|----------|
| 브로커 | AWS MSK 또는 동급 Managed Kafka |
| 발행 패턴 | Transactional Outbox |
| 발행 방식 | 비즈니스 저장과 Outbox 적재를 같은 DB 트랜잭션에서 수행 |
| 스키마 | JSON Schema 또는 Avro, BACKWARD 호환 정책 |
| 토픽명 | `{domain}.{aggregate}.{event}.v{N}` |
| DLQ | 토픽별 `.dlq` suffix, 30일 보관 |
| 추적 | `event_id`, `correlation_id`, `tenant_id`, `occurred_at` 필수 |

NFR-MSG-010과 일치하도록 Pub/Sub는 단순 이벤트 발행이 아니라  
Managed Kafka, 스키마 레지스트리, Transactional Outbox, DLQ를 포함한 표준으로 구현함.

### 4.5 보류 패턴

| 패턴 | 보류 사유 | 재검토 시점 |
|------|-----------|-------------|
| Materialized View | 초기 콕핏은 Redis 캐시로 충분함 | 집계 쿼리 병목 발생 시 |
| CQRS | 읽기/쓰기 분리 복잡도가 MVP 가치보다 큼 | 조회 부하가 쓰기 부하를 압도할 때 |
| Event Sourcing | 스키마 진화와 리플레이 운영 부담 큼 | 감사 리플레이 요구 강화 시 |
| Bulkhead | HTTP client pool 격리로 우선 대응 가능 | 외부 장애가 풀 고갈로 이어질 때 |
| Choreography | MVP는 Saga 흐름 추적이 더 중요함 | 중앙 조정 병목 확인 시 |

## 5. 패턴 조합 검증

### 5.1 시너지 조합

| 조합 | 효과 |
|------|------|
| Gateway Routing + Gateway Aggregation | 외부 진입점 단순화와 콕핏 집계 최적화 동시 달성 |
| Publisher-Subscriber + Saga | 느슨한 이벤트 연결과 실패 보상 추적 동시 달성 |
| Cache-Aside + Gateway Aggregation | 콕핏 1뷰 응답 시간 단축과 부분 실패 폴백 제공 |
| Circuit Breaker + Retry | 일시 장애 복구와 지속 장애 차단의 균형 확보 |
| Queue-Based Load Leveling + Rate Limiting | AI·PDF·알림의 비용과 처리량 제어 |
| Anti-Corruption Layer + External Configuration Store | 외부 API 변경과 자격증명 교체 영향 최소화 |

### 5.2 충돌 및 대응

| 충돌 가능성 | 원인 | 대응 |
|-------------|------|------|
| Retry + Circuit Breaker | 재시도 장애 증폭 가능 | 최대 횟수, 지수백오프, 서킷 상태 공유 |
| Cache-Aside + 실시간 콕핏 | 오래된 상태 노출 가능 | TTL 15~60초, SSE 갱신 적용 |
| Saga + 사용자 즉시 응답 | 장시간 보상 흐름 가능 | 즉시 응답 후 Saga 상태 카드 표시 |
| AI 동기 호출 + 500ms 목표 | LLM 응답 지연 가능 | 룰 즉시 응답, LLM 근거는 비동기 갱신 |

## 6. 적용 설계

```mermaid
graph TB
    User["강사/수강생"] --> FE["Web/Mobile Frontend"]
    FE --> GW["API Gateway<br/>Gateway Routing"]
    GW --> EDU["edumng-svc<br/>온보딩·강좌·라이브·콕핏·Saga"]
    GW --> ENR["enroll-svc<br/>신청·입금·환불·CRM"]
    EDU --> CACHE["Redis<br/>Cache-Aside"]
    ENR --> CACHE
    EDU --> BUS["MSK/Event Bus<br/>Pub/Sub + DLQ"]
    ENR --> BUS
    BUS --> EDU
    BUS --> ENR
    BUS --> AIQ["AI/PDF/알림 Queue<br/>Load Leveling"]
    AIQ --> AI["ai-svc<br/>LLM·STT·분류"]
    ENR --> AI
    EDU --> AI
    AI --> LLM["External LLM/STT<br/>Circuit Breaker"]
    EDU --> EXT["Zoom/Discord/알림<br/>Anti-Corruption Layer"]
    ENR --> BANK["거래내역 Gateway<br/>Anti-Corruption Layer"]
    EDU --> CFG["External Configuration Store<br/>Secrets/Prompt/Channel"]
    ENR --> CFG
    AI --> CFG
```

## 7. 단계별 적용 로드맵

### 7.1 Phase 1: MVP

| 패턴 | 적용 범위 |
|------|-----------|
| Gateway Routing | API Gateway 단일 진입점 |
| Publisher-Subscriber | 신청, 입금확정, 초대, 출결, 수료, 환불 이벤트 |
| Gateway Aggregation | 콕핏 1뷰 조회 |
| Cache-Aside | 콕핏 요약, AI 응답, 코드성 설정 |
| Retry + Circuit Breaker | Zoom, 디스코드, 거래내역, 알림, LLM 호출 |
| Queue-Based Load Leveling | PDF 발급, 알림 발송, AI 비동기 enrichment |
| Saga | 환불 Saga, 확정 후속 Saga, 수료 후속 Saga |
| Rate Limiting | AI 사용량 한도, 공개 신청 API 보호 |
| Anti-Corruption Layer | 외부 어댑터 모델 분리 |
| External Configuration Store | 시크릿, 프롬프트, 채널 설정 |

### 7.2 Phase 2: 확장

| 후보 | 도입 조건 |
|------|-----------|
| Materialized View | 콕핏·통계 조회 부하 증가 |
| CQRS | CRM·통계 읽기 모델 독립 필요 |
| Bulkhead | 외부 연동 풀 고갈 또는 장애 격리 강화 필요 |
| Health Endpoint Monitoring 고도화 | 서비스별 SLO 대시보드 운영 |

### 7.3 Phase 3: 고도화

| 후보 | 도입 조건 |
|------|-----------|
| Event Sourcing | 정산·감사 리플레이 요구 강화 |
| Deployment Stamps | 테넌트 단위 격리 또는 엔터프라이즈 고객 유치 |
| Geodes | 해외 리전 또는 글로벌 강사 확장 |

## 8. 아키텍처 결정

### ADR-001. MVP 서비스 수는 3개로 제한

- 결정: `enroll-svc`, `edumng-svc`, `ai-svc` 구성
- 근거: 유저스토리 v2.2의 서비스 매핑과 1인 강사 MVP 운영 복잡도 최소화
- 대안: 이벤트 스토밍 초안의 9개 서비스 분리
- 기각 사유: 10주 MVP 범위에서 배포·관측·운영 비용 과다

### ADR-002. Event Sourcing은 MVP에서 보류

- 결정: 도메인 이벤트는 발행·구독과 감사 로그로 남김.  
  전체 상태 복원 패턴은 적용하지 않음
- 근거: 신청·입금·환불의 멱등성은 Inbox와 Saga 로그로 충족 가능
- 재검토: 과금·정산 감사 리플레이가 핵심 요구가 되는 시점

### ADR-003. AI는 동기 결정 경로의 필수 의존성으로 두지 않음

- 결정: 500ms 동기 경로는 룰 기반 근거를 우선 반환하고, LLM 근거는 비동기 갱신
- 근거: 입금 확정 UX를 LLM 지연과 장애에서 보호
- 기대 효과: 핵심 신청·입금 흐름의 가용성 유지와 AI 비용 통제

## 9. 구현 시 고려사항

- 모든 외부 웹훅은 Inbox 테이블에 먼저 저장하고 서명검증·멱등성 검사를 수행
- 모든 이벤트는 `event_id`, `event_type`, `occurred_at`, `tenant_id`, `correlation_id` 포함
- 모든 Saga 단계는 `saga_id + step_id + action` 기준 멱등성 키 사용
- 콕핏 캐시는 `stale-while-revalidate` 정책으로 부분 실패 시 기존 값을 표시
- AI 응답은 `model_version`, `prompt_version`, `latency_ms`, `token_usage`, `fallback_used` 메타데이터 포함
- 외부 API 설정, 프롬프트, 채널별 제한값은 코드 하드코딩 금지
