package com.unicorn.edumng.edumngsvc.repository.entity;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import com.unicorn.edumng.edumngsvc.domain.LiveMeeting;
import jakarta.persistence.*;
import lombok.*;

/**
 * Zoom 라이브 미팅 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "live_meeting", schema = "edumng_svc")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LiveMeetingEntity extends BaseTimeEntity {

    @Id
    @Column(name = "meeting_id", length = 40)
    private String meetingId;

    @Column(name = "course_id", length = 40, nullable = false)
    private String courseId;

    @Column(name = "session_id", length = 40, nullable = false)
    private String sessionId;

    @Column(name = "zoom_meeting_no", length = 80, nullable = false)
    private String zoomMeetingNo;

    @Column(name = "join_url", length = 500, nullable = false)
    private String joinUrl;

    @Column(name = "invite_status", length = 20, nullable = false)
    private String inviteStatus;

    /**
     * 도메인 객체로 변환
     */
    public LiveMeeting toDomain() {
        return LiveMeeting.builder()
                .meetingId(meetingId)
                .courseId(courseId)
                .sessionId(sessionId)
                .zoomMeetingNo(zoomMeetingNo)
                .joinUrl(joinUrl)
                .inviteStatus(inviteStatus)
                .build();
    }

    /**
     * 도메인 객체에서 엔티티 생성
     */
    public static LiveMeetingEntity fromDomain(LiveMeeting domain) {
        return LiveMeetingEntity.builder()
                .meetingId(domain.getMeetingId())
                .courseId(domain.getCourseId())
                .sessionId(domain.getSessionId())
                .zoomMeetingNo(domain.getZoomMeetingNo() != null ? domain.getZoomMeetingNo() : "")
                .joinUrl(domain.getJoinUrl() != null ? domain.getJoinUrl() : "")
                .inviteStatus(domain.getInviteStatus())
                .build();
    }
}
