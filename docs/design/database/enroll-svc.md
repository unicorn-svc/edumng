# enroll-svc 데이터 설계서

## 데이터설계 요약

| 항목 | 내용 |
|------|------|
| 서비스 | enroll-svc |
| DBMS | PostgreSQL 15 |
| 스키마 | enroll_svc |
| 소유 데이터 | 신청, 입금 매칭, 거래내역 Inbox, 환불, 수강생 프로필, Outbox |
| 캐시 영역 | Redis DB 1 |
| 설계 기준 | `docs/design/class/enroll-svc.puml`의 Entity/Gateway 정의 |

## 1. 설계 원칙

- `enroll-svc` 전용 PostgreSQL 데이터베이스 사용
- `edumng-svc`, `ai-svc` 테이블로 FK 생성 금지
- 외부 서비스 식별자는 문자열 ID로만 저장
- 거래내역 웹훅은 Inbox에 먼저 저장 후 멱등 처리
- 이벤트 발행은 Outbox에 저장 후 비동기 발행
- 수강생 세그먼트 등 컬렉션 값은 별도 Entity가 없으므로 `jsonb` 컬럼으로 저장

## 2. 테이블 목록

| 테이블 | 매핑 클래스 | 설명 |
|--------|-------------|------|
| `enrollment` | EnrollmentEntity | 수강 신청, 대기열, 확정, 취소 상태 |
| `payment_match` | PaymentMatchEntity | 거래내역과 신청 간 매칭 후보 |
| `transaction_inbox` | TransactionInboxEntity | 거래내역 Gateway 웹훅 원본과 처리 상태 |
| `refund` | RefundEntity | 환불·청약철회 요청과 판정 결과 |
| `student_profile` | StudentProfileEntity | 수강생 누적 프로필과 세그먼트 |
| `outbox` | OutboxEntity | 도메인 이벤트 발행 대기열 |

## 3. 테이블 상세

### 3.1 enrollment

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| enrollment_id | varchar(40) | PK | 신청 ID |
| course_id | varchar(40) | NOT NULL | 강좌 ID, edumng-svc 소유 |
| student_id | varchar(40) | NOT NULL | 수강생 ID |
| student_name | varchar(80) | NOT NULL | 신청자명 |
| student_email | varchar(255) | NOT NULL | 신청자 이메일 |
| phone | varchar(30) | NULL | 휴대폰 번호 |
| depositor_name | varchar(80) | NOT NULL | 입금자명 |
| amount | integer | NOT NULL | 입금 예정 금액 |
| status | varchar(20) | NOT NULL | RESERVED, WAITLISTED, CONFIRMED, CANCELED |
| agreements | jsonb | NOT NULL | 필수·선택 동의 상태 |
| reserved_at | timestamptz | NOT NULL | 좌석 점유 시각 |
| confirmed_at | timestamptz | NULL | 입금 확정 시각 |
| canceled_at | timestamptz | NULL | 취소 시각 |
| created_at | timestamptz | NOT NULL | 생성 시각 |
| updated_at | timestamptz | NOT NULL | 수정 시각 |

### 3.2 payment_match

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| match_id | varchar(40) | PK | 매칭 후보 ID |
| enrollment_id | varchar(40) | FK | 신청 ID |
| transaction_id | varchar(80) | NOT NULL | 거래내역 Provider ID |
| depositor_name | varchar(80) | NOT NULL | 실제 입금자명 |
| amount | integer | NOT NULL | 실제 입금 금액 |
| confidence | numeric(5,4) | NOT NULL | 매칭 신뢰도 |
| reason | text | NULL | 룰 또는 AI 근거 |
| reason_source | varchar(20) | NOT NULL | RULE, LLM, CACHE |
| status | varchar(20) | NOT NULL | MATCHED, CONFLICT, CONFIRMED |
| confirmed_by | varchar(40) | NULL | 확정 강사 ID |
| confirmed_at | timestamptz | NULL | 확정 시각 |
| created_at | timestamptz | NOT NULL | 생성 시각 |
| updated_at | timestamptz | NOT NULL | 수정 시각 |

