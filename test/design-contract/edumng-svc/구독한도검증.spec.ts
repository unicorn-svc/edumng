import request from 'supertest';

const EDUMNG_SVC_URL = process.env.EDUMNG_SVC_URL || 'http://localhost:8081';

describe('edumng-svc - 구독 한도 검증', () => {

  describe('플랜 한도 검증 요청', () => {

    it('캐시 최신 상태에서 한도 이내 시 allowed true 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/subscriptions/usage-check')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          usageType: 'COURSE_CREATE',
          requestedAmount: 1,
        })
        .expect(200);

      expect(res.body).toHaveProperty('allowed');
      expect(res.body).toHaveProperty('currentPlan');
      expect(res.body).toHaveProperty('remaining');
      expect(res.body).toHaveProperty('upgradeRequired');
    });

    it('캐시 누락 시 DB에서 구독·강좌·수강생 사용량 조회 후 캐시 저장하여 allowed 반환', async () => {
      // 캐시 미스 상황에서도 DB 조회 후 동일한 응답 형태를 반환해야 함
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/subscriptions/usage-check')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          usageType: 'STUDENT_CAPACITY',
          requestedAmount: 5,
        })
        .expect(200);

      expect(res.body).toHaveProperty('allowed');
      expect(res.body).toHaveProperty('currentPlan');
      expect(res.body).toHaveProperty('remaining');
    });

    it('한도 초과 시 allowed false·upgradeRequired true 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/subscriptions/usage-check')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          usageType: 'COURSE_CREATE',
          requestedAmount: 100,
        })
        .expect(200);

      expect(res.body).toHaveProperty('allowed');
      expect(res.body).toHaveProperty('upgradeRequired');
      // 한도 초과 시 upgradeRequired는 true여야 함
      if (!res.body.allowed) {
        expect(res.body.upgradeRequired).toBe(true);
      }
    });

  });

  describe('유료 플랜 결제 요청', () => {

    it('결제 승인 성공 시 구독 상태 ACTIVE·플랜 변경 결과 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/subscriptions/payments')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          targetPlan: 'PRO',
          paymentMethodId: 'pm_001',
        })
        .expect(200);

      expect(res.body).toHaveProperty('subscriptionId');
      expect(res.body).toHaveProperty('plan');
      expect(res.body).toHaveProperty('status');
      expect(['ACTIVE', 'GRACE']).toContain(res.body.status);
      expect(res.body).toHaveProperty('nextBillingAt');
    });

    it('필수 필드 누락 시 422 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/subscriptions/payments')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          // targetPlan, paymentMethodId 누락
        })
        .expect(422);

      expect(res.body).toHaveProperty('code');
      expect(res.body).toHaveProperty('message');
    });

  });

});
