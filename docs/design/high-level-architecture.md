# HighLevel 아키텍처 정의서

## 1. 개요

### 1.1 프로젝트 개요

| 항목 | 내용 |
|------|------|
| 프로젝트 | edumng |
| 비즈니스 목적 | 1인 Zoom 라이브 강사의 모집, 입금확인, 출결, 수료 운영 시간 절감 |
| 핵심 기능 | 강좌 등록, 공개 모집, 무통장 입금 매칭, Zoom 출결, 수료증, 콕핏 1뷰 |
| 대상 사용자 | 부트캠프형 단기 집중 강사, 자체 채널 모집 수강생 |
| 초기 규모 | 회차당 20-30명, 강사 500명 동시 운영 대응 |

### 1.2 아키텍처 범위 및 경계

| 구분 | 범위 |
|------|------|
| 시스템 범위 | Web Frontend, API Gateway, enroll-svc, edumng-svc, ai-svc, 이벤트 백본, 캐시, DB |
| 포함 시스템 | 신청, 입금 매칭, 환불, 강좌, Zoom 라이브, 출결, 수료, 알림, 콕핏, AI 보강 |
| 제외 시스템 | PG 정산 대행, 거래내역 Gateway 자체 구현, Zoom/Discord 자체 구현 |
| 외부 연동 | 거래내역 Gateway, Zoom, Discord, 이메일, SMS, 알림톡, LLM Provider |

### 1.3 문서 구성

4+1 View 모델을 기준으로 논리, 프로세스, 개발, 물리, 운영 관점의 아키텍처 정의함.  
주요 기술 선택은 ADR로 기록하고, 상세 계약은 개별 설계 산출물을 참조함.

## 2. 아키텍처 요구사항

### 2.1 기능 요구사항 요약

| 영역 | 주요 기능 | 우선순위 |
|------|-----------|----------|
| 모집·입금 | 수강 신청, 대기열, 거래내역 수신, 2축 매칭, 1클릭 확정 | P1 |
| 교육 운영 | 강좌 등록, 회차 일정, Zoom 링크, 출결 웹훅, 수료 산정 | P1 |
| AI 보강 | 입금 근거, 소개페이지 초안, 커리큘럼 엑셀 파싱 | P1 |
| 콕핏 | 신청·입금·라이브·수료·알림 상태 1뷰, SSE 갱신 | P1 |
| 환불·보상 | 환불 접수, 정원 복원, Zoom/Discord 회수, Saga 재시도 | P1 |
| 확장 후보 | STT 요약, 후기 분류, SNS 카피 추출 | P2 |

### 2.2 비기능 요구사항

| 항목 | 목표 | 구현 전략 |
|------|------|-----------|
| API 응답 | P95 200ms | REST 경계 단순화, 인덱스, Redis 캐시 |
| 콕핏 1뷰 | P95 1.5초, P99 3초 | Gateway Aggregation, fan-out timeout, stale cache |
| 입금 카드 노출 | 거래내역 수신 후 P95 30초 | Inbox, 매칭 워커, SSE 카드 갱신 |
| AI 동기 응답 | 500ms 제한 | 룰 기반 즉시 폴백, LLM 비동기 보강 |
| PDF 발급 | 50명 5분 이내 | SQS 기반 Queue-Based Load Leveling |
| 가용성 | MVP 월간 99.5% | Multi-AZ DB, 서비스 수평 확장, DLQ |
| 보안 | PII와 자격증명 보호 | 암호화, 서명검증, 최소 권한, 감사 로그 |

### 2.3 아키텍처 제약사항

- MVP 서비스 수는 `enroll-svc`, `edumng-svc`, `ai-svc` 3개로 제한함
- 서비스 간 DB 직접 조회와 조인 금지
- AI 결과는 핵심 신청·입금 흐름의 필수 의존성으로 두지 않음
- 클라우드는 AWS 기준으로 설계함
- 초기 비용을 고려하여 관리형 서비스를 우선 사용함

## 3. 아키텍처 설계 원칙

