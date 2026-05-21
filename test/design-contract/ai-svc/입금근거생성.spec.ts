/**
 * 행위 계약 테스트: ai-svc - 입금 근거 생성
 *
 * 출처: docs/design/sequence/inner/ai-svc-입금근거생성.puml
 * 목적: 직접 실행하지 않으며 AI 서비스 API 구현 시 행위 참고 자료로만 활용
 *
 * 핵심 분기:
 *   - 캐시 적중: 동일 후보 응답이 Redis에 존재하면 LLM 호출 없이 캐시 근거 반환
 *   - 캐시 없음: LLM 호출 → JSON 응답 파싱·검증 → 캐시 저장 → 메타데이터 저장 → 이벤트 발행
 *   - LLM 지연 또는 장애: 유사 캐시 조회 → fallback_used=true 응답 (503 또는 200+fallbackUsed)
 *   - 요청 속도 한도 초과: 429 RateLimited 응답
 */

import request from 'supertest';

const AI_SVC_URL = process.env.AI_SVC_URL || 'http://localhost:8000';

const BASE_REQUEST_BODY = {
  inferenceId: 'inf_match_20260601_001',
  instructorId: 'inst_yet_001',
  timeoutMs: 500,
  transaction: {
    transactionId: 'bank_tx_987654321',
    depositorName: '김수강',
    amount: 79000,
    memo: 'AI자동화기초',
    transactedAt: '2026-06-01T11:58:00+09:00',
  },
  candidates: [
    {
      enrollmentId: 'enr_20260601_001',
      studentName: '김수강',
      depositorName: '김수강',
      expectedAmount: 79000,
    },
    {
      enrollmentId: 'enr_20260601_002',
      studentName: '이수강',
      depositorName: '이수강',
      expectedAmount: 79000,
    },
  ],
};

