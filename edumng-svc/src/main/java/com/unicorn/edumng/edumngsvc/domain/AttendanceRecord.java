package com.unicorn.edumng.edumngsvc.domain;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

/**
 * 출결 기록 도메인 모델
 *
 * <p>회차별 수강생 Zoom 참여 기록을 표현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class AttendanceRecord {

    private String attendanceId;
    private String courseId;
    private String sessionId;
    private String studentId;
    private OffsetDateTime joinedAt;
    private OffsetDateTime leftAt;
    private int minutes;

    /**
     * 참여 시간(분) 계산
     */
    public int calculateMinutes() {
        if (joinedAt != null && leftAt != null) {
            long seconds = java.time.Duration.between(joinedAt, leftAt).getSeconds();
            return (int) (seconds / 60);
        }
        return this.minutes;
    }
}