### 3.1 핵심 설계 원칙

1. 핵심 가치 우선 보호: 입금 매칭, 자동 흐름, 콕핏 1뷰 우선 보호
2. 느슨한 결합: 서비스 간 이벤트와 명시적 API 계약 사용
3. 장애 격리: 외부 API와 AI 장애를 Circuit Breaker와 폴백으로 격리
4. 데이터 독립성: 서비스별 DB 소유권과 서비스 간 FK 금지
5. 운영 단순성: MVP는 관리형 AWS 서비스와 제한된 서비스 수로 시작
6. 관측 가능성: 로그, 메트릭, 트레이스, correlation_id 기반 추적

### 3.2 품질 속성 우선순위

| 순위 | 품질 속성 | 중요도 | 전략 |
|------|-----------|--------|------|
| 1 | 신뢰성 | High | Inbox, Outbox, Saga, DLQ, 멱등성 |
| 2 | 응답성 | High | Cache-Aside, Gateway Aggregation, SSE |
| 3 | 보안 | High | WAF, OAuth/JWT, KMS, Secrets Manager |
| 4 | 비용 효율 | Medium | Serverless/Managed 우선, Autoscaling |
| 5 | 확장성 | Medium | EKS HPA, MSK/SQS, Redis cache |

## 4. 논리 아키텍처

### 4.1 시스템 컨텍스트 다이어그램

- 논리 아키텍처 문서: `docs/design/logical-architecture.md`
- 논리 아키텍처 다이어그램: `docs/design/logical-architecture.mmd`

### 4.2 바운디드 컨텍스트

```mermaid
flowchart LR
    FE["Web Frontend"] --> GW["API Gateway"]
    GW --> ENR["모집·입금 컨텍스트<br/>enroll-svc"]
    GW --> EDU["교육 운영 컨텍스트<br/>edumng-svc"]
    ENR --> AI["AI 추론 컨텍스트<br/>ai-svc"]
    EDU --> AI
    ENR --> EVT["이벤트 컨텍스트<br/>MSK/SQS/DLQ"]
    EDU --> EVT
    AI --> EVT
    EVT --> ENR
    EVT --> EDU
    EDU --> EXT["Zoom/Discord/알림"]
    ENR --> BANK["거래내역 Gateway"]
```

### 4.3 마이크로서비스 구성

| 서비스 | 책임 | 데이터 소유 |
|--------|------|-------------|
| enroll-svc | 신청, 대기열, 거래내역, 입금 매칭, 확정, 환불, CRM | 신청, 매칭, 환불, 수강생 |
| edumng-svc | 온보딩, 강좌, Zoom, 출결, 수료, 알림, 콕핏, Saga | 강사, 강좌, 회차, 출결, 수료 |
| ai-svc | 입금 근거, 소개페이지, 커리큘럼 파싱 | 추론 결과, 프롬프트, 사용량 |

### 4.4 서비스 간 통신 패턴

| 패턴 | 적용 |
|------|------|
| REST | Frontend에서 API Gateway를 거쳐 서비스 명령·조회 수행 |
| Gateway Aggregation | `edumng-svc.cockpit`이 콕핏 1뷰 fan-out 수행 |
| Publisher-Subscriber | 신청, 확정, 출결, 수료, 환불 이벤트 발행·구독 |
| Queue-Based Load Leveling | PDF, 알림, AI 비동기 enrichment 작업 처리 |
| Saga | 환불, 확정 후속, 수료 후속 보상 흐름 관리 |

## 5. 프로세스 아키텍처

### 5.1 핵심 사용자 여정

```mermaid
flowchart TD
    A["강사 온보딩"] --> B["강좌·회차 등록"]
    B --> C["AI 소개페이지 초안 생성"]
    C --> D["공개 모집 URL 배포"]
    D --> E["수강생 신청"]
    E --> F["거래내역 수신"]
    F --> G["입금 매칭 카드 생성"]
    G --> H["강사 1클릭 확정"]
    H --> I["Zoom 초대·알림 발송"]
    I --> J["라이브 출결 수집"]
    J --> K["수료 산정·수료증 발급"]
    K --> L["콕핏 종료 리포트"]
```

