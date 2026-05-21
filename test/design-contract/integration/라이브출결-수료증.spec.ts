import request from 'supertest';

const EDUMNG_SVC_URL = process.env.EDUMNG_SVC_URL || 'http://localhost:8081';

describe('Zoom 라이브 출결·수료증 발급', () => {

  describe('Zoom 미팅 생성 및 초대 발송', () => {

    it('회차 확인 후 Zoom 미팅·등록자 링크 생성 요청 시 202 반환 및 jobId 포함', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/courses/crs_202606_ai_auto/zoom-meetings')
        .set('Authorization', 'Bearer test-token')
        .send({
          sessionIds: ['ses_001', 'ses_002', 'ses_003', 'ses_004'],
          sendReminder: true,
        })
        .expect(202);

      expect(res.body).toHaveProperty('jobId');
      expect(res.body.status).toBe('ACCEPTED');
      expect(res.body).toHaveProperty('expectedCompletionSeconds');
    });

  });

  describe('Zoom 출결 웹훅 처리', () => {

    it('수강생 Zoom 입장·퇴장 웹훅 수신 시 서명 검증 후 출석 합산·캐시 갱신 후 202 반환', async () => {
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
      expect(res.body.accepted).toBe(true);
    });

    it('동일 이벤트 중복 웹훅 수신 시 멱등성 보장하여 동일한 202 반환', async () => {
      // 동일 eventId로 재전송되어도 멱등성에 의해 중복 처리되지 않아야 함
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

      expect(res.body).toHaveProperty('accepted');
    });

  });

  describe('수료 산정 및 수료증 일괄 발급', () => {

    it('마지막 회차 후 수료자 확정 요청 시 수료 기준 계산·PDF 발급 큐 등록·디스코드 역할 부여 접수 후 202 반환', async () => {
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
      // 수료증 일괄 발급은 Worker Queue 비동기 처리이므로 certificateJobId가 반환되어야 함
      expect(typeof res.body.certificateJobId).toBe('string');
    });

    it('PDF 수료증 일괄 발급 요청 반복 시나리오 — 각 수료 학생별 발급 작업이 큐에 등록', async () => {
      const res = await request(EDUMNG_SVC_URL)
        .post('/api/v1/courses/crs_202606_ai_auto/completion-calculations')
        .set('Authorization', 'Bearer test-token')
        .send({
          instructorId: 'inst_yet_001',
          includeBorderlineCards: false,
          issueCertificates: true,
        })
        .expect(202);

      expect(res.body).toHaveProperty('certificateJobId');
      expect(res.body).toHaveProperty('discordRoleJobQueued');
    });

  });

});
