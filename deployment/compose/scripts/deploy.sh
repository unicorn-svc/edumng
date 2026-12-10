#!/usr/bin/env bash
# compose 스택 재배포 (CI·수동 공용). 사용: bash deployment/compose/scripts/deploy.sh
set -euo pipefail
cd "$(dirname "$0")/.."                       # deployment/compose
WAIT_TIMEOUT="${WAIT_TIMEOUT:-300}"

echo "== compose 설정 검증"
docker compose config -q

echo "== JAR 빌드 (jar-builder 컨테이너)"
docker compose run --rm jar-builder

echo "== 이미지 빌드 + 재기동 (healthy 대기 최대 ${WAIT_TIMEOUT}초)"
if ! docker compose up -d --build --remove-orphans --wait --wait-timeout "$WAIT_TIMEOUT"; then
  echo "!! 기동 실패 - 상태와 비정상 서비스 로그"
  docker compose ps -a
  docker compose ps -a --format '{{.Service}}|{{.Status}}' \
    | grep -E 'unhealthy|Restarting|starting|Exited \([1-9]' | cut -d'|' -f1 \
    | while read -r svc; do
        echo "---- $svc"
        docker compose logs --no-log-prefix --tail=100 "$svc"
      done
  exit 1
fi

docker compose ps --format '{{.Service}} {{.Status}}'
echo "== 사용하지 않는 이미지 정리 (볼륨은 유지)"
docker image prune -f >/dev/null
echo "== 배포 완료: $(git rev-parse --short HEAD)"