### 5.2 시스템 간 통합 프로세스

| 프로세스 | 시퀀스 설계 |
|----------|-------------|
| 강사 온보딩·강좌 등록 | `docs/design/sequence/outer/강사온보딩-강좌등록.puml` |
| 수강 신청·입금 확정 | `docs/design/sequence/outer/수강신청-입금확정.puml` |
| 라이브 출결·수료증 | `docs/design/sequence/outer/라이브출결-수료증.puml` |
| 강사 콕핏 1뷰 | `docs/design/sequence/outer/강사콕핏1뷰.puml` |
| 환불·청약철회 Saga | `docs/design/sequence/outer/환불청약철회-Saga.puml` |
| 구독결제·플랜 한도 | `docs/design/sequence/outer/구독결제-플랜한도.puml` |

### 5.3 동시성 및 동기화

| 대상 | 전략 |
|------|------|
| 정원 점유 | Redis 기반 짧은 TTL 락과 DB 상태 전이 병행 |
| 거래내역 웹훅 | provider_transaction_id 유니크 제약과 Inbox 멱등 처리 |
| 이벤트 발행 | Transactional Outbox, correlation_id, event_id 사용 |
| 콕핏 갱신 | Redis Cache-Aside와 SSE 카드 단위 갱신 |
| Saga 재시도 | 단계별 idempotency key, DLQ, 수기 처리 가이드 |

## 6. 개발 아키텍처

### 6.1 개발 언어 및 프레임워크

| 영역 | 기술 | 기준 버전 | 선정 이유 |
|------|------|-----------|-----------|
| Java 백엔드 | Java, Spring Boot | Java 25 LTS, Spring Boot 4.0.x | 장기 지원과 Spring 생태계 활용 |
| AI 서비스 | Python, FastAPI, Pydantic | Python 3.14.x, FastAPI 0.136.x, Pydantic 2.13.x | AI 생태계 활용 |
| Frontend | TypeScript, Next.js, React | TS 6.0.x, Next.js 16.2.x, React 19.2.x | SSR/CSR 혼합 |
| API 계약 | OpenAPI 3.0.3 | 3.0.3 | 프론트·백엔드 계약 명확화 |
| DB | PostgreSQL | 15 이상 | 트랜잭션, jsonb, 인덱스, 운영 안정성 |

### 6.2 서비스별 개발 아키텍처 패턴

| 서비스 | 패턴 | 패키지 |
|--------|------|--------|
| enroll-svc | Clean Architecture | `com.unicorn.edumng.enrollsvc` |
| edumng-svc | Layered Architecture | `com.unicorn.edumng.edumngsvc` |
| ai-svc | FastAPI Router-Service 구조 | `ai_svc` |
| common | 공통 모듈 | `com.unicorn.edumng.common` |

### 6.3 개발 가이드라인

| 항목 | 기준 |
|------|------|
| 패키지 기준 | `docs/design/class/package-structure.md` |
| API 기준 | `docs/design/api/*.yaml` |
| 클래스 기준 | `docs/design/class/*.puml` |
| DB 기준 | `docs/design/database/*-schema.md` |
| 코딩 표준 | https://github.com/unicorn-plugins/npd/blob/main/resources/references/standard_comment.md |
| 테스트 전략 | https://github.com/unicorn-plugins/npd/blob/main/resources/references/standard_testcode.md |

## 7. 물리 아키텍처

### 7.1 AWS 클라우드 아키텍처 패턴

| 패턴 | AWS 구성 |
|------|----------|
| Gateway Routing | Amazon API Gateway 또는 ALB Ingress Controller |
| Publisher-Subscriber | Amazon MSK Serverless, AWS Glue Schema Registry |
| Queue-Based Load Leveling | Amazon SQS, DLQ |
| Cache-Aside | Amazon ElastiCache for Redis |
| External Configuration Store | AWS Secrets Manager, AWS Systems Manager Parameter Store |
| Circuit Breaker/Retry | 애플리케이션 라이브러리와 AWS SDK retry 정책 |

