/**
 * 행위 계약 테스트: ai-svc - 소개페이지 생성
 *
 * 출처: docs/design/sequence/inner/ai-svc-소개페이지생성.puml
 * 목적: 직접 실행하지 않으며 AI 서비스 API 구현 시 행위 참고 자료로만 활용
 *
 * 핵심 분기:
 *   - 캐시 적중: 동일 강좌 컨텍스트가 Redis에 존재하면 LLM 호출 없이 초안 후보 반환
 *   - 캐시 없음: LLM 호출 → 구조화·금칙어·형식 검증 → 캐시 저장 → 이력 저장 → 이벤트 발행
 *   - 요청 속도 한도 초과: 429 RateLimited 응답
 *   - LLM 장애: 503 Fallback 응답
 */

import request from 'supertest';

const AI_SVC_URL = process.env.AI_SVC_URL || 'http://localhost:8000';

const BASE_REQUEST_BODY = {
  requestId: 'ai_copy_20260601_001',
  instructorId: 'inst_yet_001',
  course: {
    title: 'AI 업무자동화 기초',
    price: 79000,
    capacity: 30,
    scheduleSummary: '2주간 총 4회, 매주 수·금 20시',
  },
  curriculum: [
    {
      sessionNo: 1,
      topic: '반복 업무 자동화 개요',
      learningGoal: '개인 업무 흐름에서 자동화 후보를 찾음',
    },
    {
      sessionNo: 2,
      topic: '노코드 자동화 도구 실습',
      learningGoal: 'Make/Zapier로 첫 자동화 워크플로우를 구성함',
    },
  ],
  instructorProfile: {
    displayName: '이해경 강사',
    careerSummary: 'AI 업무자동화 교육 5년',
    proofPoints: ['실무 템플릿 20종 제공', '수강 만족도 4.8'],
  },
};

