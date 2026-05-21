import request from 'supertest';

const EDUMNG_SVC_URL = process.env.EDUMNG_SVC_URL || 'http://localhost:8081';

describe('edumng-svc - 강좌 등록 소개페이지', () => {

  describe('강좌 통합 등록 요청 처리', () => {

    it('약관·프로필 스냅샷 생성·커리큘럼 파싱·소개페이지 초안 생성 요청 성공 시 201 반환', async () => {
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
          ],
          completionPolicy: {
            minAttendanceRate: 0.75,
            allowInstructorOverride: true,
          },
        })
        .expect(201);

      expect(res.body).toHaveProperty('courseId');
      expect(res.body).toHaveProperty('publicUrl');
      expect(res.body).toHaveProperty('curriculumParseStatus');
      expect(res.body).toHaveProperty('copyGenerationStatus');
      expect(res.body).toHaveProperty('aiCopyRequestId');
    });

    it('AI 소개페이지 초안 생성은 비동기 접수되어 copyGenerationStatus가 QUEUED 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/courses')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          title: 'AI 업무자동화 심화',
          capacity: 20,
          price: 99000,
          selectedProfileId: 'prof_main',
          curriculumFileId: 'file_curriculum_002',
          sessions: [
            {
              sessionNo: 1,
              startsAt: '2026-07-10T20:00:00+09:00',
              endsAt: '2026-07-10T22:00:00+09:00',
            },
          ],
        })
        .expect(201);

      expect(res.body).toHaveProperty('copyGenerationStatus');
      expect(res.body.copyGenerationStatus).toBe('QUEUED');
    });

    it('필수 필드 누락 시 422 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/courses')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          // title, capacity, price 등 누락
        })
        .expect(422);

      expect(res.body).toHaveProperty('code');
      expect(res.body).toHaveProperty('message');
    });

    it('동일 강좌 중복 등록 시 409 반환', async () => {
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
            },
          ],
        })
        .expect(409);

      expect(res.body).toHaveProperty('code');
    });

  });

});