### 7.2 인프라스트럭처 구성

```mermaid
flowchart TB
    U["사용자"] --> R53["Route 53"]
    R53 --> CF["CloudFront + WAF"]
    CF --> FE["S3/Amplify 또는 Next.js Runtime"]
    CF --> APIGW["API Gateway"]
    APIGW --> ALB["ALB Ingress"]
    ALB --> EKS["EKS Cluster"]
    EKS --> ENR["enroll-svc Pod"]
    EKS --> EDU["edumng-svc Pod"]
    EKS --> AI["ai-svc Pod"]
    ENR --> RDS1["RDS PostgreSQL<br/>enroll_svc"]
    EDU --> RDS2["RDS PostgreSQL<br/>edumng_svc"]
    AI --> RDS3["RDS PostgreSQL<br/>ai_svc"]
    ENR --> REDIS["ElastiCache Redis"]
    EDU --> REDIS
    AI --> REDIS
    ENR --> MSK["MSK Serverless"]
    EDU --> MSK
    AI --> MSK
    EKS --> SQS["SQS + DLQ"]
    EKS --> SEC["Secrets Manager / SSM"]
```

### 7.3 컴퓨팅 리소스

| 구성요소 | 사양 | 스케일링 전략 |
|----------|------|---------------|
| Frontend | CloudFront + S3 또는 Next.js 컨테이너 | 정적 자산 CDN, SSR 필요 시 HPA |
| API Gateway | Amazon API Gateway 또는 ALB | 요청량 기반 관리형 확장 |
| Backend | EKS on Fargate 또는 Managed Node Group | HPA, PDB, Rolling Update |
| AI Service | EKS 별도 Deployment | CPU/메모리와 요청 큐 기준 HPA |
| Worker | EKS Worker Deployment | SQS depth 기준 KEDA/HPA |
| PostgreSQL | Amazon RDS/Aurora PostgreSQL Multi-AZ | Read Replica는 Phase 2 검토 |
| Redis | ElastiCache Redis Multi-AZ | 메모리 사용률 기준 확장 |

## 8. 기술 스택 아키텍처

### 8.1 API Gateway 및 트래픽 관리

| 항목 | 선택 |
|------|------|
| Public Gateway | Amazon API Gateway |
| Cluster Ingress | AWS Load Balancer Controller |
| 인증 전처리 | JWT 검증, 요청 제한, correlation_id 주입 |
| Service Mesh | MVP 보류, 서비스 수 증가 시 AWS App Mesh 또는 Istio 검토 |

### 8.2 데이터 아키텍처

| 용도 | 제품 | 특징 |
|------|------|------|
| 트랜잭션 DB | Amazon RDS/Aurora PostgreSQL | 서비스별 database/schema, 내부 FK만 허용 |
| 캐시 | Amazon ElastiCache for Redis | DB 0~4 논리 분리, Cluster 전환 시 prefix 방식 |
| 이벤트 | Amazon MSK Serverless | Pub/Sub, Outbox relay, DLQ 연계 |
| 작업 큐 | Amazon SQS | PDF, 알림, AI enrichment |
| 객체 저장 | Amazon S3 | 수료증 PDF, 업로드 파일, 정적 자산 |
| 시크릿 | AWS Secrets Manager | 계좌 자격증명, OAuth 토큰, 외부 API 키 |

### 8.3 관측 가능성

| 항목 | 도구 |
|------|------|
| 메트릭 | Amazon CloudWatch, Prometheus |
| 로그 | CloudWatch Logs, OpenSearch 검토 |
| 분산 추적 | OpenTelemetry, AWS X-Ray |
| 대시보드 | CloudWatch Dashboard, Grafana |
| 알람 | CloudWatch Alarm, Slack/Email 연동 |

## 9. AI/ML 아키텍처

### 9.1 AI 서비스/모델 매핑