### 3.3 transaction_inbox

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| inbox_id | varchar(40) | PK | Inbox ID |
| provider_transaction_id | varchar(80) | UNIQUE | Provider 거래 ID |
| bank_code | varchar(30) | NOT NULL | 은행 코드 |
| account_no_masked | varchar(80) | NOT NULL | 마스킹 계좌번호 |
| depositor_name | varchar(80) | NOT NULL | 입금자명 |
| amount | integer | NOT NULL | 입금액 |
| memo | varchar(255) | NULL | 거래 메모 |
| transacted_at | timestamptz | NOT NULL | 거래 시각 |
| signature_valid | boolean | NOT NULL | 서명 검증 결과 |
| processed | boolean | NOT NULL | 처리 여부 |
| payload_json | jsonb | NOT NULL | 원본 Payload |
| received_at | timestamptz | NOT NULL | 수신 시각 |
| processed_at | timestamptz | NULL | 처리 시각 |

### 3.4 refund

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| refund_id | varchar(40) | PK | 환불 ID |
| enrollment_id | varchar(40) | FK | 신청 ID |
| requester_type | varchar(20) | NOT NULL | STUDENT, INSTRUCTOR |
| reason_code | varchar(40) | NOT NULL | 환불 사유 코드 |
| reason_text | text | NULL | 환불 사유 상세 |
| refundable_amount | integer | NOT NULL | 환불 가능 금액 |
| policy_reason | text | NOT NULL | 판정 근거 |
| status | varchar(20) | NOT NULL | ACCEPTED, REJECTED, COMPLETED |
| requested_at | timestamptz | NOT NULL | 요청 시각 |
| completed_at | timestamptz | NULL | 완료 시각 |
| created_at | timestamptz | NOT NULL | 생성 시각 |
| updated_at | timestamptz | NOT NULL | 수정 시각 |

### 3.5 student_profile

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| student_id | varchar(40) | PK | 수강생 ID |
| name | varchar(80) | NOT NULL | 이름 |
| email | varchar(255) | UNIQUE | 이메일 |
| phone | varchar(30) | NULL | 휴대폰 번호 |
| total_enrollments | integer | NOT NULL | 누적 신청 수 |
| completed_courses | integer | NOT NULL | 수료 강좌 수 |
| segments | jsonb | NOT NULL | 세그먼트 목록 |
| last_enrolled_at | timestamptz | NULL | 마지막 신청 시각 |
| created_at | timestamptz | NOT NULL | 생성 시각 |
| updated_at | timestamptz | NOT NULL | 수정 시각 |

### 3.6 outbox

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| outbox_id | varchar(40) | PK | Outbox ID |
| event_type | varchar(80) | NOT NULL | 이벤트 타입 |
| aggregate_id | varchar(80) | NOT NULL | Aggregate ID |
| payload_json | jsonb | NOT NULL | 이벤트 Payload |
| status | varchar(20) | NOT NULL | READY, PUBLISHED, FAILED |
| retry_count | integer | NOT NULL | 재시도 횟수 |
| correlation_id | varchar(80) | NOT NULL | 추적 ID |
| created_at | timestamptz | NOT NULL | 생성 시각 |
| published_at | timestamptz | NULL | 발행 시각 |

## 4. 인덱스 전략

| 인덱스 | 대상 | 목적 |
|--------|------|------|
| idx_enrollment_course_status | enrollment(course_id, status) | 강좌별 신청·대기·확정 조회 |
| idx_enrollment_student | enrollment(student_id) | 수강생 이력 조회 |
| idx_payment_match_course_status | payment_match(enrollment_id, status) | 매칭 후보 조회 |
| idx_transaction_inbox_processed | transaction_inbox(processed, received_at) | 미처리 웹훅 처리 |
| idx_refund_enrollment | refund(enrollment_id) | 신청별 환불 조회 |
| idx_outbox_status | outbox(status, created_at) | 이벤트 발행 배치 |

## 5. 캐시 설계

| 캐시 키 | Redis DB | TTL | 설명 |
|---------|:--------:|-----|------|
| `cockpit:enrollment:{courseId}` | 1 | 30초 | 신청 요약 |
| `cockpit:payment-match:{courseId}` | 1 | 10초 | 입금 매칭 큐 |
| `cockpit:confirmed:{courseId}` | 1 | 30초 | 확정 카운트 |
| `idempotency:transaction:{providerTransactionId}` | 1 | 24시간 | 거래내역 중복 차단 |

## 6. 데이터 독립성

- `course_id`, `instructor_id`는 `edumng-svc` 소유 데이터의 식별자만 저장
- `ai-svc` 응답은 `payment_match.reason`, `payment_match.reason_source`에 결과만 저장
- 외부 서비스 상태 변경은 이벤트 또는 REST API로만 반영
