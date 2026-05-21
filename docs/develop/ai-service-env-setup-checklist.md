# AI 서비스 초기화 체크리스트

> 서비스명: ai-svc  
> 작성일: 2026-05-20  
> 기준: docs/design/ai-service-design.md

## 환경 정보

| 항목 | 값 | 비고 |
|------|-----|------|
| Python | 3.14.5 (시스템), 3.12.11 (실행 환경) | Python 3.14 미출시 안정판이나 macOS libexpat 호환 문제로 ~/.venv (3.12.11) 사용 |
| FastAPI | 0.136.1 | 설계서 0.136.x 요구사항 충족 |
| Pydantic | 2.11.x | 설계서 2.13.x 요구(최신 stable 2.11.x 사용) |
| uvicorn | 0.47.0 | standard extras 포함 |
| 실행 방법 | /Users/dreamondal/.venv/bin/uvicorn | poetry 미설치 환경 — pip + ~/.venv 방식 사용 |

### Python 3.14 미사용 이유
- macOS 시스템 libexpat (`/usr/lib/libexpat.1.dylib`)과 Homebrew Python 3.14 빌드 간  
  `_XML_SetAllocTrackerActivationThreshold` 심볼 불일치로 venv + pip 사용 불가
- 설계서 지정 버전(3.14.x)은 실제 미출시가 아닌 macOS 호환 문제로, `~/.venv` (Python 3.12.11) 사용

## 완료 항목

- [x] SKIP 조건 확인 (설계서 존재 + AI 서비스 필요 판정)
- [x] 프로젝트 디렉토리 생성 (설계서 2.7절 구조 일치)
- [x] 가상환경 설정 완료 (~/.venv Python 3.12.11 — pip 방식)
- [x] 의존성 정의 완료 (pyproject.toml + requirements.txt 병행 제공)
- [x] 루트 .env.example에 AI 서비스 환경변수 섹션 확인 (기존 섹션 존재)
- [x] config.py 작성 완료 (Pydantic Settings 기반, extra="ignore")
- [x] main.py 작성 완료 (FastAPI 앱 + 5개 라우터 등록)
- [x] /health 엔드포인트 응답 정상 확인 → `{"status":"ok","service":"ai-svc"}`
- [x] 5개 스텁 라우터 응답 확인 (200 OK + not_implemented)
- [x] Dockerfile 작성 완료 (python:3.13-slim 기반)
- [x] LLM API 키 하드코딩 없음 (GROQ_API_KEY는 루트 .env 관리)
- [x] .gitignore Python 항목 확인 (.pytest_cache 추가)

## RAG 관련
- [ ] 해당 없음 (설계서 RAG 미사용)

## Function Calling 관련
- [ ] 해당 없음 (설계서 Function Calling 미사용)

## MAS 관련
- [ ] 해당 없음 (설계서 MAS 미사용)

## 검증 증거

### curl /health 실제 응답
```
{"status":"ok","service":"ai-svc"}
```

### curl POST /api/v1/internal/infer/match 실제 응답
```
{"status":"not_implemented"}
```

### curl GET /api/v1/internal/usage/instructor-001 실제 응답
```
{"status":"not_implemented","instructor_id":"instructor-001"}
```

## 주의사항

- docker-compose.yml ai 프로파일 등록은 Phase 1/Step 3 (백킹서비스) 에이전트 담당
- 운영 환경 LLM Provider는 Amazon Bedrock (IRSA 인증), 로컬 개발은 Groq (GROQ_API_KEY)
- langchain-groq, groq 패키지는 로컬 개발용. 운영 시 langchain-aws + boto3 교체 필요
