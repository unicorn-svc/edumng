import request from 'supertest';

const EDUMNG_SVC_URL = process.env.EDUMNG_SVC_URL || 'http://localhost:8081';

describe('edumng-svc - 라이브 출결 수료', () => {

  describe('Zoom 미팅 생성 요청', () => {

    it('회차별 Zoom 미팅·입장 링크 생성 요청 시 202 반환 및 jobId 포함', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/courses/crs_202606_ai_auto/zoom-meetings')
        .set('Authorization', 'Bearer test-token')
        .send({
          sessionIds: ['ses_001', 'ses_002'],
          sendReminder: true,
        })
        .expect(202);

      expect(res.body).toHaveProperty('jobId');
      expect(res.body).toHaveProperty('status');
      expect(res.body.status).toBe('ACCEPTED');
      expect(res.body).toHaveProperty('expectedCompletionSeconds');
    });

    it('존재하지 않는 courseId로 Zoom 미팅 생성 요청 시 404 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/courses/crs_notexist_999/zoom-meetings')
        .set('Authorization', 'Bearer test-token')
        .send({
          sessionIds: ['ses_001'],
        })
        .expect(404);

      expect(res.body).toHaveProperty('code');
    });

  });

  describe('Zoom 출결 웹훅 수신', () => {

    it('서명 검증 성공·출석 합산 처리 시 웹훅 접수 202 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/webhooks/zoom/attendance')
        .set('X-Zoom-Signature', 'v0=9d91test')
        .send({
          eventId: 'zoom_evt_001',
          meetingId: '987654321',
          participantEmail: 'student@example.com',
          joinedAt: '2026-06-10T20:01:00+09:00',
          leftAt: '2026-06-10T21:58:00+09:00',
        })
        .expect(202);

      expect(res.body).toHaveProperty('inboxId');
      expect(res.body).toHaveProperty('accepted');
      expect(res.body.accepted).toBe(true);
    });

    it('Zoom 서명 검증 실패 시 401 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/webhooks/zoom/attendance')
        .set('X-Zoom-Signature', 'v0=invalid')
        .send({
          eventId: 'zoom_evt_fake',
          meetingId: '111111111',
          participantEmail: 'fake@example.com',
          joinedAt: '2026-06-10T20:01:00+09:00',
          leftAt: '2026-06-10T21:00:00+09:00',
        })
        .expect(401);

      expect(res.body).toHaveProperty('code');
    });

  });

  describe('수료 산정 요청', () => {

    it('출결 기준 충족 수강생 수료 산정 후 수료증 발급 접수 시 202 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/courses/crs_202606_ai_auto/completion-calculations')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          includeBorderlineCards: true,
          issueCertificates: true,
        })
        .expect(202);

      expect(res.body).toHaveProperty('calculationId');
      expect(res.body).toHaveProperty('completedCount');
      expect(res.body).toHaveProperty('borderlineCount');
      expect(res.body).toHaveProperty('certificateJobId');
      expect(res.body).toHaveProperty('discordRoleJobQueued');
    });

    it('존재하지 않는 강좌 수료 산정 요청 시 404 반환', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/courses/crs_notexist_999/completion-calculations')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          issueCertificates: true,
        })
        .expect(404);

      expect(res.body).toHaveProperty('code');
    });

  });

});
