# 캐시 DB 설계서

## 데이터설계 요약

| 항목 | 내용 |
|------|------|
| 캐시 시스템 | Redis 7.x |
| 분리 방식 | Redis database 번호 |
| 사용 DB | DB 0~4 |
| 예비 DB | DB 5~15 |
| Key Naming | `{domain}:{entity}:{id}` 또는 `{domain}:{entity}:{id}:{subId}` |

## 1. Redis Database 할당표

| Database | 소유 영역 | 용도 | 접근 서비스 |
|:--------:|-----------|------|-------------|
| DB 0 | 공통 | 세션, 인증 토큰, 공통 설정 | API Gateway, 공통 모듈 |
| DB 1 | enroll-svc | 신청·입금·멱등성 캐시 | enroll-svc |
| DB 2 | edumng-svc | 콕핏, 라이브, 출결, 수료, 구독, Saga 캐시 | edumng-svc |
| DB 3 | ai-svc | AI 응답, 프롬프트, 사용량, Rate Limit 캐시 | ai-svc |
| DB 4 | 이벤트 공통 | 이벤트 중복 방지, DLQ 빠른 조회 | Event Worker |
| DB 5~14 | 예비 | 확장용 | 미정 |
| DB 15 | 예비 | 긴급 마이그레이션·백업 | 운영자 |

## 2. 공통 캐시 DB 0

| 캐시 키 패턴 | 설명 | TTL | 타입 |
|--------------|------|-----|------|
| `auth:session:{userId}` | 사용자 세션 | 30분 | Hash |
| `auth:token:{sessionId}` | JWT 토큰 메타 | 24시간 | String |
| `config:public:{key}` | 공통 공개 설정 | 10분 | String |
| `rate:gateway:{clientId}` | API Gateway 요청 제한 | 1분 | String |

## 3. enroll-svc 캐시 DB 1

| 캐시 키 패턴 | 설명 | TTL | 타입 |
|--------------|------|-----|------|
| `cockpit:enrollment:{courseId}` | 신청 요약 | 30초 | Hash |
| `cockpit:payment-match:{courseId}` | 입금 매칭 큐 | 10초 | List |
| `cockpit:confirmed:{courseId}` | 확정 카운트 | 30초 | Hash |
| `idempotency:transaction:{providerTransactionId}` | 거래내역 중복 차단 | 24시간 | String |

## 4. edumng-svc 캐시 DB 2

| 캐시 키 패턴 | 설명 | TTL | 타입 |
|--------------|------|-----|------|
| `cockpit:live:{courseId}` | 라이브·출결 요약 | 60초 | Hash |
| `cockpit:completion:{courseId}` | 수료 진행률 | 60초 | Hash |
| `subscription:usage:{instructorId}` | 구독 사용량 | 300초 | Hash |
| `notification:delivery:{courseId}` | 알림 도달률 | 60초 | Hash |
| `saga:status:{sagaId}` | Saga 상태 | 300초 | Hash |

## 5. ai-svc 캐시 DB 3

| 캐시 키 패턴 | 설명 | TTL | 타입 |
|--------------|------|-----|------|
| `ai:response:{feature}:{hash}` | AI 응답 캐시 | 24시간 | Hash |
| `ai:prompt:{feature}:active` | 활성 프롬프트 | 10분 | String |
| `ai:usage:{instructorId}:{yyyymm}` | 월별 AI 사용량 | 1시간 | Hash |
| `ai:rate:{instructorId}:{feature}` | 기능별 Rate Limit | 1분 | String |
| `ai:circuit:{provider}` | LLM Provider Circuit 상태 | 30초 | String |

## 6. 이벤트 공통 캐시 DB 4

| 캐시 키 패턴 | 설명 | TTL | 타입 |
|--------------|------|-----|------|
| `event:processed:{eventId}` | 이벤트 중복 소비 차단 | 7일 | String |
| `event:correlation:{correlationId}` | 추적 ID별 최신 상태 | 24시간 | Hash |
| `dlq:summary:{service}` | 서비스별 DLQ 요약 | 5분 | Hash |

## 7. 무효화 정책

| 이벤트 | 무효화 대상 |
|--------|-------------|
| EnrollmentSubmitted | `cockpit:enrollment:{courseId}` |
| PaymentMatched | `cockpit:payment-match:{courseId}` |
| PaymentConfirmed | `cockpit:confirmed:{courseId}`, `cockpit:payment-match:{courseId}` |
| AttendanceCalculated | `cockpit:live:{courseId}` |
| CompletionConfirmed | `cockpit:completion:{courseId}` |
| SubscriptionChanged | `subscription:usage:{instructorId}` |
| AIUsageRecorded | `ai:usage:{instructorId}:{yyyymm}` |

## 8. Redis Cluster 전환 시

Redis Cluster는 database 번호 분리를 지원하지 않음.  
Cluster 전환 시 다음 Prefix 방식으로 대체함.

```text
{common}:auth:session:{userId}
{enroll}:cockpit:payment-match:{courseId}
{edumng}:cockpit:completion:{courseId}
{ai}:ai:response:{feature}:{hash}
{event}:event:processed:{eventId}
```
