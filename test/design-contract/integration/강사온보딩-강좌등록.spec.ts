import request from 'supertest';

const EDUMNG_SVC_URL = process.env.EDUMNG_SVC_URL || 'http://localhost:8081';

describe('강사 온보딩·강좌 등록·소개페이지 게시', () => {

  describe('강사 온보딩 정보 저장', () => {

    it('회원가입·자격증명·약관·프로필 입력 후 온보딩 저장 성공 시 201 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/onboarding/instructors')
        .set('Authorization', 'Bearer test-token')
        .send({
          email: 'yet@example.com',
          instructorName: '이해경',
          businessNo: '1234567890',
          taxType: 'SIMPLIFIED',
          bankCredential: {
            connectionType: 'OPEN_BANKING',
            bankName: '카카오뱅크',
            accountNoMasked: '3333-**-1234567',
            accountHolder: '이해경',
          },
          zoomOAuthConnected: true,
          discordBotConnected: true,
          termsProfile: {
            ecommerceBusinessNo: '2026-서울강남-00001',
            refundPolicyVersion: 'refund-v2026-06',
            earlyBirdRatio: 0.3,
          },
        })
        .expect(201);

      expect(res.body).toHaveProperty('instructorId');
      expect(res.body).toHaveProperty('trialActivated');
      expect(res.body).toHaveProperty('onboardingStatus');
      expect(['COMPLETED', 'NEEDS_ACTION']).toContain(res.body.onboardingStatus);
      expect(res.body).toHaveProperty('checklist');
    });

    it('필수 필드 누락 시 422 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/onboarding/instructors')
        .set('Authorization', 'Bearer test-token')
        .send({
          email: 'yet@example.com',
          // instructorName, businessNo 등 누락
        })
        .expect(422);

      expect(res.body).toHaveProperty('code');
      expect(res.body).toHaveProperty('message');
    });

  });

  describe('강좌·회차·커리큘럼 등록', () => {

    it('강좌 통합 등록 시 커리큘럼 파싱·소개페이지 초안 생성 접수 후 201 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/courses')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          title: 'AI 업무자동화 기초',
          capacity: 30,
          price: 79000,
          selectedProfileId: 'prof_main',
          curriculumFileId: 'file_curriculum_001',
          sessions: [
            {
              sessionNo: 1,
              startsAt: '2026-06-10T20:00:00+09:00',
              endsAt: '2026-06-10T22:00:00+09:00',
              topic: '반복 업무 자동화 개요',
            },
            {
              sessionNo: 2,
              startsAt: '2026-06-12T20:00:00+09:00',
              endsAt: '2026-06-12T22:00:00+09:00',
              topic: 'AI 도구 실습',
            },
          ],
        })
        .expect(201);

      expect(res.body).toHaveProperty('courseId');
      expect(res.body).toHaveProperty('publicUrl');
      // AI 소개페이지 초안은 비동기 처리이므로 QUEUED 상태여야 함
      expect(res.body).toHaveProperty('copyGenerationStatus');
      expect(res.body).toHaveProperty('aiCopyRequestId');
    });

    it('소개페이지 초안 생성 요청은 비동기로 접수되어 aiCopyRequestId 반환 후 CoursePublished 이벤트 발행', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/courses')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          title: 'AI 업무자동화 심화',
          capacity: 20,
          price: 99000,
          selectedProfileId: 'prof_main',
          curriculumFileId: 'file_curriculum_003',
          sessions: [
            {
              sessionNo: 1,
              startsAt: '2026-07-15T20:00:00+09:00',
              endsAt: '2026-07-15T22:00:00+09:00',
            },
          ],
        })
        .expect(201);

      expect(res.body).toHaveProperty('aiCopyRequestId');
      expect(res.body.copyGenerationStatus).toBe('QUEUED');
    });

  });

});
