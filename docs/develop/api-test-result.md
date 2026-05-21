# API 통합 테스트 결과

## 개요

| 항목 | 내용 |
|------|------|
| 테스트 일시 | 2026-05-21 |
| 테스트 환경 | localhost (Spring Boot 4.0.3 / Java 24 / FastAPI 0.136.1) |
| 테스트 도구 | curl 기반 bash 스크립트 (`/tmp/api-test.sh`) |
| 결과 | **17/17 PASS (100%)** |

## 서비스 기동 정보

| 서비스 | 포트 | 상태 |
|--------|------|------|
| edumng-svc (Spring Boot) | 8082 | 정상 기동 |
| enroll-svc (Spring Boot) | 8085 | 정상 기동 |
| ai-svc (FastAPI) | 8000 | 정상 기동 |
| PostgreSQL | 5432 | Docker Compose |
| Redis | 6379 | Docker Compose |
| Kafka (KRaft) | 9094 | Docker Compose |

## 테스트 결과 상세

### edumng-svc (E-001 ~ E-007)

| ID | 시나리오 | 예상 | 결과 |
|----|---------|------|------|
| E-001 | POST /auth/login 정상 로그인 | 200 | **PASS** |
| E-002 | POST /auth/login 잘못된 비밀번호 | 401 | **PASS** |
| E-003 | GET /cockpit/summary 콕핏 요약 조회 | 200 | **PASS** |
| E-004 | POST /courses 강좌 등록 | 201 | **PASS** |
| E-005 | GET /courses/{id} 강좌 단건 조회 | 200 | **PASS** |
| E-006 | POST /subscriptions/usage-check 구독 사용량 확인 | 200 | **PASS** |
| E-007 | POST /notifications 알림 발송 요청 | 202 | **PASS** |

### enroll-svc (N-001 ~ N-006)

| ID | 시나리오 | 예상 | 결과 |
|----|---------|------|------|
| N-001 | POST /enrollments 수강신청 정상 접수 | 201 | **PASS** |
| N-002 | POST /enrollments 필수 동의 미완료 거부 | 422 | **PASS** |
| N-003 | POST /webhooks/transactions 거래내역 웹훅 수신 | 200 | **PASS** |
| N-004 | GET /payments/matches 입금 매칭 목록 조회 | 200 | **PASS** |
| N-005 | POST /payments/matches/{id}/confirm 입금 매칭 확정 | 200 | **PASS** |
| N-006 | POST /refunds 환불 요청 | 201 | **PASS** |

### ai-svc (A-001 ~ A-004)

| ID | 시나리오 | 예상 | 결과 |
|----|---------|------|------|
| A-001 | GET /health 헬스체크 | 200 | **PASS** |
| A-002 | POST /infer/match 입금 근거 추론 | 200 | **PASS** |
| A-003 | POST /content/course-pages 소개페이지 초안 생성 | 202 | **PASS** |
| A-004 | GET /usage/{instructorId} 사용량 조회 | 200 | **PASS** |

## 발견 및 수정 이력

| 문제 | 원인 | 수정 내용 |
|------|------|---------|
| N-002/N-003/N-005/N-006 403 | enroll-svc GlobalExceptionHandler 없음, 웹훅 URL 미인증 처리 | `GlobalExceptionHandler` 추가, SecurityConfig에 `/api/v1/webhooks/**` permitAll 추가 |
| E-004 500 | `CourseSessionEntity`가 `BaseTimeEntity` 미상속으로 `created_at` NULL 위반 | `extends BaseTimeEntity` 추가 |
| N-005/N-006 500 | DB 시드 데이터의 enrollment status가 `PENDING`이나 enum에 `PENDING` 없음 | seed.sql 수정 (`PENDING` → `RESERVED`) 및 DB 직접 업데이트 |

## 테스트 재현 방법

```bash
# 1. 백킹서비스 기동 (Docker Compose)
docker compose up -d

# 2. DB 시드 데이터 적용
PGPASSWORD='P@ssw0rd$' psql -h localhost -U edumng -d enroll_svc \
  -f enroll-svc/src/test/resources/data/seed.sql

# 3. 백엔드 서비스 기동 (별도 터미널)
bash tools/start-edumng-svc.sh   # 포트 8082
bash tools/start-enroll-svc.sh   # 포트 8085

# 4. AI 서비스는 별도 기동 (포트 8000)

# 5. 테스트 실행
bash /tmp/api-test.sh
```
