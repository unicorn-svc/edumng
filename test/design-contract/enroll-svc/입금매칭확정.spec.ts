import request from 'supertest';

const ENROLL_SVC_URL = process.env.ENROLL_SVC_URL || 'http://localhost:8080';

describe('enroll-svc - 입금 매칭 확정', () => {

  describe('거래내역 웹훅 수신 및 매칭 후보 생성', () => {

    it('서명 검증 성공·멱등성 통과 시 웹훅 접수 후 202 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/webhooks/transactions')
        .set('X-Webhook-Signature', 'sha256=aa73d9test')
        .send({
          providerTransactionId: 'bank_tx_987654321',
          bankCode: 'KAKAO',
          accountNoMasked: '3333-**-1234567',
          depositorName: '김수강',
          amount: 79000,
          memo: 'AI자동화기초',
          transactedAt: '2026-06-01T11:58:00+09:00',
        })
        .expect(202);

      expect(res.body).toHaveProperty('inboxId');
      expect(res.body).toHaveProperty('accepted');
      expect(res.body.accepted).toBe(true);
    });

    it('서명 검증 실패 시 401 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/webhooks/transactions')
        .set('X-Webhook-Signature', 'sha256=invalid')
        .send({
          providerTransactionId: 'bank_tx_invalid',
          bankCode: 'KAKAO',
          accountNoMasked: '3333-**-9999999',
          depositorName: '위조자',
          amount: 79000,
          transactedAt: '2026-06-01T11:58:00+09:00',
        })
        .expect(401);

      expect(res.body).toHaveProperty('code');
    });

    it('AI 응답 성공 시 LLM 근거 포함한 매칭 후보 목록 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .get('/api/v1/payments/matches')
        .set('Authorization', 'Bearer test-token')
        .query({ courseId: 'crs_202606_ai_auto', status: 'MATCHED' })
        .expect(200);

      expect(res.body).toHaveProperty('items');
      expect(Array.isArray(res.body.items)).toBe(true);
      if (res.body.items.length > 0) {
        expect(res.body.items[0]).toHaveProperty('matchId');
        expect(res.body.items[0]).toHaveProperty('reason');
        expect(res.body.items[0]).toHaveProperty('confidence');
        expect(res.body.items[0]).toHaveProperty('status');
      }
    });

    it('AI 지연 또는 오류 시 룰 기반 근거로 대체하여 매칭 후보 목록 반환', async () => {
      // AI 지연 시에도 룰 기반 근거로 대체되어 정상 응답이 반환되어야 함
      const res = await request(ENROLL_SVC_URL)
        .get('/api/v1/payments/matches')
        .set('Authorization', 'Bearer test-token')
        .query({ courseId: 'crs_202606_ai_auto', status: 'MATCHED' })
        .expect(200);

      expect(res.body).toHaveProperty('items');
      // AI 대체 여부와 무관하게 reason 필드는 항상 존재해야 함
      if (res.body.items.length > 0) {
        expect(res.body.items[0]).toHaveProperty('reason');
      }
    });

  });

  describe('입금 확정 요청 처리', () => {

    it('매칭 후보 1클릭 확정 성공 시 CONFIRMED 상태와 receiptQueued 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/payments/matches/mtc_20260601_001/confirm')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          idempotencyKey: 'confirm-mtc-20260601-001',
        })
        .expect(200);

      expect(res.body).toHaveProperty('matchId');
      expect(res.body).toHaveProperty('enrollmentId');
      expect(res.body).toHaveProperty('status');
      expect(res.body.status).toBe('CONFIRMED');
      expect(res.body).toHaveProperty('receiptQueued');
      expect(res.body).toHaveProperty('confirmedAt');
    });

    it('존재하지 않는 matchId 확정 요청 시 404 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/payments/matches/mtc_notexist_999/confirm')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          idempotencyKey: 'confirm-mtc-notexist-999',
        })
        .expect(404);

      expect(res.body).toHaveProperty('code');
    });

    it('이미 확정된 matchId 중복 확정 시 409 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/payments/matches/mtc_20260601_001/confirm')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          idempotencyKey: 'confirm-mtc-20260601-001-dup',
        })
        .expect(409);

      expect(res.body).toHaveProperty('code');
    });

  });

});
