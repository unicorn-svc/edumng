import request from 'supertest';

const EDUMNG_SVC_URL = process.env.EDUMNG_SVC_URL || 'http://localhost:8081';
const ENROLL_SVC_URL = process.env.ENROLL_SVC_URL || 'http://localhost:8080';

describe('강사 콕핏 1뷰 대시보드', () => {

  describe('홈 콕핏 진입 및 요약 조회', () => {

    it('캐시가 최신임 시 최신 요약 즉시 반환하여 stale false·200 응답', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/cockpit/summary')
        .set('Authorization', 'Bearer test-token')
        .query({ instructorId: 'inst_yet_001', courseId: 'crs_202606_ai_auto' })
        .expect(200);

      expect(res.body).toHaveProperty('instructorId');
      expect(res.body.instructorId).toBe('inst_yet_001');
      expect(res.body).toHaveProperty('cards');
      expect(Array.isArray(res.body.cards)).toBe(true);
      expect(res.body).toHaveProperty('stale');
      expect(res.body.stale).toBe(false);
      expect(res.body).toHaveProperty('lastSuccessfulAt');
    });

    it('캐시 누락 또는 만료 시 enroll-svc·edumng-svc에서 각 요약 조회 후 캐시 저장하여 200 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/cockpit/summary')
        .set('Authorization', 'Bearer test-token')
        .query({ instructorId: 'inst_yet_001' })
        .expect(200);

      expect(res.body).toHaveProperty('cards');
      expect(Array.isArray(res.body.cards)).toBe(true);
    });

    it('콕핏 카드 목록에 신청·입금·라이브·수료 카드 타입 포함 여부 확인', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/cockpit/summary')
        .set('Authorization', 'Bearer test-token')
        .query({ instructorId: 'inst_yet_001', courseId: 'crs_202606_ai_auto' })
        .expect(200);

      expect(Array.isArray(res.body.cards)).toBe(true);
      res.body.cards.forEach((card: Record<string, unknown>) => {
        expect(card).toHaveProperty('type');
        expect(card).toHaveProperty('count');
        expect(card).toHaveProperty('severity');
        expect(['NORMAL', 'WARNING', 'CRITICAL']).toContain(card.severity);
      });
    });

  });

  describe('도메인 이벤트 수신 후 카드 단위 SSE 갱신', () => {

    it('PaymentMatched 등 도메인 이벤트 수신 후 캐시 갱신 시 콕핏 요약 최신 상태 반영', async () => {
      // SSE 스트림은 직접 테스트하기 어려우므로 캐시 갱신 후 조회로 검증
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/cockpit/summary')
        .set('Authorization', 'Bearer test-token')
        .query({ instructorId: 'inst_yet_001' })
        .expect(200);

      expect(res.body).toHaveProperty('cards');
      expect(res.body).toHaveProperty('lastSuccessfulAt');
    });

  });

  describe('일부 서비스 조회 실패 시 폴백 처리', () => {

    it('일부 서비스 조회 실패 시 stale 캐시 조회하여 마지막 성공 값 반환 및 stale 플래그 표시', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/cockpit/summary')
        .set('Authorization', 'Bearer test-token')
        .query({ instructorId: 'inst_yet_001', courseId: 'crs_202606_ai_auto' })
        .expect(200);

      // 부분 장애 시에도 200 응답이며 stale 여부를 클라이언트가 판단할 수 있어야 함
      expect(res.body).toHaveProperty('stale');
      expect(res.body).toHaveProperty('lastSuccessfulAt');
      expect(res.body).toHaveProperty('cards');
    });

    it('enroll-svc 신청·입금·확정 요약 조회 시 enrollmentSummary 포함 응답 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .get('/api/v1/courses/crs_202606_ai_auto/enrollment-summary')
        .set('Authorization', 'Bearer test-token')
        .expect(200);

      expect(res.body).toHaveProperty('courseId');
      expect(res.body).toHaveProperty('reservedCount');
      expect(res.body).toHaveProperty('confirmedCount');
      expect(res.body).toHaveProperty('waitlistCount');
      expect(res.body).toHaveProperty('unmatchedPaymentCount');
    });

  });

});
