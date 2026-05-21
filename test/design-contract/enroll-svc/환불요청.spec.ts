import request from 'supertest';

const ENROLL_SVC_URL = process.env.ENROLL_SVC_URL || 'http://localhost:8080';

describe('enroll-svc - 환불 요청', () => {

  describe('환불 조건 판정 및 요청 접수', () => {

    it('환불 가능 시 환불 요청 저장 후 ACCEPTED 상태와 환불 금액 반환', async () => {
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
      expect(res.body.status).toBe('ACCEPTED');
      expect(res.body).toHaveProperty('refundableAmount');
      expect(res.body).toHaveProperty('policyReason');
    });

    it('환불 불가 시 거절 사유 포함하여 REJECTED 상태 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/refunds')
        .set('Authorization', 'Bearer test-token')
        .send({
          enrollmentId: 'enr_20260601_002',
          requesterType: 'STUDENT',
          reasonCode: 'CHANGE_OF_MIND',
        })
        .expect(202);

      expect(res.body).toHaveProperty('status');
      expect(res.body.status).toBe('REJECTED');
      expect(res.body).toHaveProperty('policyReason');
    });

    it('필수 필드 누락 시 422 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/refunds')
        .set('Authorization', 'Bearer test-token')
        .send({
          enrollmentId: 'enr_20260601_001',
          // requesterType, reasonCode 누락
        })
        .expect(422);

      expect(res.body).toHaveProperty('code');
      expect(res.body).toHaveProperty('message');
    });

  });

  describe('환불 Saga 보상 처리 (신청 취소·정원 복원)', () => {

    it('환불 Saga 보상 요청 시 신청 CANCELED 상태와 좌석 복원 결과 반환', async () => {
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
      expect(res.body).toHaveProperty('status');
      expect(res.body.status).toBe('CANCELED');
      expect(res.body).toHaveProperty('seatRestored');
    });

    it('이미 취소된 신청에 중복 보상 요청 시 409 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/compensations/enrollments/enr_20260601_001/cancel')
        .set('Authorization', 'Bearer test-token')
        .send({
          sagaId: 'saga_refund_20260602_001',
          idempotencyKey: 'cancel-enr-20260601-001-dup',
          restoreSeat: true,
          promoteWaitlist: false,
        })
        .expect(409);

      expect(res.body).toHaveProperty('code');
    });

  });

});
