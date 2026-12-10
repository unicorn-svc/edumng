// 런타임 환경변수 — /npd:deploy-compose 게이트웨이 배포용
// 서비스 HOST = {PUBLIC_URL}/{서비스 prefix}, 게이트웨이가 prefix를 제거해 각 서비스로 전달
window.__runtime_config__ = {
  APP_ENV: "production",
  API_GROUP: "/api/v1",
  ENROLL_HOST: "http://13.124.48.44/enroll",
  EDUMNG_HOST: "http://13.124.48.44/edumng",
  AI_HOST: "http://13.124.48.44/ai",
  GEMINI_API_KEY: "",
};
