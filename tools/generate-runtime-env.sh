#!/usr/bin/env bash
# tools/generate-runtime-env.sh
# 프로젝트 루트 .env 파일을 읽어 frontend/public/runtime-env.js 를 생성한다.
# .env.local 방식 사용 금지 — 반드시 이 스크립트를 통해 런타임 환경변수를 주입한다.
#
# 사용법:
#   bash tools/generate-runtime-env.sh [ENV_FILE]
#   ENV_FILE 미지정 시 프로젝트 루트 .env 를 사용한다.
#
# Mock 전환:
#   .env 에서 MOCK_MODE=true 로 설정하면 모든 서비스 HOST 가 Prism Mock 포트로 설정됨.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
ENV_FILE="${1:-$PROJECT_ROOT/.env}"
OUTPUT_FILE="$PROJECT_ROOT/frontend/public/runtime-env.js"

if [ ! -f "$ENV_FILE" ]; then
  echo "WARN: .env not found ($ENV_FILE), using defaults"
fi

get_env() {
  local key="$1" default="$2"
  if [ -f "$ENV_FILE" ]; then
    local value
    value=$(grep -E "^${key}=" "$ENV_FILE" 2>/dev/null | head -1 | cut -d'=' -f2- | tr -d '\r')
    echo "${value:-$default}"
  else
    echo "$default"
  fi
}

# === 서비스 포트 읽기 ===
MOCK_MODE=$(get_env "MOCK_MODE" "false")
MOCK_PORT_ENROLL=$(get_env "MOCK_PORT_ENROLL" "4010")
MOCK_PORT_EDUMNG=$(get_env "MOCK_PORT_EDUMNG" "4011")
MOCK_PORT_AI=$(get_env "MOCK_PORT_AI" "4012")
APP_ENV=$(get_env "APP_ENV" "development")
API_GROUP=$(get_env "API_GROUP" "/api/v1")

ENROLL_PORT=$(get_env "ENROLL_SERVICE_PORT" "8085")
EDUMNG_PORT=$(get_env "EDUMNG_SERVICE_PORT" "8082")
AI_PORT=$(get_env "AI_SERVICE_PORT" "8000")

# Gemini API Key (프론트엔드 이미지 생성용 — MVP 선택)
GEMINI_API_KEY=$(get_env "GEMINI_API_KEY" "")

if [ "$MOCK_MODE" = "true" ]; then
  # Mock 모드: 서비스별 Prism Mock 포트로 설정
  cat > "$OUTPUT_FILE" <<EOF
// 런타임 환경변수 — tools/generate-runtime-env.sh 에 의해 자동 생성됨
// MOCK_MODE=true: 서비스별 Prism Mock 포트 사용
window.__runtime_config__ = {
  APP_ENV: "development",
  API_GROUP: "${API_GROUP}",
  ENROLL_HOST: "http://localhost:${MOCK_PORT_ENROLL}",
  EDUMNG_HOST: "http://localhost:${MOCK_PORT_EDUMNG}",
  AI_HOST: "http://localhost:${MOCK_PORT_AI}",
  GEMINI_API_KEY: "${GEMINI_API_KEY}",
};
EOF
else
  # 실제 모드: .env 의 서비스별 포트 사용
  cat > "$OUTPUT_FILE" <<EOF
// 런타임 환경변수 — tools/generate-runtime-env.sh 에 의해 자동 생성됨
window.__runtime_config__ = {
  APP_ENV: "${APP_ENV}",
  API_GROUP: "${API_GROUP}",
  ENROLL_HOST: "http://localhost:${ENROLL_PORT}",
  EDUMNG_HOST: "http://localhost:${EDUMNG_PORT}",
  AI_HOST: "http://localhost:${AI_PORT}",
  GEMINI_API_KEY: "${GEMINI_API_KEY}",
};
EOF
fi

echo "OK: $OUTPUT_FILE generated (MOCK_MODE=$MOCK_MODE, APP_ENV=$APP_ENV)"
