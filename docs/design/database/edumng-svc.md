# edumng-svc 데이터 설계서

## 데이터설계 요약

| 항목 | 내용 |
|------|------|
| 서비스 | edumng-svc |
| DBMS | PostgreSQL 15 |
| 스키마 | edumng_svc |
| 소유 데이터 | 강사, 강좌, 회차, Zoom 미팅, 출결, 수료, 구독, 알림, Saga |
| 캐시 영역 | Redis DB 2 |
| 설계 기준 | `docs/design/class/edumng-svc.puml`의 Layered Entity 정의 |

## 1. 설계 원칙

- MVP 운영 복잡도를 낮추기 위해 edumng-svc 내부 모듈 데이터를 하나의 서비스 DB에 보관
- `enroll-svc` 신청·입금 데이터로 FK 생성 금지
- `student_id`, `enrollment_id`는 외부 식별자로만 저장
- 외부 API 상태는 원본 응답 전체가 아니라 운영에 필요한 최소 상태만 저장
- 알림, PDF, 디스코드 등 비동기 처리 상태는 Saga와 콕핏 카드에 연결

## 2. 테이블 목록

| 테이블 | 매핑 클래스 | 설명 |
|--------|-------------|------|
| `instructor` | InstructorEntity | 강사 계정과 온보딩 상태 |
| `course` | CourseEntity | 강좌 메타, 공개 URL, 상태 |
| `course_session` | CourseSessionEntity | 강좌 회차 일정 |
| `live_meeting` | LiveMeetingEntity | Zoom 미팅과 입장 링크 |
| `attendance_record` | AttendanceRecordEntity | Zoom 출결 집계 |
| `completion_result` | CompletionResultEntity | 수료 산정 결과 |
| `subscription` | SubscriptionEntity | 구독 플랜과 결제 상태 |
| `notification_request` | NotificationRequestEntity | 다채널 알림 요청 상태 |
| `saga_instance` | SagaInstanceEntity | 환불·권한 회수 Saga 상태 |

## 3. 주요 테이블 상세

### 3.1 instructor

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| instructor_id | varchar(40) | PK | 강사 ID |
| email | varchar(255) | UNIQUE | 이메일 |
| instructor_name | varchar(80) | NOT NULL | 강사명 |
| business_no | varchar(20) | NOT NULL | 사업자번호 |
| tax_type | varchar(20) | NOT NULL | 과세 유형 |
| industry_code | varchar(20) | NULL | 업종 코드 |
| onboarding_status | varchar(20) | NOT NULL | 온보딩 상태 |
| bank_credential | jsonb | NOT NULL | 마스킹 계좌·연결 방식 |
| terms_profile | jsonb | NOT NULL | 약관·환불·Early Bird 기본값 |
| instructor_profiles | jsonb | NOT NULL | 다중 강사 프로필 |

### 3.2 course / course_session

| 테이블 | 핵심 컬럼 | 설명 |
|--------|-----------|------|
| course | course_id, instructor_id, title, capacity, price, public_url, status, ai_copy_request_id | 강좌 단위 운영 정보 |
| course_session | session_id, course_id, session_no, starts_at, ends_at, topic | 회차별 일정 |

### 3.3 live_meeting / attendance_record / completion_result

| 테이블 | 핵심 컬럼 | 설명 |
|--------|-----------|------|
| live_meeting | meeting_id, course_id, session_id, zoom_meeting_no, join_url, invite_status | Zoom 미팅·초대 상태 |
| attendance_record | attendance_id, course_id, session_id, student_id, joined_at, left_at, minutes | Zoom 출결 집계 |
| completion_result | completion_id, course_id, student_id, status, attendance_rate, certificate_job_id | 수료 산정·수료증 발급 상태 |

### 3.4 subscription / notification_request / saga_instance

| 테이블 | 핵심 컬럼 | 설명 |
|--------|-----------|------|
| subscription | subscription_id, instructor_id, plan, status, next_billing_at, usage_snapshot | 플랜·한도 판단 |
| notification_request | request_id, instructor_id, template_key, channels, recipients, status | 알림 발송 상태 |
| saga_instance | saga_id, saga_type, status, current_step, steps, retry_count | 보상 흐름 상태 |

## 4. 인덱스 전략

| 인덱스 | 대상 | 목적 |
|--------|------|------|
| idx_course_instructor_status | course(instructor_id, status) | 강사별 강좌 목록 |
| idx_course_session_course | course_session(course_id, session_no) | 강좌 회차 조회 |
| idx_live_meeting_course | live_meeting(course_id, session_id) | 회차별 Zoom 링크 조회 |
| idx_attendance_course_student | attendance_record(course_id, student_id) | 수강생 출결 합산 |
| idx_completion_course_status | completion_result(course_id, status) | 수료 진행률 조회 |
| idx_notification_status | notification_request(status, created_at) | 발송 워커 처리 |
| idx_saga_status | saga_instance(status, updated_at) | 실패 Saga 재시도 |

## 5. 캐시 설계

| 캐시 키 | Redis DB | TTL | 설명 |
|---------|:--------:|-----|------|
| `cockpit:live:{courseId}` | 2 | 60초 | 라이브·출결 요약 |
| `cockpit:completion:{courseId}` | 2 | 60초 | 수료 진행률 |
| `subscription:usage:{instructorId}` | 2 | 300초 | 구독 사용량 |
| `notification:delivery:{courseId}` | 2 | 60초 | 알림 도달률 |
| `saga:status:{sagaId}` | 2 | 300초 | Saga 상태 빠른 조회 |

## 6. 데이터 독립성

- `enrollment_id`, `student_id`는 `enroll-svc` 식별자이며 FK 없음
- 콕핏에서 필요한 신청·입금 요약은 `enroll-svc` API 호출 또는 캐시 값 사용
- AI 결과 원문은 `ai-svc`가 소유하고, edumng-svc에는 `ai_copy_request_id`와 상태만 저장
