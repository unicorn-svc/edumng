-- edumng-svc 테스트 시드 데이터
-- 멱등성 보장: TRUNCATE → INSERT 순서

-- ────────────────────────────────────────────
-- instructor (테스트 강사)
-- BCrypt('testpass123') = $2a$10$WzAMUPvfbxgo.HgdvB6lQ.d/fCVxvBwYSz6WC1OAgpIMocUKM1.U6
-- ────────────────────────────────────────────
TRUNCATE edumng_svc.subscription CASCADE;
TRUNCATE edumng_svc.saga_instance CASCADE;
TRUNCATE edumng_svc.notification_request CASCADE;
TRUNCATE edumng_svc.live_meeting CASCADE;
TRUNCATE edumng_svc.attendance_record CASCADE;
TRUNCATE edumng_svc.completion_result CASCADE;
TRUNCATE edumng_svc.course_session CASCADE;
TRUNCATE edumng_svc.course CASCADE;
TRUNCATE edumng_svc.instructor CASCADE;

INSERT INTO edumng_svc.instructor (
    instructor_id,
    email,
    instructor_name,
    business_no,
    tax_type,
    industry_code,
    onboarding_status,
    password_hash,
    bank_credential,
    terms_profile,
    instructor_profiles,
    zoom_oauth_connected,
    discord_bot_connected,
    created_at,
    updated_at
) VALUES (
    'test-instructor-01',
    'test@example.com',
    '테스트강사',
    '000-00-00000',
    'GENERAL',
    'IT',
    'COMPLETED',
    '$2a$10$WzAMUPvfbxgo.HgdvB6lQ.d/fCVxvBwYSz6WC1OAgpIMocUKM1.U6',
    '{"connectionType":"SCRAPING","bankName":"국민은행","accountNoMasked":"123456-78-****","accountHolder":"테스트강사"}',
    '{"ecommerceBusinessNo":"000-00-00000","refundPolicyVersion":"v1.0","earlyBirdRatio":0.7}',
    '[{"profileId":"prof-01","displayName":"테스트강사","careerSummary":"AI/데이터 분야 10년 경력","certifications":["정보처리기사"]}]',
    true,
    true,
    NOW(),
    NOW()
);

-- ────────────────────────────────────────────
-- course (테스트 강좌)
-- ────────────────────────────────────────────
INSERT INTO edumng_svc.course (
    course_id,
    instructor_id,
    title,
    capacity,
    price,
    public_url,
    status,
    completion_policy,
    ai_copy_request_id,
    created_at,
    updated_at
) VALUES (
    'test-course-01',
    'test-instructor-01',
    'AI 업무자동화 기초 1기',
    30,
    79000,
    'http://localhost:8081/courses/test-course-01',
    'DRAFT',
    '{"minAttendanceRate":0.75,"totalSessions":4}',
    NULL,
    NOW(),
    NOW()
);

-- ────────────────────────────────────────────
-- course_session (테스트 회차)
-- ────────────────────────────────────────────
INSERT INTO edumng_svc.course_session (
    session_id,
    course_id,
    session_no,
    starts_at,
    ends_at,
    topic,
    created_at,
    updated_at
) VALUES
    ('test-session-01', 'test-course-01', 1, NOW() + INTERVAL '7 days', NOW() + INTERVAL '7 days 2 hours', 'AI 기초 및 도구 소개', NOW(), NOW()),
    ('test-session-02', 'test-course-01', 2, NOW() + INTERVAL '14 days', NOW() + INTERVAL '14 days 2 hours', 'Zapier/Make 자동화 실습', NOW(), NOW());
