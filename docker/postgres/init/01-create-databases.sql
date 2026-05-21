-- 서비스별 database 생성 (edumng 프로젝트)
-- database명은 서비스명과 동일 (_db 접미사 없음)
-- 테이블은 생성하지 않음 — JPA ddl-auto 또는 Flyway/Liquibase로 자동 생성
CREATE DATABASE enroll_svc;
CREATE DATABASE edumng_svc;
CREATE DATABASE ai_svc;

GRANT ALL PRIVILEGES ON DATABASE enroll_svc TO edumng;
GRANT ALL PRIVILEGES ON DATABASE edumng_svc TO edumng;
GRANT ALL PRIVILEGES ON DATABASE ai_svc TO edumng;
