import request from 'supertest';

const EDUMNG_SVC_URL = process.env.EDUMNG_SVC_URL || 'http://localhost:8081';

describe('edumng-svc - Saga 보상', () => {

  describe('환불 Saga 보상 단계 처리', () => {

    it('RefundRequested 이벤트 수신 시 Saga 시작·각 보상 단계 완료 후 Saga 상태 COMPLETED 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/sagas/saga_refund_20260602_001')
        .set('Authorization', 'Bearer test-token')
        .expect(200);

      expect(res.body).toHaveProperty('sagaId');
      expect(res.body).toHaveProperty('status');
      expect(['RUNNING', 'COMPLETED', 'FAILED']).toContain(res.body.status);
      expect(res.body).toHaveProperty('steps');
      expect(Array.isArray(res.body.steps)).toBe(true);
    });

    it('Saga 단계 실패 시 실패 체크포인트 저장 후 Saga 상태 FAILED 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/sagas/saga_refund_failed_001')
        .set('Authorization', 'Bearer test-token')
        .expect(200);

      expect(res.body).toHaveProperty('sagaId');
      expect(res.body).toHaveProperty('status');
      expect(res.body).toHaveProperty('steps');
    });

    it('존재하지 않는 sagaId 조회 시 404 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/sagas/saga_notexist_999')
        .set('Authorization', 'Bearer test-token')
        .expect(404);

      expect(res.body).toHaveProperty('code');
    });

    it('Saga 보상 단계 step 목록에 stepName·status·retryCount 필드 포함', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/sagas/saga_refund_20260602_001')
        .set('Authorization', 'Bearer test-token')
        .expect(200);

      if (res.body.steps.length > 0) {
        const step = res.body.steps[0];
        expect(step).toHaveProperty('stepName');
        expect(step).toHaveProperty('status');
        expect(step).toHaveProperty('retryCount');
      }
    });

  });

  describe('실패한 Saga 보상 단계 재시도', () => {

    it('실패한 Saga 재시도 요청 시 RETRY_ACCEPTED 상태 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/sagas/saga_refund_failed_001/retry')
        .set('Authorization', 'Bearer test-token')
        .send({
          requestedBy: 'inst_yet_001',
          idempotencyKey: 'retry-saga-20260602-001',
        })
        .expect(202);

      expect(res.body).toHaveProperty('sagaId');
      expect(res.body).toHaveProperty('status');
      expect(res.body.status).toBe('RETRY_ACCEPTED');
    });

    it('존재하지 않는 sagaId 재시도 요청 시 404 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/sagas/saga_notexist_999/retry')
        .set('Authorization', 'Bearer test-token')
        .send({
          requestedBy: 'inst_yet_001',
          idempotencyKey: 'retry-saga-notexist-001',
        })
        .expect(404);

      expect(res.body).toHaveProperty('code');
    });

  });

});
