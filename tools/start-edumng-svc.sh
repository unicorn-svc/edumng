#!/usr/bin/env bash
set -a
SERVER_PORT=8082
SPRING_PROFILES_ACTIVE=local
DB_KIND=postgresql
DB_HOST=localhost
DB_PORT=5432
DB_USER=edumng
DB_PASSWORD='P@ssw0rd$'
DDL_AUTO=update
SHOW_SQL=true
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_DATABASE=2
KAFKA_BOOTSTRAP_SERVERS=localhost:9094
MQ_TOPIC_COURSE_PUBLISHED=edumng.course.published.v1
MQ_TOPIC_ZOOM_INVITE_ISSUED=edumng.live.zoom-invite-issued.v1
MQ_TOPIC_ATTENDANCE_CALCULATED=edumng.attendance.calculated.v1
MQ_TOPIC_COMPLETION_CONFIRMED=edumng.completion.confirmed.v1
MQ_TOPIC_NOTIFICATION_FAILED=edumng.notification.failed.v1
MQ_TOPIC_SAGA_FAILED=edumng.saga.failed.v1
MQ_TOPIC_ENROLLMENT_SUBMITTED=enrollment.enrollment.submitted.v1
MQ_TOPIC_PAYMENT_MATCHED=enrollment.payment.matched.v1
MQ_TOPIC_PAYMENT_CONFIRMED=enrollment.payment.confirmed.v1
MQ_TOPIC_REFUND_REQUESTED=enrollment.refund.requested.v1
MQ_TOPIC_AI_CARD_ENRICHED=ai.card.enriched.v1
MQ_TOPIC_AI_COURSE_COPY_GENERATED=ai.course-copy.generated.v1
MQ_TOPIC_AI_USAGE_RECORDED=ai.usage.recorded.v1
JWT_SECRET=change-me-in-production
JWT_ACCESS_TOKEN_VALIDITY=1800
JWT_REFRESH_TOKEN_VALIDITY=86400
CORS_ALLOWED_ORIGINS=http://localhost:3000,http://localhost:3010
ENROLL_SVC_URL=http://localhost:8085
AI_SVC_URL=http://localhost:8000
WEBHOOK_SIGNATURE_SECRET_ZOOM=change-me-in-production
LOG_LEVEL_ROOT=INFO
LOG_LEVEL_APP=DEBUG
LOG_LEVEL_WEB=INFO
LOG_LEVEL_SQL=INFO
LOG_LEVEL_SQL_TYPE=INFO
LOG_FILE_PATH=logs/edumng-svc.log
set +a
exec ./gradlew :edumng-svc:bootRun
