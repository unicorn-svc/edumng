package com.unicorn.edumng.edumngsvc.domain;

import lombok.Builder;
import lombok.Getter;

/**
 * Zoom 라이브 미팅 도메인 모델
 *
 * <p>회차별 Zoom 미팅 정보를 표현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class LiveMeeting {

    private String meetingId;
    private String courseId;
    private String sessionId;
    private String zoomMeetingNo;
    private String joinUrl;
    private String inviteStatus;

    /**
     * Zoom 초대 발급 상태 전환
     */
    public LiveMeeting markIssued(String zoomMeetingNo, String joinUrl) {
        return LiveMeeting.builder()
                .meetingId(this.meetingId)
                .courseId(this.courseId)
                .sessionId(this.sessionId)
                .zoomMeetingNo(zoomMeetingNo)
                .joinUrl(joinUrl)
                .inviteStatus("ISSUED")
                .build();
    }

    /**
     * Zoom 초대 회수 상태 전환
     */
    public LiveMeeting revoke() {
        return LiveMeeting.builder()
                .meetingId(this.meetingId)
                .courseId(this.courseId)
                .sessionId(this.sessionId)
                .zoomMeetingNo(this.zoomMeetingNo)
                .joinUrl(this.joinUrl)
                .inviteStatus("REVOKED")
                .build();
    }
}
