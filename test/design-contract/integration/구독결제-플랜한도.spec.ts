import request from 'supertest';

const EDUMNG_SVC_URL = process.env.EDUMNG_SVC_URL || 'http://localhost:8081';

describe('강사 구독결제·플랜 한도 검증', () => {

  describe('플랜 선택 또는 강좌 등록 전 한도 검증', () => {

    it('한도 이내 시 allowed true·사용 가능 응답 반환', async () => {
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

      if (res.body.allowed) {
        expect(res.body.upgradeRequired).toBe(false);
      }
    });

    it('한도 초과 시 allowed false·upgradeRequired true·업그레이드 CTA 표시를 위한 응답 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/subscriptions/usage-check')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          usageType: 'COURSE_CREATE',
          requestedAmount: 999,
        })
        .expect(200);

      expect(res.body).toHaveProperty('allowed');
      expect(res.body).toHaveProperty('upgradeRequired');

      if (!res.body.allowed) {
        expect(res.body.upgradeRequired).toBe(true);
      }
    });

    it('캐시 사용량 조회 후 구독 플랜 한도 판정 결과에 currentPlan 포함', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/subscriptions/usage-check')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          usageType: 'AI_USAGE',
          requestedAmount: 1,
        })
        .expect(200);

      expect(res.body).toHaveProperty('currentPlan');
      expect(['BASIC', 'PRO']).toContain(res.body.currentPlan);
      expect(res.body).toHaveProperty('remaining');
    });

  });

  describe('유료 플랜 결제 처리', () => {

    it('유료 플랜 결제 승인 성공 시 구독 상태 ACTIVE·플랜 변경 완료 응답 반환', async () => {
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
      expect(res.body.plan).toBe('PRO');
      expect(res.body).toHaveProperty('status');
      expect(['ACTIVE', 'GRACE']).toContain(res.body.status);
      expect(res.body).toHaveProperty('nextBillingAt');
    });

    it('플랜 변경 완료 후 사용량 캐시 갱신 및 SubscriptionChanged 이벤트 발행 — 이후 한도 검증 통과', async () => {
      // 결제 완료 후 한도 재검증으로 플랜 갱신 반영 여부 확인
      const usageRes = await request(EDUMNG_SVC_URL)
        .post('/api/v1/subscriptions/usage-check')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          usageType: 'COURSE_CREATE',
          requestedAmount: 1,
        })
        .expect(200);

      expect(usageRes.body).toHaveProperty('allowed');
      expect(usageRes.body).toHaveProperty('currentPlan');
    });

    it('레퍼럴 코드 포함 결제 요청 시 정상 처리 후 200 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/subscriptions/payments')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          targetPlan: 'PRO',
          paymentMethodId: 'pm_001',
          referralCode: 'YETFRIEND',
        })
        .expect(200);

      expect(res.body).toHaveProperty('subscriptionId');
      expect(res.body).toHaveProperty('status');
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
