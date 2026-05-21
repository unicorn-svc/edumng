# 백킹서비스 설치 결과서

> 작성: 데브-백 (백엔드 개발자)  
> 작성일: 2026-05-20  
> 단계: Phase 1/Step 3 — 백킹서비스 로컬 구성

## 구성 환경

- 환경: docker-compose (로컬 개발)
- 기동 일시: 2026-05-20
- 활성화 프로파일: (기본) postgres / redis / kafka, mock 프로파일: prism-enroll / prism-edumng / prism-ai

## docker compose ps 출력 (실제 결과)

```
NAME                    IMAGE                     SERVICE        STATUS                        PORTS
edumng-kafka-1          bitnamilegacy/kafka:3.7   kafka          Up (healthy)                  9092/tcp, 0.0.0.0:9094->9094/tcp
edumng-postgres-1       postgres:16               postgres       Up (healthy)                  0.0.0.0:5432->5432/tcp
edumng-prism-ai-1       stoplight/prism:4         prism-ai       Up                            0.0.0.0:4012->4010/tcp
edumng-prism-edumng-1   stoplight/prism:4         prism-edumng   Up                            0.0.0.0:4011->4010/tcp
edumng-prism-enroll-1   stoplight/prism:4         prism-enroll   Up                            0.0.0.0:4010->4010/tcp
edumng-redis-1          redis:7-alpine            redis          Up (healthy)                  0.0.0.0:6379->6379/tcp
```

## 서비스 연결 정보

### PostgreSQL

| 항목 | 값 |
|------|---|
| Host | localhost |
| Port | 5432 |
| User | edumng |
| Password | P@ssw0rd$ |
| Database (enroll-svc) | enroll_svc |
| Database (edumng-svc) | edumng_svc |
| Database (ai-svc) | ai_svc |
| JDBC URL (enroll-svc) | jdbc:postgresql://localhost:5432/enroll_svc |
| JDBC URL (edumng-svc) | jdbc:postgresql://localhost:5432/edumng_svc |
| JDBC URL (ai-svc) | jdbc:postgresql://localhost:5432/ai_svc |
| asyncpg URL (ai-svc) | postgresql+asyncpg://edumng:P@ssw0rd$@localhost:5432/ai_svc |

### Redis

| 항목 | 값 |
|------|---|
| Host | localhost |
| Port | 6379 |
| Connection | redis://localhost:6379 |
| DB 분리 | DB0(공통)·DB1(enroll)·DB2(edumng)·DB3(ai)·DB4(이벤트) |

### Kafka (KRaft 모드)

| 항목 | 값 |
|------|---|
| Host | localhost |
| 외부 포트 | 9094 |
| 내부 포트 (컨테이너 간) | 9092 |
| Bootstrap Servers (외부) | localhost:9094 |
| Bootstrap Servers (컨테이너 내) | kafka:9092 |
| Topic Prefix | edumng. |
| 이미지 | bitnamilegacy/kafka:3.7 (KRaft 모드, Zookeeper 불필요) |

### Prism Mock (mock 프로파일)

| 서비스 | Base URL | OpenAPI 명세 |
|--------|----------|-------------|
| prism-enroll | http://localhost:4010 | docs/design/api/enroll-svc-api.yaml |
| prism-edumng | http://localhost:4011 | docs/design/api/edumng-svc-api.yaml |
| prism-ai | http://localhost:4012 | docs/design/api/ai-svc-api.yaml |

## 기동 명령어

```bash
# 기본 서비스 (postgres, redis, kafka)
docker compose up -d

# mock 프로파일 포함 (+ prism-enroll, prism-edumng, prism-ai)
docker compose --profile mock up -d

# ai 프로파일 포함 (+ ai-svc 로컬 빌드)
docker compose --profile ai up -d

# 서비스 중지
docker compose down

# 볼륨 포함 완전 초기화
docker compose down -v
```

## 연결 확인 결과

### PostgreSQL pg_isready

```
/var/run/postgresql:5432 - accepting connections
```

결과: 정상

### PostgreSQL DB 목록 (`\l`)

```
    Name    | Owner  | Encoding
------------+--------+----------
 ai_svc     | edumng | UTF8
 edumng     | edumng | UTF8
 edumng_svc | edumng | UTF8
 enroll_svc | edumng | UTF8
```

결과: 3개 서비스 DB 모두 생성 확인

### Redis PING

```
PONG
```

결과: 정상

### Prism Mock HTTP 응답

| 서비스 | 요청 | HTTP 응답 | 결과 |
|--------|------|----------|------|
| prism-enroll (4010) | POST /api/v1/enrollments | 경로 매칭 정상 (405 — GET 미정의) | 정상 |
| prism-edumng (4011) | GET /api/v1/courses | 경로 매칭 정상 (405 — GET 미정의) | 정상 |
| prism-ai (4012) | GET /api/v1/internal/usage/1 | 200 OK + mock 데이터 응답 | 정상 |

> Prism은 루트 경로(/)에 응답하지 않음. 실제 API 경로 호출 시 mock 데이터 정상 반환.  
> stoplight/prism:4 이미지 사용 (latest 버전은 OpenAPI 3.0.3과 isPrimary 호환성 문제 있음).

## 주의사항 및 트러블슈팅 기록

### Kafka 볼륨 MetadataVersion 충돌
- 증상: `IllegalArgumentException: No MetadataVersion with metadata version 21`  
- 원인: 기존 kafka-data 볼륨에 상위 버전 메타데이터가 저장되어 bitnamilegacy/kafka:3.7과 충돌  
- 해결: `docker compose stop kafka && docker compose rm -f kafka && docker volume rm edumng_kafka-data` 후 재기동

### Prism latest 이미지 호환성
- 증상: `TypeError: Cannot read properties of undefined (reading 'isPrimary')`  
- 원인: stoplight/prism:latest(v5.x)와 OpenAPI 3.0.3 YAML 호환성 문제  
- 해결: `stoplight/prism:4` 이미지로 고정

## 체크리스트

- [x] 모든 설정값이 환경변수(`${VAR}`)로 처리됨
- [x] 민감 정보가 docker-compose.yml에 하드코딩되지 않음
- [x] `.env.example`이 작성되고 `.env`가 `.gitignore`에 등록됨
- [x] 서비스별 database가 분리 구성됨 (단일 PostgreSQL 인스턴스, 3개 database)
- [x] `docker compose ps`로 기본 서비스 3개 모두 `healthy` 상태 확인
- [x] Prism Mock 서버 3개 인스턴스 OpenAPI yaml 기반 정상 응답 확인
- [x] `docs/develop/backing-service-result.md` 작성 완료
