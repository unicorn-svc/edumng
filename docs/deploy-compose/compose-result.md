# Compose 배포 결과서

## 구성 환경
- VM: trekking (13.124.48.44), Ubuntu 26.04, 8 vCPU / 31GB  
- 접속 주소: http://13.124.48.44 (HTTP, 게이트웨이 80 포트)  
- BACKEND_STACK: JAVA (AI 서비스는 Python/FastAPI)  
- Docker 29.10.1, Docker Compose v5.8.1

## 서비스 목록

| 서비스 | 유형 | 이미지 | 상태 | 비고 |
|--------|------|--------|------|------|
| postgres | 백킹 | postgres:16 | healthy | DB 3개 + 스키마 초기화 |
| redis | 백킹 | redis:7-alpine | healthy | |
| kafka | 백킹 | bitnamilegacy/kafka:3.7 | healthy | 내부 리스너만 사용 |
| minio | 백킹 | bitnamilegacy/minio | healthy | minio/minio 배포 중단으로 교체 |
| enroll-svc | 백엔드 | edumng/enroll-svc:local | healthy | 8080 |
| edumng-svc | 백엔드 | edumng/edumng-svc:local | healthy | 8081 |
| ai-svc | AI | edumng/ai-svc:local | healthy | 8000, LLM 키 미설정(degraded) |
| frontend | 프론트엔드 | edumng/frontend:local | healthy | Next.js `next start` 8080 |
| gateway | 웹서버 | nginx:stable-alpine | Up | 80 공개 (유일한 외부 포트) |

## 라우팅

| 경로 | 대상 |
|------|------|
| `/runtime-env.js` | 게이트웨이 직접 제공 (`runtime/runtime-env.js`) |
| `/enroll/...` | enroll-svc (prefix 제거 후 전달) |
| `/edumng/...` | edumng-svc |
| `/ai/...` | ai-svc (버퍼링 해제, 300초 타임아웃) |
| `/{prefix}/actuator`, `/docs` 등 | 404 (외부 차단) |
| `/` | frontend |

## 검증 결과
- 프론트엔드 `/`, `/login`: 200  
- `runtime-env.js`: 서비스 HOST 3개 모두 `http://13.124.48.44/{prefix}`  
- `POST /edumng/api/v1/auth/login` (미등록 계정): 401 — 게이트웨이 → 백엔드 → DB 경로 정상  
- 인증 필요 API `/edumng/api/v1/courses`: 403 (토큰 없음)  
- actuator·문서 경로 외부 요청: 404  
- 5432·6379·8080·8000·9092·9000 외부 접속: 차단  
- 백엔드 DDL 오류: 0건

## 배포 중 조치 사항

| 문제 | 조치 |
|------|------|
| VM에 Java 24 JDK 패키지 없음 | JAR를 `jar-builder` 컨테이너(Corretto 24)에서 빌드, VM JDK 미설치 |
| 프론트 `prebuild` 훅이 빌드 컨텍스트 밖 bash 스크립트 실행 | Dockerfile에서 `next build` 직접 실행, `runtime-env.js`는 게이트웨이 제공 |
| `minio/minio` 이미지 pull 불가 | `bitnamilegacy/minio`로 교체 |
| `edumng_svc`·`enroll_svc` 스키마 미생성으로 테이블 생성 실패 | `postgres/02-create-schemas.sql` 추가 (develop 단계 보완 필요) |
| 서비스 간 URL이 `application.yml` 기본값(localhost) | 환경파일에 `AI_SVC_URL` 등 compose 서비스명 주소 추가 |
| 단일 파일 마운트가 `git pull` 후 갱신 안 됨 | nginx·runtime 설정을 디렉토리 단위로 마운트 |
| 같은 경로(`/api/v1/courses`)를 두 서비스가 사용 | 서비스별 prefix 라우팅 적용 |

## 운영 명령 (VM `~/workspace/edumng/deployment/compose`)

| 작업 | 명령 |
|------|------|
| 재배포 | `git pull` → `docker compose run --rm jar-builder` → `docker compose up -d --build` |
| 로그 | `docker compose logs -f --tail=100 {서비스명}` |
| 재기동 | `docker compose restart {서비스명}` |
| 중지 (데이터 보존) | `docker compose down` |
| 초기화 (DB 데이터 삭제) | `docker compose down -v` — 실행 전 확인 필수 |

## 남은 과제
- AI LLM 키(`GROQ_API_KEY`) 미설정 → `env/ai-svc.env`에 설정 후 `docker compose up -d ai-svc`  
- 스키마 생성을 애플리케이션(또는 마이그레이션)으로 이관
