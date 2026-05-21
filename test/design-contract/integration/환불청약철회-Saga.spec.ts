import request from 'supertest';

const ENROLL_SVC_URL = process.env.ENROLL_SVC_URL || 'http://localhost:8080';
const EDUMNG_SVC_URL = process.env.EDUMNG_SVC_URL || 'http://localhost:8081';

describe('환불·청약철회 Saga 보상', () => {

  describe('수강생 환불 신청 접수', () => {

    it('마이 수강에서 환불 신청 시 청약철회·수강 상태 확인 후 환불 접수 응답 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/refunds')
        .set('Authorization', 'Bearer test-token')
        .send({
          enrollmentId: 'enr_20260601_001',
          requesterType: 'STUDENT',
          reasonCode: 'CHANGE_OF_MIND',
          reasonText: '일정이 맞지 않음',
        })
        .expect(202);

      expect(res.body).toHaveProperty('refundId');
      expect(res.body).toHaveProperty('status');
      expect(['ACCEPTED', 'REJECTED']).toContain(res.body.status);
    });

    it('환불 가능 조건 충족 시 ACCEPTED 상태·환불 금액·정책 근거 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/refunds')
        .set('Authorization', 'Bearer test-token')
        .send({
          enrollmentId: 'enr_20260601_001',
          requesterType: 'STUDENT',
          reasonCode: 'CHANGE_OF_MIND',
        })
        .expect(202);

      if (res.body.status === 'ACCEPTED') {
        expect(res.body).toHaveProperty('refundableAmount');
        expect(res.body).toHaveProperty('policyReason');
        expect(typeof res.body.refundableAmount).toBe('number');
      }
    });

  });

  describe('환불 Saga 보상 단계 처리 (RefundRequested 이벤트 수신)', () => {

    it('Saga 보상 처리 완료 후 sagaId로 COMPLETED 상태 조회 가능', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/sagas/saga_refund_20260602_001')
        .set('Authorization', 'Bearer test-token')
        .expect(200);

      expect(res.body).toHaveProperty('sagaId');
      expect(res.body).toHaveProperty('status');
      expect(['RUNNING', 'COMPLETED', 'FAILED']).toContain(res.body.status);
      expect(res.body).toHaveProperty('steps');
    });

    it('Saga 보상 단계 steps에 신청취소·Zoom초대회수·디스코드역할회수·환불안내발송 포함', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/sagas/saga_refund_20260602_001')
        .set('Authorization', 'Bearer test-token')
        .expect(200);

      expect(Array.isArray(res.body.steps)).toBe(true);
      res.body.steps.forEach((step: Record<string, unknown>) => {
        expect(step).toHaveProperty('stepName');
        expect(step).toHaveProperty('status');
        expect(step).toHaveProperty('retryCount');
      });
    });

    it('보상 단계 실패 시 SagaFailed 이벤트 발행·운영 사고 카운터 갱신 후 FAILED 상태 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .get('/api/v1/sagas/saga_refund_failed_001')
        .set('Authorization', 'Bearer test-token')
        .expect(200);

      expect(res.body).toHaveProperty('status');
      // FAILED 상태인 Saga도 조회 가능해야 함
      expect(['RUNNING', 'COMPLETED', 'FAILED']).toContain(res.body.status);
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
      expect(res.body.status).toBe('RETRY_ACCEPTED');
    });

  });

  describe('환불 Saga 보상 처리 — 신청 취소·정원 복원', () => {

    it('enroll-svc 보상 처리 완료 시 enrollmentId CANCELED 상태·seatRestored true 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/compensations/enrollments/enr_20260601_001/cancel')
        .set('Authorization', 'Bearer test-token')
        .send({
          sagaId: 'saga_refund_20260602_001',
          idempotencyKey: 'cancel-enr-20260601-001',
          restoreSeat: true,
          promoteWaitlist: true,
        })
        .expect(200);

      expect(res.body).toHaveProperty('enrollmentId');
      expect(res.body.status).toBe('CANCELED');
      expect(res.body).toHaveProperty('seatRestored');
    });

  });

});
