import request from 'supertest';

const ENROLL_SVC_URL = process.env.ENROLL_SVC_URL || 'http://localhost:8080';

describe('enroll-svc - 수강신청 접수', () => {

  describe('수강 신청 요청 처리', () => {

    it('동의 검증 통과·좌석 점유 성공 시 신청 접수 완료 후 201 반환', async () => {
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
      expect(['RESERVED', 'WAITLISTED']).toContain(res.body.status);
    });

    it('동의 항목 누락 시 422 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/enrollments')
        .set('Authorization', 'Bearer test-token')
        .send({
          courseId: 'crs_202606_ai_auto',
          studentName: '김수강',
          studentEmail: 'student@example.com',
          depositorName: '김수강',
          agreements: {
            privacyRequired: false,
            refundPolicy: true,
            liveRecording: true,
          },
        })
        .expect(422);

      expect(res.body).toHaveProperty('code');
      expect(res.body).toHaveProperty('message');
    });

    it('정원 초과로 좌석 점유 불가 시 대기열 순번 부여 후 WAITLISTED 상태 반환', async () => {
      const res = await request(ENROLL_SVC_URL)
        .post('/api/v1/enrollments')
        .set('Authorization', 'Bearer test-token')
        .send({
          courseId: 'crs_202606_ai_auto',
          studentName: '대기수강',
          studentEmail: 'waitlist@example.com',
          depositorName: '대기수강',
          agreements: {
            privacyRequired: true,
            refundPolicy: true,
            liveRecording: true,
          },
        })
        .expect(201);

      expect(res.body).toHaveProperty('enrollmentId');
      expect(res.body.status).toBe('WAITLISTED');
    });

    it('이미 신청한 수강생이 중복 신청 시 409 반환', async () => {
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
        .expect(409);

      expect(res.body).toHaveProperty('code');
    });

  });

});
