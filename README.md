# edumng

> 1인 Zoom 라이브 강사를 위한 모집·출결·수료 통합 관리 SaaS

자체 채널로 모집한 수강생의 신청·무통장 입금 확정·Zoom 출결·수료를 한 화면에서 운영할 수 있는  
1인 강사 전용 운영 도구.

## 주요 기능

- **강좌 1-step 통합 개설** — 기본정보·회차 일정·커리큘럼·강사 프로필·약관을 한 화면에서 등록,  
  AI 소개페이지 자동 생성(Groq LLM)
- **수강신청 3단계 위저드** — 좌석 5분 점유 락, 6종 분리 동의, 정원 초과 시 대기열 자동 승급
- **무통장 입금 매칭·확정** — AI 근거 1줄 제시 + 강사 1클릭 확정, 동명이인 충돌 큐 처리
- **출결 자동 수집** — Zoom 웹훅 기반 출결 수집, 지각·결석 강사 재량 보정, 결석자 녹화본 자동 발송
- **강사 콕핏 1뷰** — 입금 대기·평균 출석률·수료자·환불 4종 KPI 한눈에 파악
- **수강생 CRM** — 상태 5종 필터(수강중·수료·재구매가능·환불·입금대기)·이름/이메일/연락처 통합 검색

## 기술 스택

| 영역 | 기술 |
|------|------|
| 백엔드 | Java 24, Spring Boot 4.0.3, Gradle 9.0.0 |
| 프론트엔드 | Next.js 16.2.6, React 19.2.4, TypeScript 5.9.3 |
| AI 서비스 | Python 3.12, FastAPI 0.136.1, Groq LLM |
| 데이터베이스 | PostgreSQL 16 (서비스별 schema 분리) |
| 캐시 | Redis 7 |
| 메시지 | Kafka (KRaft 모드) |
| 컨테이너 | Docker Compose |

## 프로젝트 구조

```
edumng/
├── edumng-svc/          # 강좌·출결·수료·알림·콕핏 (Layered Architecture, :8082)
├── enroll-svc/          # 수강신청·입금 매칭·확정·환불·CRM (Clean Architecture, :8085)
├── ai-svc/              # AI 추론·커리큘럼 파싱·소개페이지 생성 (FastAPI, :8000)
├── frontend/            # 강사용 관리 UI (Next.js 16, :3000)
├── common/              # 공통 모듈 (ApiResponse, BaseTimeEntity, ErrorCode)
├── docker/              # 백킹서비스 Docker 설정
├── e2e/                 # Playwright E2E 테스트
├── tools/               # 실행 도구 (run-backend.py, run-frontend.py)
└── docs/                # 설계 문서 (design/, develop/)
```

## 시작하기

### 사전 요구사항

- Java 24+
- Node.js 24.6.0+
- Python 3.12+
- Docker & Docker Compose

### 환경 변수 설정

```bash
cp .env.example .env
# .env 파일에서 아래 값 필수 입력:
#   JWT_SECRET, SERVICE_JWT_SECRET
#   GROQ_API_KEY (AI 서비스)
#   DB_USER, DB_PASSWORD
```

### 실행

```bash
# 1. 백킹서비스 기동 (PostgreSQL, Redis, Kafka)
docker compose up -d
docker compose ps

# 2. 백엔드 서비스 기동 (enroll-svc:8085, edumng-svc:8082)
python3 tools/run-backend.py --config-dir . --delay 5
curl -s http://localhost:8082/actuator/health

# 3. AI 서비스 기동
docker compose --profile ai up -d
curl -s http://localhost:8000/health

# 4. 프론트엔드 기동
python3 tools/run-frontend.py start --background --force
python3 tools/run-frontend.py status
```

### 중지

```bash
python3 tools/run-frontend.py stop
docker compose down
```

## API 엔드포인트 요약

### edumng-svc (`:8082`)

| Method | Path | 설명 |
|--------|------|------|
| POST | `/api/v1/auth/login` | 강사 로그인 (JWT 발급) |
| GET | `/api/v1/courses` | 강좌 목록 조회 |
| POST | `/api/v1/courses` | 강좌 생성 |
| GET | `/api/v1/courses/{courseId}` | 강좌 단건 조회 |
| GET | `/api/v1/courses/{courseId}/sessions/{sessionNo}/attendance` | 회차별 출결 현황 |

### enroll-svc (`:8085`)

| Method | Path | 설명 |
|--------|------|------|
| POST | `/api/v1/enrollments` | 수강신청 |
| GET | `/api/v1/students` | 수강생 목록 조회 |
| POST | `/api/v1/enrollments/{id}/confirm` | 입금 확정 |
| GET | `/api/v1/enrollments/{id}` | 신청 상세 조회 |
| POST | `/api/v1/enrollments/{id}/cancel` | 수강 취소·환불 |

### ai-svc (`:8000`)

| Method | Path | 설명 |
|--------|------|------|
| POST | `/infer/match` | 입금 매칭 근거 추론 |
| POST | `/infer/curriculum` | 커리큘럼 엑셀 파싱 |
| POST | `/generate/copy` | 강좌 소개페이지 생성 |

상세 명세: [`docs/design/api/`](docs/design/api/)

## 시스템 구성도

```mermaid
graph LR
  FE["Frontend\nNext.js 16 :3000"] --> ENR["enroll-svc :8085\nClean Architecture"]
  FE --> EDU["edumng-svc :8082\nLayered Architecture"]
  FE --> AI["ai-svc :8000\nFastAPI"]

  ENR --> AI
  EDU --> AI
  EDU --> ENR

  ENR --> DB1["PostgreSQL\nenroll_svc"]
  EDU --> DB2["PostgreSQL\nedumng_svc"]
  AI --> DB3["PostgreSQL\nai_svc"]
  ENR --> REDIS["Redis"]
  ENR --> MQ["Kafka"]
  EDU --> MQ
```

## 테스트 결과

| 항목 | 결과 |
|------|------|
| 브라우저 E2E (Playwright) | **11 PASS / 0 FAIL** (Phase 3+ 기능 2 SKIP) |
| PO 제품 검증 | **GO** — Critical·Major 0건 |
| SP 제품 검증 | **GO** — Critical·Major 0건 |

**상세 보고서**: [Final Report](docs/develop/test/final-report.md)

### Known Issues (Minor)

| # | 화면 | 설명 | 처리 시점 |
|---|------|------|----------|
| 1 | 통계 | LTV·채널별 전환 차트 Empty State | Phase 3 |
| 2 | 강좌 등록 | 1-step 폼 스크롤 과부하 (Accordion 검토) | Phase 3 |
| 3 | 홈 | "실시간 이벤트" 섹션 Empty State 안내 문구 없음 | 베타 운영 후 |
| 4 | 강좌 목록 | 로딩 중 탭 카운트 "0" 표시 → 스켈레톤 처리 | 다음 이터레이션 |

> 상세 이슈 목록: [docs/develop/test/](docs/develop/test/)

## 라이선스

This project is proprietary and confidential.