| 목적 | 엔드포인트 | 모델 전략 | SLA |
|------|------------|-----------|-----|
| 입금 매칭 근거 | `POST /infer/match` | Bedrock 또는 외부 LLM Provider 추상화 | 500ms 초과 폴백 |
| 소개페이지 초안 | `POST /content/course-pages` | 텍스트 생성 LLM | P95 3초 비동기 갱신 |
| 커리큘럼 파싱 | `POST /parse/curriculum` | 규칙 기반 파서 우선, LLM 보조 | 수기 입력 폴백 |
| 피드백 적재 | `POST /feedback/inferences` | 모델 없음, 피드백 저장 | P95 200ms |
| 사용량 조회 | `GET /usage/{instructorId}` | 모델 없음, Redis/PostgreSQL 집계 | P95 200ms |

### 9.2 AI 파이프라인

```mermaid
flowchart LR
    REQ["Backend Request"] --> LIMIT["UsageLimiter"]
    LIMIT --> CACHE["CacheManager"]
    CACHE -->|hit| RESP["Response + Metadata"]
    CACHE -->|miss| PROMPT["PromptBuilder"]
    PROMPT --> LLM["LLMClient"]
    LLM --> PARSER["ResponseParser"]
    PARSER --> STORE["InferenceResult 저장"]
    STORE --> CACHE
    STORE --> USAGE["AIUsageRecorded"]
    USAGE --> RESP
```

### 9.3 프롬프트 관리 전략

- `prompt_template` 테이블에서 feature, version, active 상태 관리
- 프롬프트 회귀 실패 시 직전 정상 버전으로 고정
- AI 응답에는 `source`, `model_used`, `latency_ms`, `token_usage`, `prompt_version` 포함
- MVP는 RAG 미적용, Phase 1.5에서 디스코드 어시스턴트 도입 시 벡터 DB 재검토

### 9.4 비용·성능 최적화

| 전략 | 내용 |
|------|------|
| 캐시 | `ai:response:{feature}:{hash}` 24시간 TTL |
| Rate Limit | 강사·기능별 분당 요청 제한 |
| 룰 폴백 | 입금 근거는 LLM 장애 시 룰 기반 근거 즉시 반환 |
| 비동기 보강 | LLM 결과는 이벤트와 SSE로 나중에 갱신 |
| 사용량 집계 | Redis 카운터와 PostgreSQL 월별 집계 병행 |

## 10. 개발 운영

### 10.1 CI/CD

| 단계 | 도구 | 정책 |
|------|------|------|
| CI | GitHub Actions | 빌드, 단위 테스트, OpenAPI 검증, PlantUML 검증 |
| 이미지 빌드 | Amazon ECR | 서비스별 이미지 태그, SBOM 생성 |
| CD | Argo CD | GitOps, 환경별 values 분리 |
| 배포 전략 | Kubernetes Rolling Update | readiness/liveness 기반 무중단 배포 |
| 롤백 | Argo CD rollback | 실패 시 이전 안정 버전 복구 |

### 10.2 Kubernetes 구성

| 항목 | 기준 |
|------|------|
| 클러스터 | Amazon EKS |
| 네임스페이스 | `edumng-dev`, `edumng-stg`, `edumng-prod` |
| 서비스 계정 | IRSA로 AWS 리소스 최소 권한 부여 |
| Secret 주입 | External Secrets Operator 또는 CSI Driver |
| Autoscaling | HPA, Worker는 SQS depth 기반 KEDA 검토 |

## 11. 보안 아키텍처

### 11.1 보안 원칙

| 원칙 | 구현 |
|------|------|
| Zero Trust | Gateway 인증, 서비스별 최소 권한, mTLS는 Phase 2 검토 |
| Defense in Depth | WAF, private subnet, SG, IAM, KMS 계층 방어 |
| Least Privilege | IRSA, Secrets Manager resource policy, DB 계정 분리 |
| Privacy by Design | PII 최소 저장, 마스킹, 접근 감사 |

### 11.2 위협 모델과 대응

