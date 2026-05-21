package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * 회차별 출결 현황 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class AttendanceSessionResponse {

    private String courseId;
    private String courseTitle;
    private int sessionNo;
    private String scheduledAt;
    private int present;
    private int late;
    private int absent;
    private List<AttendanceRecordDto> records;

    @Getter
    @Builder
    public static class AttendanceRecordDto {
        private String studentId;
        private String adjustedBy;
        /** 0=결석, 1=출석, 2=지각 */
        private int status;
    }
}
