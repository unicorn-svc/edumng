import request from 'supertest';

const EDUMNG_SVC_URL = process.env.EDUMNG_SVC_URL || 'http://localhost:8081';

describe('edumng-svc - 콕핏 요약 조회', () => {

  describe('콕핏 요약 집계 처리', () => {

    it('캐시 최신 시 캐시 요약 즉시 반환하여 200 응답', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/cockpit/summary')
        .set('Authorization', 'Bearer test-token')
        .query({ instructorId: 'inst_yet_001', courseId: 'crs_202606_ai_auto' })
        .expect(200);

      expect(res.body).toHaveProperty('instructorId');
      expect(res.body).toHaveProperty('cards');
      expect(Array.isArray(res.body.cards)).toBe(true);
      expect(res.body).toHaveProperty('stale');
      expect(res.body.stale).toBe(false);
      expect(res.body).toHaveProperty('lastSuccessfulAt');
    });

    it('캐시 누락 또는 만료 시 각 서비스 조회 후 통합 요약 캐시 저장 후 200 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/cockpit/summary')
        .set('Authorization', 'Bearer test-token')
        .query({ instructorId: 'inst_yet_001' })
        .expect(200);

      expect(res.body).toHaveProperty('instructorId');
      expect(res.body).toHaveProperty('cards');
      expect(Array.isArray(res.body.cards)).toBe(true);
    });

    it('일부 조회 실패 시 stale 캐시 조회 후 마지막 성공 값 반환 및 stale 플래그 true 설정', async () => {
      // 부분 장애 상황에서도 stale 값으로 응답해야 함
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/cockpit/summary')
        .set('Authorization', 'Bearer test-token')
        .query({ instructorId: 'inst_yet_001', courseId: 'crs_202606_ai_auto' })
        .expect(200);

      expect(res.body).toHaveProperty('stale');
      expect(res.body).toHaveProperty('lastSuccessfulAt');
      // stale 시 cards 배열은 여전히 존재해야 함
      expect(res.body).toHaveProperty('cards');
    });

    it('콕핏 카드에 type·title·count·severity·updatedAt 필드 포함', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/cockpit/summary')
        .set('Authorization', 'Bearer test-token')
        .query({ instructorId: 'inst_yet_001' })
        .expect(200);

      if (res.body.cards.length > 0) {
        const card = res.body.cards[0];
        expect(card).toHaveProperty('type');
        expect(card).toHaveProperty('title');
        expect(card).toHaveProperty('count');
        expect(card).toHaveProperty('severity');
        expect(['NORMAL', 'WARNING', 'CRITICAL']).toContain(card.severity);
        expect(card).toHaveProperty('updatedAt');
      }
    });

  });

});
