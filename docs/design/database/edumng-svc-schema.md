# edumng-svc DB 스키마

```sql
CREATE SCHEMA IF NOT EXISTS edumng_svc;
SET search_path TO edumng_svc;

CREATE TABLE instructor (
    instructor_id        VARCHAR(40) PRIMARY KEY,
    email                VARCHAR(255) NOT NULL UNIQUE,
    instructor_name      VARCHAR(80) NOT NULL,
    business_no          VARCHAR(20) NOT NULL,
    tax_type             VARCHAR(20) NOT NULL CHECK (tax_type IN ('GENERAL', 'SIMPLIFIED', 'TAX_EXEMPT')),
    industry_code        VARCHAR(20),
    onboarding_status    VARCHAR(20) NOT NULL CHECK (onboarding_status IN ('NEEDS_ACTION', 'COMPLETED')),
    bank_credential      JSONB NOT NULL DEFAULT '{}'::jsonb,
    terms_profile        JSONB NOT NULL DEFAULT '{}'::jsonb,
    instructor_profiles  JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE course (
    course_id             VARCHAR(40) PRIMARY KEY,
    instructor_id         VARCHAR(40) NOT NULL REFERENCES instructor(instructor_id),
    title                 VARCHAR(200) NOT NULL,
    capacity              INTEGER NOT NULL CHECK (capacity > 0),
    price                 INTEGER NOT NULL CHECK (price >= 0),
    public_url            VARCHAR(500),
    status                VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED', 'ARCHIVED')),
    completion_policy     JSONB NOT NULL DEFAULT '{}'::jsonb,
    ai_copy_request_id    VARCHAR(80),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE course_session (
    session_id    VARCHAR(40) PRIMARY KEY,
    course_id     VARCHAR(40) NOT NULL REFERENCES course(course_id) ON DELETE CASCADE,
    session_no    INTEGER NOT NULL CHECK (session_no > 0),
    starts_at     TIMESTAMPTZ NOT NULL,
    ends_at       TIMESTAMPTZ NOT NULL,
    topic         VARCHAR(200),
    CONSTRAINT chk_course_session_time CHECK (ends_at > starts_at),
    CONSTRAINT uq_course_session_no UNIQUE (course_id, session_no)
);

CREATE TABLE live_meeting (
    meeting_id        VARCHAR(40) PRIMARY KEY,
    course_id         VARCHAR(40) NOT NULL REFERENCES course(course_id) ON DELETE CASCADE,
    session_id        VARCHAR(40) NOT NULL REFERENCES course_session(session_id) ON DELETE CASCADE,
    zoom_meeting_no   VARCHAR(80) NOT NULL,
    join_url          VARCHAR(500) NOT NULL,
    invite_status     VARCHAR(20) NOT NULL CHECK (invite_status IN ('READY', 'ISSUED', 'FAILED', 'REVOKED')),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_live_meeting_session UNIQUE (session_id)
);

CREATE TABLE attendance_record (
    attendance_id   VARCHAR(40) PRIMARY KEY,
    course_id       VARCHAR(40) NOT NULL REFERENCES course(course_id) ON DELETE CASCADE,
    session_id      VARCHAR(40) NOT NULL REFERENCES course_session(session_id) ON DELETE CASCADE,
    student_id      VARCHAR(40) NOT NULL,
    joined_at       TIMESTAMPTZ NOT NULL,
    left_at         TIMESTAMPTZ,
    minutes         INTEGER NOT NULL DEFAULT 0 CHECK (minutes >= 0),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE completion_result (
    completion_id       VARCHAR(40) PRIMARY KEY,
    course_id           VARCHAR(40) NOT NULL REFERENCES course(course_id) ON DELETE CASCADE,
    student_id          VARCHAR(40) NOT NULL,
    status              VARCHAR(20) NOT NULL CHECK (status IN ('COMPLETED', 'BORDERLINE', 'NOT_COMPLETED')),
    attendance_rate     NUMERIC(5,4) NOT NULL CHECK (attendance_rate >= 0 AND attendance_rate <= 1),
    certificate_job_id  VARCHAR(80),
    calculated_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_completion_course_student UNIQUE (course_id, student_id)
);

CREATE TABLE subscription (
    subscription_id   VARCHAR(40) PRIMARY KEY,
    instructor_id     VARCHAR(40) NOT NULL REFERENCES instructor(instructor_id),
    plan              VARCHAR(20) NOT NULL CHECK (plan IN ('FREE', 'BASIC', 'PRO')),
    status            VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE', 'GRACE', 'EXPIRED', 'CANCELED')),
    next_billing_at   TIMESTAMPTZ,
    usage_snapshot    JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE notification_request (
    request_id      VARCHAR(40) PRIMARY KEY,
    instructor_id   VARCHAR(40) NOT NULL REFERENCES instructor(instructor_id),
    template_key    VARCHAR(80) NOT NULL,
    channels        JSONB NOT NULL DEFAULT '[]'::jsonb,
    recipients      JSONB NOT NULL DEFAULT '[]'::jsonb,
    status          VARCHAR(20) NOT NULL CHECK (status IN ('QUEUED', 'SENT', 'FAILED', 'BLOCKED')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE saga_instance (
    saga_id       VARCHAR(40) PRIMARY KEY,
    saga_type     VARCHAR(40) NOT NULL,
    status        VARCHAR(20) NOT NULL CHECK (status IN ('RUNNING', 'COMPLETED', 'FAILED')),
    current_step  VARCHAR(80),
    steps         JSONB NOT NULL DEFAULT '[]'::jsonb,
    retry_count   INTEGER NOT NULL DEFAULT 0 CHECK (retry_count >= 0),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_course_instructor_status ON course(instructor_id, status);
CREATE INDEX idx_course_session_course ON course_session(course_id, session_no);
CREATE INDEX idx_live_meeting_course ON live_meeting(course_id, session_id);
CREATE INDEX idx_attendance_course_student ON attendance_record(course_id, student_id);
CREATE INDEX idx_completion_course_status ON completion_result(course_id, status);
CREATE INDEX idx_subscription_instructor ON subscription(instructor_id, status);
CREATE INDEX idx_notification_status ON notification_request(status, created_at);
CREATE INDEX idx_saga_status ON saga_instance(status, updated_at);
```