| 위협 | 영향 | 대응 |
|------|------|------|
| 거래내역 웹훅 위조 | 입금 오인 확정 | 서명검증, provider_transaction_id 멱등성 |
| 공개 신청 API 스파이크 | 정원 락 경합, 비용 증가 | API Gateway Rate Limit, Redis 락 |
| LLM 장애·지연 | 입금 카드 생성 지연 | 500ms timeout, 룰 폴백, Circuit Breaker |
| OAuth 토큰 유출 | Zoom/Discord 권한 오남용 | Secrets Manager, KMS, 감사 로그 |
| 개인정보 과다 노출 | 컴플라이언스 리스크 | PII 마스킹, 로그 필터, 접근 감사 |

### 11.3 데이터 보안

- 전송 구간 TLS 적용
- RDS, ElastiCache, S3, MSK 저장 구간 암호화
- KMS CMK로 시크릿과 파일 암호화
- 계좌, 연락처, OAuth 토큰은 Secrets Manager 또는 암호화 컬럼 사용
- AI 요청 전 PII 마스킹 적용

## 12. 품질 속성 구현 전략

### 12.1 성능 최적화

| 계층 | 전략 | 기준 |
|------|------|------|
| API | 인덱스 기반 조회, Controller 단순화 | P95 200ms |
| 콕핏 | Gateway Aggregation, stale cache | P95 1.5초 |
| AI | Cache-Aside, timeout, 폴백 | 동기 500ms 제한 |
| Worker | SQS queue depth 기반 확장 | PDF 50명 5분 |

### 12.2 데이터베이스 최적화

- 서비스별 내부 FK만 사용하고 서비스 간 FK 금지
- `course_id`, `status`, `student_id`, `created_at` 중심 인덱스 적용
- JSONB는 컬렉션 성격의 값에 한정하고 핵심 조회 조건에는 사용 제한
- RDS connection pool은 서비스별 상한 설정

### 12.3 가용성 및 복원력

| 항목 | 구현 |
|------|------|
| Circuit Breaker | Zoom, Discord, 거래내역, LLM 호출 |
| Retry | 지수백오프, 최대 재시도, DLQ |
| Saga | 환불·확정·수료 후속 보상 흐름 |
| DR | RDS 자동 백업, S3 versioning, IaC 재생성 |
| RTO/RPO | MVP 목표 RTO 4시간, RPO 15분 |

## 13. 아키텍처 의사결정 기록

### 13.1 주요 ADR

| ID | 결정 사항 | 상태 | 이유 |
|----|-----------|------|------|
| ADR-001 | MVP 서비스 수를 3개로 제한 | Accepted | 운영 복잡도와 배포 비용 최소화 |
| ADR-002 | enroll-svc는 Clean Architecture 적용 | Accepted | 입금·환불·멱등성 도메인 규칙 보호 |
| ADR-003 | edumng-svc는 Layered Architecture 적용 | Accepted | MVP 통합 운영 서비스의 구현 속도 우선 |
| ADR-004 | AI를 핵심 거래 흐름의 필수 의존성에서 제외 | Accepted | LLM 장애 격리 |
| ADR-005 | Event Sourcing은 MVP 보류 | Accepted | Inbox/Outbox/Saga로 현재 감사·복구 요구 충족 |
| ADR-006 | AWS 관리형 서비스 우선 | Accepted | 1인 SaaS MVP의 운영 부담 감소 |

### 13.2 트레이드오프 분석

| 주제 | 선택 | 포기한 것 | 근거 |
|------|------|-----------|------|
| 일관성 vs 가용성 | 저장은 강함, 후속 작업은 최종 일관성 | 전 구간 동기화 | 장애 격리 |
| 성능 vs 최신성 | 콕핏 stale cache 허용 | 모든 카드 실시간 원장 조회 | 1.5초 응답 우선 |
| 비용 vs 확장성 | 단일 리전 Multi-AZ | 멀티 리전 active-active | MVP 규모와 비용 제약 |
| 단순성 vs 도메인 보호 | enroll는 Clean, edumng는 Layered | 전 서비스 Clean | 핵심 복잡도 보호 |

