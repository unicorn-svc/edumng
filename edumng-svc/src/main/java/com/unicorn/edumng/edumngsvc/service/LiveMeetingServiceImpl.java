package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.edumngsvc.dto.request.CreateZoomMeetingsRequest;
import com.unicorn.edumng.edumngsvc.dto.request.ZoomAttendanceWebhookRequest;
import com.unicorn.edumng.edumngsvc.dto.response.CreateZoomMeetingsResponse;
import com.unicorn.edumng.edumngsvc.dto.response.WebhookAcceptedResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.AttendanceRecordEntity;
import com.unicorn.edumng.edumngsvc.repository.entity.LiveMeetingEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.AttendanceRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseSessionRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.LiveMeetingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * 라이브 미팅 서비스 구현체
 *
 * <p>Zoom 미팅 생성 및 출결 웹훅 처리를 담당한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LiveMeetingServiceImpl implements LiveMeetingService {

    private final CourseRepository courseRepository;
    private final CourseSessionRepository courseSessionRepository;
    private final LiveMeetingRepository liveMeetingRepository;
    private final AttendanceRepository attendanceRepository;

    /**
     * 회차별 Zoom 미팅 생성
     *
     * <p>실제 Zoom API 연동은 비동기 처리 — 즉시 ACCEPTED 응답 반환</p>
     */
    @Override
    @Transactional
    public CreateZoomMeetingsResponse createZoomMeetings(String courseId, CreateZoomMeetingsRequest request) {
        log.info("Zoom 미팅 생성 요청: courseId={}, sessions={}", courseId, request.getSessionIds());

        // 강좌 존재 확인
        courseRepository.findById(courseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "강좌를 찾을 수 없습니다: " + courseId));

        String jobId = "zoom_job_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        // 회차별 미팅 엔티티 생성 (READY 상태로 저장, 실제 Zoom API는 비동기)
        request.getSessionIds().forEach(sessionId -> {
            String meetingId = "mtg_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            LiveMeetingEntity meeting = LiveMeetingEntity.builder()
                    .meetingId(meetingId)
                    .courseId(courseId)
                    .sessionId(sessionId)
                    .zoomMeetingNo("")
                    .joinUrl("")
                    .inviteStatus("READY")
                    .build();
            liveMeetingRepository.save(meeting);
        });

        log.info("Zoom 미팅 생성 접수: jobId={}", jobId);

        return CreateZoomMeetingsResponse.builder()
                .jobId(jobId)
                .status("ACCEPTED")
                .expectedCompletionSeconds(30)
                .build();
    }

    /**
     * Zoom 출결 웹훅 처리
     *
     * <p>Zoom 미팅 번호로 세션을 찾아 출결 기록을 저장한다.</p>
     */
    @Override
    @Transactional
    public WebhookAcceptedResponse handleAttendanceWebhook(ZoomAttendanceWebhookRequest request) {
        log.info("Zoom 출결 웹훅 수신: meetingId={}, email={}", request.getMeetingId(), request.getParticipantEmail());

        String inboxId = "ibx_zoom_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        // Zoom 미팅 번호로 미팅 조회
        liveMeetingRepository.findByZoomMeetingNo(request.getMeetingId())
                .ifPresent(meeting -> {
                    // 출결 기록 저장 (참여 시간 계산)
                    int minutes = 0;
                    if (request.getJoinedAt() != null && request.getLeftAt() != null) {
                        long seconds = java.time.Duration.between(request.getJoinedAt(), request.getLeftAt()).getSeconds();
                        minutes = (int) (seconds / 60);
                    }

                    String attendanceId = "att_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
                    // studentId는 이메일로 매핑 (실제 구현에서는 enroll-svc 조회)
                    String studentId = "stu_" + request.getParticipantEmail().hashCode();

                    AttendanceRecordEntity attendance = AttendanceRecordEntity.builder()
                            .attendanceId(attendanceId)
                            .courseId(meeting.getCourseId())
                            .sessionId(meeting.getSessionId())
                            .studentId(studentId)
                            .joinedAt(request.getJoinedAt())
                            .leftAt(request.getLeftAt())
                            .minutes(minutes)
                            .build();
                    attendanceRepository.save(attendance);
                    log.info("출결 기록 저장: attendanceId={}, minutes={}", attendanceId, minutes);
                });

        return WebhookAcceptedResponse.builder()
                .inboxId(inboxId)
                .accepted(true)
                .build();
    }
}
