-- deploy-compose 전용: 엔티티 @Table(schema=...)용 스키마 생성 (main 코드에 생성 절차 없음)
\connect enroll_svc
CREATE SCHEMA IF NOT EXISTS enroll_svc;
\connect edumng_svc
CREATE SCHEMA IF NOT EXISTS edumng_svc;