describe('ai-svc - 입금 근거 생성', () => {

  describe('POST /api/v1/internal/infer/match — 매칭 근거 생성', () => {

    /**
     * alt 캐시 적중
     * 동일 후보 응답(inferenceId 또는 transaction+candidates 조합 해시)이
     * Redis Cache에 존재하는 경우, LLM 호출 없이 캐시 근거를 즉시 반환함.
     * metadata.source === 'cache' 로 캐시 히트 여부를 식별함.
     */
    it('캐시 적중 시 LLM 호출 없이 캐시 근거를 즉시 반환함', async () => {
      const res = await request(AI_SVC_URL)
        .post('/api/v1/internal/infer/match')
        .set('Authorization', 'Bearer test-service-token')
        .send(BASE_REQUEST_BODY)
        .expect(200);

      expect(res.body).toHaveProperty('inferenceId', BASE_REQUEST_BODY.inferenceId);
      expect(res.body).toHaveProperty('confidence');
      expect(typeof res.body.confidence).toBe('number');
      expect(res.body).toHaveProperty('reason');
      expect(res.body).toHaveProperty('metadata');
      expect(res.body.metadata).toHaveProperty('source', 'cache');
      // 캐시 히트이므로 latency_ms 는 LLM 호출 시보다 짧아야 함
      expect(res.body.metadata).toHaveProperty('latency_ms');
    });

    /**
     * else 캐시 없음
     * Redis Cache에 해당 후보 응답이 없는 경우:
     * 1) PromptBuilder 로 프롬프트 변수 바인딩
     * 2) LLMClient → LLM API 에 근거 생성 요청
     * 3) ResponseParser 로 JSON 응답 파싱·검증
     * 4) AI 응답을 캐시에 저장
     * 5) FeedbackRepository 에 추론 메타데이터(모델·프롬프트·지연시간) 저장
     * 6) AIUsageRecorded 이벤트 발행
     */
    it('캐시 없음 시 LLM 호출 후 구조화된 매칭 근거를 반환하고 메타데이터를 저장함', async () => {
      const freshRequest = {
        ...BASE_REQUEST_BODY,
        inferenceId: `inf_match_cache_miss_${Date.now()}`,
      };

      const res = await request(AI_SVC_URL)
        .post('/api/v1/internal/infer/match')
        .set('Authorization', 'Bearer test-service-token')
        .send(freshRequest)
        .expect(200);

      expect(res.body).toHaveProperty('inferenceId', freshRequest.inferenceId);
      expect(res.body).toHaveProperty('selectedEnrollmentId');
      expect(res.body).toHaveProperty('confidence');
      expect(typeof res.body.confidence).toBe('number');
      expect(res.body.confidence).toBeGreaterThanOrEqual(0);
      expect(res.body.confidence).toBeLessThanOrEqual(1);
      expect(res.body).toHaveProperty('reason');
      expect(typeof res.body.reason).toBe('string');
      expect(res.body.reason.length).toBeGreaterThan(0);

      // metadata: LLM 경로이므로 source === 'llm'
      expect(res.body).toHaveProperty('metadata');
      expect(res.body.metadata).toHaveProperty('source', 'llm');
      expect(res.body.metadata).toHaveProperty('model_used');
      expect(res.body.metadata).toHaveProperty('latency_ms');
      expect(res.body.metadata).toHaveProperty('token_usage');
      expect(res.body.metadata.token_usage).toHaveProperty('input_tokens');
      expect(res.body.metadata.token_usage).toHaveProperty('output_tokens');
      expect(res.body.metadata).toHaveProperty('prompt_version');
    });

    /**
     * 캐시 없음 → LLM 호출 → ResponseParser JSON 파싱·검증 통과
     * 신청자명·입금자명·금액이 모두 일치하는 고확신 케이스.
     * confidence 가 높을수록 (예: 0.9 이상) 명확한 근거 문장이 포함되어야 함.
     */
    it('캐시 없음 시 신청자명·입금자명·금액 완전 일치 후보에 대해 높은 confidence 를 반환함', async () => {
      const exactMatchRequest = {
        ...BASE_REQUEST_BODY,
        inferenceId: `inf_match_exact_${Date.now()}`,
        transaction: {
          ...BASE_REQUEST_BODY.transaction,
          depositorName: '김수강',
          amount: 79000,
        },
        candidates: [
          {
            enrollmentId: 'enr_exact_001',
            studentName: '김수강',
            depositorName: '김수강',
            expectedAmount: 79000,
          },
        ],
      };

      const res = await request(AI_SVC_URL)
        .post('/api/v1/internal/infer/match')
        .set('Authorization', 'Bearer test-service-token')
        .send(exactMatchRequest)
        .expect(200);

      expect(res.body).toHaveProperty('selectedEnrollmentId', 'enr_exact_001');
      expect(res.body).toHaveProperty('confidence');
      // 완전 일치 시 LLM 또는 룰 기반으로 높은 신뢰도를 반환해야 함
      expect(res.body.confidence).toBeGreaterThanOrEqual(0.8);
      expect(res.body).toHaveProperty('reason');
    });

    /**
     * alt LLM 지연 또는 장애 (timeoutMs 초과)
     * LLM API 응답이 timeoutMs(500ms) 이내에 오지 않는 경우:
     * 1) 유사 캐시 조회 시도
     * 2) 캐시가 있으면 캐시 근거 사용, 없으면 룰 기반 폴백
     * 3) fallbackUsed=true 를 포함한 응답 반환
     *
     * 시퀀스 설계상 LLM 장애 분기는 서비스가 503 을 반환하거나
     * 200 + fallbackUsed=true 로 응답할 수 있음 (구현 선택)
     */
    it('LLM 지연 시 유사 캐시 조회 후 fallbackUsed=true 응답을 반환함', async () => {
      // LLM 장애 시나리오: timeoutMs=1 로 강제 타임아웃 유도
      const timeoutRequest = {
        ...BASE_REQUEST_BODY,
        inferenceId: `inf_match_timeout_${Date.now()}`,
        timeoutMs: 1, // 의도적으로 매우 짧은 타임아웃
      };

      const res = await request(AI_SVC_URL)
        .post('/api/v1/internal/infer/match')
        .set('Authorization', 'Bearer test-service-token')
        .send(timeoutRequest);

      // 503 (AiFallbackResponse) 또는 200 (PaymentMatchInferenceResponse + fallbackUsed=true)
      expect([200, 503]).toContain(res.status);

      if (res.status === 503) {
        // AiFallbackResponse
        expect(res.body).toHaveProperty('fallbackUsed', true);
        expect(res.body).toHaveProperty('fallbackType');
        expect(['CACHE', 'RULE', 'TEMPLATE']).toContain(res.body.fallbackType);
        expect(res.body).toHaveProperty('message');
        expect(res.body).toHaveProperty('metadata');
        expect(res.body.metadata).toHaveProperty('source');
        expect(['cache', 'rule']).toContain(res.body.metadata.source);
      } else {
        // PaymentMatchInferenceResponse + fallbackUsed=true
        expect(res.body).toHaveProperty('fallbackUsed', true);
        expect(res.body).toHaveProperty('inferenceId');
        expect(res.body).toHaveProperty('confidence');
        expect(res.body).toHaveProperty('reason');
      }
    });

    /**
     * alt LLM 장애 → 유사 캐시 없음 → 룰 기반 폴백
     * 캐시도 없고 LLM도 장애인 경우, 룰 기반 로직으로 최선의 후보를 선택함.
     * metadata.source === 'rule' 로 룰 기반 폴백을 식별함.
     */
    it('LLM 장애 및 캐시 없음 시 룰 기반 폴백으로 응답하며 metadata.source=rule 을 포함함', async () => {
      const fallbackRequest = {
        ...BASE_REQUEST_BODY,
        inferenceId: `inf_match_llm_down_${Date.now()}`,
        instructorId: 'inst_llm_failure',
        timeoutMs: 1,
      };

      const res = await request(AI_SVC_URL)
        .post('/api/v1/internal/infer/match')
        .set('Authorization', 'Bearer test-service-token')
        .send(fallbackRequest);

      expect([200, 503]).toContain(res.status);

      if (res.status === 503) {
        expect(res.body).toHaveProperty('fallbackUsed', true);
        expect(res.body).toHaveProperty('metadata');
        expect(res.body.metadata).toHaveProperty('source', 'rule');
      } else {
        expect(res.body).toHaveProperty('fallbackUsed', true);
        expect(res.body).toHaveProperty('metadata');
      }
    });

    /**
     * 요청 속도 한도 초과 (429 RateLimited)
     * 강사별 AI 사용량 또는 요청 속도 한도를 초과한 경우.
     * AiErrorResponse: { code, message, correlation_id }
     */
    it('강사별 AI 사용량 한도 초과 시 429 RateLimited 응답을 반환함', async () => {
      const res = await request(AI_SVC_URL)
        .post('/api/v1/internal/infer/match')
        .set('Authorization', 'Bearer test-service-token')
        .send({
          ...BASE_REQUEST_BODY,
          inferenceId: 'inf_match_rate_limited_001',
          instructorId: 'inst_rate_limited',
        })
        .expect(429);

      expect(res.body).toHaveProperty('code');
      expect(res.body).toHaveProperty('message');
    });

    /**
     * 인증 토큰 누락 — 401
     * Authorization 헤더가 없는 경우 접근을 거부해야 함.
     */
    it('인증 토큰 누락 시 401 응답을 반환함', async () => {
      await request(AI_SVC_URL)
        .post('/api/v1/internal/infer/match')
        .send(BASE_REQUEST_BODY)
        .expect(401);
    });

    /**
     * 필수 필드 누락 (422 Unprocessable / 400 Bad Request)
     * inferenceId, instructorId, transaction, candidates 중 하나라도 누락 시
     * 입력 검증 실패로 거부해야 함.
     */
    it('필수 필드 누락 시 4xx 입력 검증 오류 응답을 반환함', async () => {
      const res = await request(AI_SVC_URL)
        .post('/api/v1/internal/infer/match')
        .set('Authorization', 'Bearer test-service-token')
        .send({
          // inferenceId 누락
          instructorId: 'inst_yet_001',
          transaction: BASE_REQUEST_BODY.transaction,
          // candidates 누락
        });

      expect(res.status).toBeGreaterThanOrEqual(400);
      expect(res.status).toBeLessThan(500);
    });

  });

});