## 14. 구현 로드맵

| 단계 | 범위 | 주요 산출물 |
|------|------|-------------|
| Phase 1 MVP | 3개 서비스, 입금 매칭, 콕핏, Zoom 출결, 수료 | 운영 가능한 SaaS MVP |
| Phase 1.5 | STT 요약, 후기 분류, SNS 카피, 통계 보강 | AI 활용 확장 |
| Phase 2 | Materialized View, CQRS 일부, Bulkhead 고도화 | 조회·운영 부하 대응 |
| Phase 3 | Event Sourcing, Deployment Stamps, Multi-Region 검토 | 엔터프라이즈 확장 |

## 15. 위험 관리

### 15.1 아키텍처 위험

| 위험 | 영향도 | 확률 | 완화 방안 |
|------|--------|------|-----------|
| 거래내역 Gateway 연동 품질 편차 | 높음 | 중간 | ACL, Inbox, 수기 보정 UI |
| Zoom/Discord API 변경 | 중간 | 중간 | 외부 어댑터 격리, 계약 테스트 |
| AI 비용 증가 | 중간 | 중간 | 사용량 한도, 캐시, Rate Limit |
| MSK 운영 복잡도 | 중간 | 중간 | MSK Serverless, 초기 토픽 수 제한 |
| 콕핏 집계 병목 | 높음 | 낮음 | Cache-Aside, Materialized View 재검토 |

### 15.2 기술 부채 관리

- Materialized View와 CQRS는 MVP 이후 실제 조회 병목 확인 후 도입
- Service Mesh는 서비스 수와 트래픽 정책 복잡도 증가 시 재검토
- AI 모델·프롬프트 평가는 `docs/design/ai-service-design.md`에서 상세화
- Redis Cluster 전환 시 database 번호 분리에서 key prefix 방식으로 변경 필요

## 16. 부록

### 16.1 용어집

| 용어 | 정의 |
|------|------|
| Inbox | 외부 이벤트나 웹훅을 먼저 저장해 중복 처리를 막는 저장소 |
| Outbox | 업무 저장과 이벤트 발행을 안전하게 연결하는 발행 대기 저장소 |
| Saga | 여러 작업 중 일부 실패 시 보상 작업을 실행하는 흐름 |
| DLQ | 반복 실패 메시지를 격리하는 Dead Letter Queue |
| SSE | 서버가 브라우저에 단방향으로 변경 이벤트를 보내는 방식 |
| BFF | 화면에 맞춘 Backend For Frontend 집계 계층 |

### 16.2 관련 문서

| 문서 | 경로 |
|------|------|
| 아키텍처 패턴 정의서 | `docs/design/pattern-definition.md` |
| 논리 아키텍처 설계서 | `docs/design/logical-architecture.md` |
| 논리 아키텍처 다이어그램 | `docs/design/logical-architecture.mmd` |
| API 명세 | `docs/design/api/*.yaml` |
| 클래스 설계 | `docs/design/class/*.puml` |
| 패키지 구조 | `docs/design/class/package-structure.md` |
| 데이터 설계 | `docs/design/database/*.md` |
| 외부 시퀀스 | `docs/design/sequence/outer/*.puml` |
| 내부 시퀀스 | `docs/design/sequence/inner/*.puml` |
| 유저스토리 | `docs/plan/design/userstory.md` |
| UI/UX 설계 | `docs/plan/design/uiux/uiux.md` |

### 16.3 기술 버전 확인 참고

| 기술 | 확인 경로 |
|------|-----------|
| Java | https://www.oracle.com/java/technologies/downloads/ |
| Spring Boot | https://spring.io/projects/spring-boot/ |
| Python | https://www.python.org/downloads/ |
| Next.js | https://nextjs.org/docs/app/getting-started/installation |

## 문서 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|------|------|--------|-----------|
| v1.0 | 2026-05-19 | Codex | Phase 3/Step 1 HighLevel 아키텍처 최초 작성 |
