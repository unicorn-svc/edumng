# enroll-svc DB 스키마

```sql
CREATE SCHEMA IF NOT EXISTS enroll_svc;
SET search_path TO enroll_svc;

CREATE TABLE enrollment (
    enrollment_id      VARCHAR(40) PRIMARY KEY,
    course_id          VARCHAR(40) NOT NULL,
    student_id         VARCHAR(40) NOT NULL,
    student_name       VARCHAR(80) NOT NULL,
    student_email      VARCHAR(255) NOT NULL,
    phone              VARCHAR(30),
    depositor_name     VARCHAR(80) NOT NULL,
    amount             INTEGER NOT NULL CHECK (amount >= 0),
    status             VARCHAR(20) NOT NULL CHECK (status IN ('RESERVED', 'WAITLISTED', 'CONFIRMED', 'CANCELED')),
    agreements         JSONB NOT NULL DEFAULT '{}'::jsonb,
    reserved_at        TIMESTAMPTZ NOT NULL,
    confirmed_at       TIMESTAMPTZ,
    canceled_at        TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE payment_match (
    match_id           VARCHAR(40) PRIMARY KEY,
    enrollment_id      VARCHAR(40) NOT NULL REFERENCES enrollment(enrollment_id),
    transaction_id     VARCHAR(80) NOT NULL,
    depositor_name     VARCHAR(80) NOT NULL,
    amount             INTEGER NOT NULL CHECK (amount >= 0),
    confidence         NUMERIC(5,4) NOT NULL CHECK (confidence >= 0 AND confidence <= 1),
    reason             TEXT,
    reason_source      VARCHAR(20) NOT NULL CHECK (reason_source IN ('RULE', 'LLM', 'CACHE')),
    status             VARCHAR(20) NOT NULL CHECK (status IN ('MATCHED', 'CONFLICT', 'CONFIRMED')),
    confirmed_by       VARCHAR(40),
    confirmed_at       TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE transaction_inbox (
    inbox_id                    VARCHAR(40) PRIMARY KEY,
    provider_transaction_id     VARCHAR(80) NOT NULL UNIQUE,
    bank_code                   VARCHAR(30) NOT NULL,
    account_no_masked           VARCHAR(80) NOT NULL,
    depositor_name              VARCHAR(80) NOT NULL,
    amount                      INTEGER NOT NULL CHECK (amount >= 0),
    memo                        VARCHAR(255),
    transacted_at               TIMESTAMPTZ NOT NULL,
    signature_valid             BOOLEAN NOT NULL DEFAULT FALSE,
    processed                   BOOLEAN NOT NULL DEFAULT FALSE,
    payload_json                JSONB NOT NULL,
    received_at                 TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at                TIMESTAMPTZ
);

CREATE TABLE refund (
    refund_id          VARCHAR(40) PRIMARY KEY,
    enrollment_id      VARCHAR(40) NOT NULL REFERENCES enrollment(enrollment_id),
    requester_type     VARCHAR(20) NOT NULL CHECK (requester_type IN ('STUDENT', 'INSTRUCTOR')),
    reason_code        VARCHAR(40) NOT NULL,
    reason_text        TEXT,
    refundable_amount  INTEGER NOT NULL CHECK (refundable_amount >= 0),
    policy_reason      TEXT NOT NULL,
    status             VARCHAR(20) NOT NULL CHECK (status IN ('ACCEPTED', 'REJECTED', 'COMPLETED')),
    requested_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at       TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE student_profile (
    student_id          VARCHAR(40) PRIMARY KEY,
    name                VARCHAR(80) NOT NULL,
    email               VARCHAR(255) NOT NULL UNIQUE,
    phone               VARCHAR(30),
    total_enrollments   INTEGER NOT NULL DEFAULT 0 CHECK (total_enrollments >= 0),
    completed_courses   INTEGER NOT NULL DEFAULT 0 CHECK (completed_courses >= 0),
    segments            JSONB NOT NULL DEFAULT '[]'::jsonb,
    last_enrolled_at    TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE outbox (
    outbox_id       VARCHAR(40) PRIMARY KEY,
    event_type      VARCHAR(80) NOT NULL,
    aggregate_id    VARCHAR(80) NOT NULL,
    payload_json    JSONB NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'READY' CHECK (status IN ('READY', 'PUBLISHED', 'FAILED')),
    retry_count     INTEGER NOT NULL DEFAULT 0 CHECK (retry_count >= 0),
    correlation_id  VARCHAR(80) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at    TIMESTAMPTZ
);

CREATE INDEX idx_enrollment_course_status ON enrollment(course_id, status);
CREATE INDEX idx_enrollment_student ON enrollment(student_id);
CREATE INDEX idx_payment_match_enrollment_status ON payment_match(enrollment_id, status);
CREATE INDEX idx_payment_match_transaction ON payment_match(transaction_id);
CREATE INDEX idx_transaction_inbox_processed ON transaction_inbox(processed, received_at);
CREATE INDEX idx_refund_enrollment ON refund(enrollment_id);
CREATE INDEX idx_outbox_status ON outbox(status, created_at);
```
