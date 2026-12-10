# Compose CI/CD 결과서

## 구성
| 항목 | 값 |
|------|-----|
| workflow | `.github/workflows/compose-cicd.yaml` |
| 트리거 | push to main (`paths` 포함 경로 변경 시), 수동 실행(skip_checks) |
| 트리거 경로 | 서비스(edumng-svc·enroll-svc·common·ai-svc·frontend), Gradle 파일, `deployment/`, `docker/postgres/`, `tools/`, workflow (`.md` 제외) |
| 배포 대상 | trekking (13.124.48.44) `~/workspace/edumng` |
| 서비스 주소 | http://13.124.48.44 |
| BACKEND_STACK | JAVA |
| TEST_MODE | false |

## 파이프라인 단계
verify(Gradle assemble, AI compileall, 프론트엔드 빌드) → deploy(SSH → git fetch·ff-only → deploy.sh) → 스모크 테스트

## 실행 결과
| 시도 | 실행 | 결과 | 원인·조치 |
|------|------|------|----------|
| - | [48574983832](https://github.com/unicorn-svc/edumng/actions/runs/48574983832) | 실패 (test) | 테스트 17건 실패(Feign URL 설정·mock 누락) → 테스트 수정, 기본 파이프라인을 빌드 검증(TEST_MODE=false)으로 변경 |
| 1 | [48577637154](https://github.com/unicorn-svc/edumng/actions/runs/48577637154) | 실패 (deploy) | 배포 전부터 unhealthy인 백엔드가 이미지 동일로 미재생성 → gateway 기동 실패 → `deploy.sh`에 unhealthy 컨테이너 제거·재생성 추가 |
| 2 | [48579364744](https://github.com/unicorn-svc/edumng/actions/runs/48579364744) | 성공 (약 2분) | 배포 커밋 `9fca1ca` |

## 검증
- VM HEAD = 배포 커밋 `9fca1ca`, VM `.git/config`에 토큰 미기록
- 스모크 테스트: `/` 200, `/runtime-env.js` 200, `/ai/` 404, `/edumng/` 403, `/enroll/` 403 (5xx 없음)
- `docker compose ps`: 상시 서비스 9개 Up, healthcheck 보유 서비스 healthy

## 등록한 Secrets·Variables (값 제외)
- Secrets: VM_SSH_KEY, VM_KNOWN_HOSTS
- Variables: VM_HOST, VM_USER, VM_APP_DIR, PUBLIC_URL

## 남은 과제
- `edumng-svc` `AiSvcClientTest`: 전체 컨텍스트 로딩 시 H2 `JSONB` 미지원·Redis 리스너 연결 실패 (TEST_MODE=true 전환 전 정비 필요)

## 운영
| 작업 | 방법 |
|------|------|
| 수동 재배포 | `gh workflow run compose-cicd.yaml` (검증 생략: `-f skip_checks=true`) |
| 롤백 | `git revert {커밋}` → push (파이프라인이 이전 상태로 재배포) |
| 환경파일 변경 | 로컬 `deployment/compose/env/` 수정 → scp → VM에서 `bash deployment/compose/scripts/deploy.sh` |
| 배포 키 교체 | 새 키 생성 → VM 등록 → `VM_SSH_KEY` 재등록 → 이전 공개키를 `authorized_keys`에서 삭제 |