describe('ai-svc - 소개페이지 생성', () => {

  describe('POST /api/v1/internal/content/course-pages — 소개페이지 초안 생성', () => {

    /**
     * alt 캐시 적중
     * 동일 강좌 컨텍스트(requestId + instructorId + curriculum 해시)가
     * Redis Cache에 존재하는 경우, LLM 호출 없이 캐시에서 초안 후보를 즉시 반환함.
     * metadata.source === 'cache' 로 캐시 히트 여부를 식별함.
     */
    it('캐시 적중 시 LLM 호출 없이 초안 후보를 즉시 반환함', async () => {
      const res = await request(AI_SVC_URL)
        .post('/api/v1/internal/content/course-pages')
        .set('Authorization', 'Bearer test-service-token')
        .send(BASE_REQUEST_BODY)
        .expect(202);

      expect(res.body).toHaveProperty('requestId', BASE_REQUEST_BODY.requestId);
      expect(res.body).toHaveProperty('status');
      expect(['COMPLETED', 'QUEUED', 'FALLBACK']).toContain(res.body.status);
      expect(res.body).toHaveProperty('drafts');
      expect(Array.isArray(res.body.drafts)).toBe(true);
      expect(res.body).toHaveProperty('metadata');
      expect(res.body.metadata).toHaveProperty('source', 'cache');
      // 캐시 히트이므로 latency_ms 는 LLM 호출 없이 짧아야 함
      expect(res.body.metadata).toHaveProperty('latency_ms');
    });

    /**
     * else 캐시 없음
     * Redis Cache에 해당 강좌 컨텍스트가 없는 경우:
     * 1) PromptBuilder 로 강사 톤·일정·커리큘럼을 바인딩하여 프롬프트 생성
     * 2) LLMClient → LLM API 에 소개페이지 3안을 요청
     * 3) ResponseParser 로 구조화·금칙어·형식 검증 수행
     * 4) 초안 후보를 캐시에 저장
     * 5) InferenceRepository 에 생성 이력(모델·프롬프트·토큰 사용량) 저장
     * 6) CourseCopyGenerated 이벤트 발행
     */
    it('캐시 없음 시 LLM 호출 후 초안 3안을 생성하고 이력을 저장함', async () => {
      const freshRequest = {
        ...BASE_REQUEST_BODY,
        requestId: `ai_copy_cache_miss_${Date.now()}`,
      };

      const res = await request(AI_SVC_URL)
        .post('/api/v1/internal/content/course-pages')
        .set('Authorization', 'Bearer test-service-token')
        .send(freshRequest)
        .expect(202);

      expect(res.body).toHaveProperty('requestId', freshRequest.requestId);
      expect(res.body).toHaveProperty('status');
      expect(res.body).toHaveProperty('drafts');
      expect(Array.isArray(res.body.drafts)).toBe(true);

      // LLM 경로일 때 초안은 3안
      if (res.body.status === 'COMPLETED') {
        expect(res.body.drafts.length).toBeGreaterThanOrEqual(1);
        const draft = res.body.drafts[0];
        expect(draft).toHaveProperty('draftNo');
        expect(draft).toHaveProperty('headline');
        expect(draft).toHaveProperty('body');
        expect(draft).toHaveProperty('targetAudience');
      }

      // metadata: LLM 경로이므로 source === 'llm'
      expect(res.body).toHaveProperty('metadata');
      expect(res.body.metadata).toHaveProperty('source', 'llm');
      expect(res.body.metadata).toHaveProperty('model_used');
      expect(res.body.metadata).toHaveProperty('latency_ms');
      expect(res.body.metadata).toHaveProperty('token_usage');
      expect(res.body.metadata.token_usage).toHaveProperty('input_tokens');
      expect(res.body.metadata.token_usage).toHaveProperty('output_tokens');
    });

    /**
     * 캐시 없음 → LLM 호출 → 구조화·금칙어·형식 검증 통과
     * ResponseParser 가 금칙어 또는 형식 오류 없이 정상 초안을 반환하는 경우.
     * 각 초안(draft)에 headline, body, targetAudience 필드가 모두 존재해야 함.
     */
    it('캐시 없음 시 ResponseParser 검증 통과 후 구조화된 초안을 반환함', async () => {
      const res = await request(AI_SVC_URL)
        .post('/api/v1/internal/content/course-pages')
        .set('Authorization', 'Bearer test-service-token')
        .send({
          ...BASE_REQUEST_BODY,
          requestId: `ai_copy_parser_ok_${Date.now()}`,
        })
        .expect(202);

      if (res.body.status === 'COMPLETED' && res.body.drafts?.length > 0) {
        res.body.drafts.forEach((draft: Record<string, unknown>) => {
          expect(draft).toHaveProperty('draftNo');
          expect(draft).toHaveProperty('headline');
          expect(typeof draft.headline).toBe('string');
          expect((draft.headline as string).length).toBeGreaterThan(0);
          expect(draft).toHaveProperty('body');
          expect(draft).toHaveProperty('targetAudience');
        });
      }
    });

    /**
     * 요청 속도 한도 초과 (429 RateLimited)
     * 강사별 AI 사용량 또는 요청 속도 한도를 초과한 경우.
     * AiErrorResponse: { code, message, correlation_id }
     */
    it('강사별 AI 사용량 한도 초과 시 429 RateLimited 응답을 반환함', async () => {
      const res = await request(AI_SVC_URL)
        .post('/api/v1/internal/content/course-pages')
        .set('Authorization', 'Bearer test-service-token')
        .send({
          ...BASE_REQUEST_BODY,
          requestId: 'ai_copy_rate_limited_001',
          instructorId: 'inst_rate_limited',
        })
        .expect(429);

      expect(res.body).toHaveProperty('code');
      expect(res.body).toHaveProperty('message');
    });

    /**
     * LLM 장애 — 503 Fallback
     * LLM API 가 장애 또는 응답 불가인 경우.
     * AiFallbackResponse: { fallbackUsed: true, fallbackType, message, metadata }
     * fallbackType: 'CACHE' | 'RULE' | 'TEMPLATE'
     */
    it('LLM 장애 시 503 Fallback 응답을 반환하며 fallbackUsed=true 를 포함함', async () => {
      const res = await request(AI_SVC_URL)
        .post('/api/v1/internal/content/course-pages')
        .set('Authorization', 'Bearer test-service-token')
        .send({
          ...BASE_REQUEST_BODY,
          requestId: 'ai_copy_llm_down_001',
          instructorId: 'inst_llm_failure',
        })
        .expect(503);

      expect(res.body).toHaveProperty('fallbackUsed', true);
      expect(res.body).toHaveProperty('fallbackType');
      expect(['CACHE', 'RULE', 'TEMPLATE']).toContain(res.body.fallbackType);
      expect(res.body).toHaveProperty('message');
      expect(res.body).toHaveProperty('metadata');
    });

    /**
     * 인증 토큰 누락 — 401
     * Authorization 헤더가 없는 경우 접근을 거부해야 함.
     * 내부 API (API Gateway 미경유)이나 서비스 토큰 검증은 필수.
     */
    it('인증 토큰 누락 시 401 응답을 반환함', async () => {
      await request(AI_SVC_URL)
        .post('/api/v1/internal/content/course-pages')
        .send(BASE_REQUEST_BODY)
        .expect(401);
    });

  });

});
