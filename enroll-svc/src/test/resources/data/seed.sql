-- enroll-svc 테스트 시드 데이터
-- 멱등성 보장: TRUNCATE → INSERT 순서

-- ────────────────────────────────────────────
-- 의존성 순서로 TRUNCATE
-- ────────────────────────────────────────────
TRUNCATE enroll_svc.payment_match CASCADE;
TRUNCATE enroll_svc.refund CASCADE;
TRUNCATE enroll_svc.outbox CASCADE;
TRUNCATE enroll_svc.transaction_inbox CASCADE;
TRUNCATE enroll_svc.enrollment CASCADE;
TRUNCATE enroll_svc.student_profile CASCADE;

-- ────────────────────────────────────────────
-- student_profile (테스트 수강생)
-- ────────────────────────────────────────────
INSERT INTO enroll_svc.student_profile (
    student_id,
    name,
    email,
    phone,
    total_enrollments,
    completed_courses,
    segments,
    last_enrolled_at,
    created_at,
    updated_at
) VALUES (
    'test-student-01',
    '테스트수강생',
    'student@example.com',
    '010-1234-5678',
    1,
    0,
    '["JUNIOR_DEV"]',
    NOW(),
    NOW(),
    NOW()
);

-- ────────────────────────────────────────────
-- enrollment (테스트 수강신청)
-- ────────────────────────────────────────────
INSERT INTO enroll_svc.enrollment (
    enrollment_id,
    course_id,
    student_id,
    student_name,
    student_email,
    phone,
    depositor_name,
    amount,
    status,
    agreements,
    reserved_at,
    confirmed_at,
    canceled_at,
    created_at,
    updated_at
) VALUES (
    'test-enrollment-01',
    'test-course-01',
    'test-student-01',
    '테스트수강생',
    'student@example.com',
    '010-1234-5678',
    '테스트수강생',
    79000,
    'RESERVED',
    '{"privacyRequired":true,"refundPolicy":true,"liveRecording":true,"marketing":false}',
    NOW(),
    NULL,
    NULL,
    NOW(),
    NOW()
);

-- ────────────────────────────────────────────
-- transaction_inbox (테스트 거래내역)
-- ────────────────────────────────────────────
INSERT INTO enroll_svc.transaction_inbox (
    inbox_id,
    provider_transaction_id,
    bank_code,
    account_no_masked,
    depositor_name,
    amount,
    memo,
    payload_json,
    processed,
    processed_at,
    received_at,
    signature_valid,
    transacted_at
) VALUES (
    'test-inbox-01',
    'TXN-TEST-001',
    'KB',
    '123456-78-****',
    '테스트수강생',
    79000,
    'AI업무자동화기초',
    '{"providerTransactionId":"TXN-TEST-001","bankCode":"KB","accountNoMasked":"123456-78-****","depositorName":"테스트수강생","amount":79000}',
    false,
    NULL,
    NOW(),
    true,
    NOW()
);

-- ────────────────────────────────────────────
-- payment_match (테스트 입금 매칭)
-- ────────────────────────────────────────────
INSERT INTO enroll_svc.payment_match (
    match_id,
    transaction_id,
    enrollment_id,
    depositor_name,
    amount,
    confidence,
    reason,
    reason_source,
    status,
    confirmed_at,
    confirmed_by,
    created_at,
    updated_at
) VALUES (
    'test-match-01',
    'TXN-TEST-001',
    'test-enrollment-01',
    '테스트수강생',
    79000,
    0.9500,
    '입금자명(테스트수강생)과 신청자명이 일치하며 금액(79000원)이 정확히 일치합니다.',
    'RULE',
    'MATCHED',
    NULL,
    NULL,
    NOW(),
    NOW()
);
