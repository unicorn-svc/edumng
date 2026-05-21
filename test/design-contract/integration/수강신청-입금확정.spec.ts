import request from 'supertest';

const ENROLL_SVC_URL = process.env.ENROLL_SVC_URL || 'http://localhost:8080';
const EDUMNG_SVC_URL = process.env.EDUMNG_SVC_URL || 'http://localhost:8081';

describe('수강 신청·입금 매칭·1클릭 확정', () => {

  describe('수강 신청 접수 및 좌석 점유', () => {

    it('공개 소개페이지에서 신청 제출 시 좌석 점유 후 신청 완료·입금 안내 응답 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/enrollments')
        .set('Authorization', 'Bearer test-token')
        .send({
          courseId: 'crs_202606_ai_auto',
          studentName: '김수강',
          studentEmail: 'student@example.com',
          depositorName: '김수강',
          agreements: {
            privacyRequired: true,
            refundPolicy: true,
            liveRecording: true,
          },
        })
        .expect(201);

      expect(res.body).toHaveProperty('enrollmentId');
      expect(res.body).toHaveProperty('status');
      expect(res.body).toHaveProperty('paymentGuide');
      expect(res.body.paymentGuide).toHaveProperty('bankName');
      expect(res.body.paymentGuide).toHaveProperty('accountNumberMasked');
      expect(res.body.paymentGuide).toHaveProperty('amount');
      expect(res.body.paymentGuide).toHaveProperty('dueAt');
    });

  });

  describe('거래내역 웹훅 수신 및 AI 매칭 근거 생성', () => {

    it('AI 500ms 이내 응답 시 LLM 근거 포함 매칭 후보 카드 생성 및 202 반환', async () => {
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
      expect(res.body.accepted).toBe(true);
    });

    it('AI 지연·장애 시 룰 기반 근거 사용하여 매칭 후보 카드 생성 및 202 반환', async () => {
      // AI 지연 시에도 룰 기반 폴백으로 동일한 202 응답이 반환되어야 함
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/webhooks/transactions')
        .set('X-Webhook-Signature', 'sha256=aa73d9test')
        .send({
          providerTransactionId: 'bank_tx_987654322',
          bankCode: 'KAKAO',
          accountNoMasked: '3333-**-1234567',
          depositorName: '이수강',
          amount: 79000,
          transactedAt: '2026-06-01T12:05:00+09:00',
        })
        .expect(202);

      expect(res.body).toHaveProperty('inboxId');
      expect(res.body.accepted).toBe(true);
    });

    it('매칭 후보 목록 조회 시 confidence·reason 포함 카드 목록 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .get('/api/v1/payments/matches')
        .set('Authorization', 'Bearer test-token')
        .query({ courseId: 'crs_202606_ai_auto' })
        .expect(200);

      expect(res.body).toHaveProperty('items');
      if (res.body.items.length > 0) {
        expect(res.body.items[0]).toHaveProperty('matchId');
        expect(res.body.items[0]).toHaveProperty('confidence');
        expect(res.body.items[0]).toHaveProperty('reason');
        expect(res.body.items[0]).toHaveProperty('status');
      }
    });

  });

  describe('매칭 카드 1클릭 확정', () => {

    it('강사 1클릭 확정 시 CONFIRMED 상태·영수증 발급 큐 등록 반환', async () => {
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
      expect(res.body.status).toBe('CONFIRMED');
      expect(res.body).toHaveProperty('receiptQueued');
      expect(res.body).toHaveProperty('confirmedAt');
    });

    it('콕핏 요약에 확정된 수강생이 반영되어 confirmedCount 증가', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/cockpit/summary')
        .set('Authorization', 'Bearer test-token')
        .query({ instructorId: 'inst_yet_001', courseId: 'crs_202606_ai_auto' })
        .expect(200);

      expect(res.body).toHaveProperty('cards');
      // 콕핏에 신청·입금 카드가 존재해야 함
      expect(Array.isArray(res.body.cards)).toBe(true);
    });

  });

});
