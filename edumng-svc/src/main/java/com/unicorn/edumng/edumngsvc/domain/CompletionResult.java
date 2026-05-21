package com.unicorn.edumng.edumngsvc.domain;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 수료 결과 도메인 모델
 *
 * <p>수강생의 강좌 수료 판정 결과를 표현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class CompletionResult {

    private String completionId;
    private String courseId;
    private String studentId;

    /** 수료 상태: COMPLETED / BORDERLINE / NOT_COMPLETED */
    private String status;

    /** 출석률 (0.0 ~ 1.0) */
    private BigDecimal attendanceRate;

    private String certificateJobId;
    private OffsetDateTime calculatedAt;

    /**
     * 수료 확정 판정
     *
     * @param minAttendanceRate 최소 출석률
     * @return 수료 상태 문자열
     */
    public static String judge(BigDecimal attendanceRate, BigDecimal minAttendanceRate) {
        if (attendanceRate.compareTo(minAttendanceRate) >= 0) {
            return "COMPLETED";
        }
        BigDecimal borderlineThreshold = minAttendanceRate.subtract(new BigDecimal("0.10"));
        if (attendanceRate.compareTo(borderlineThreshold) >= 0) {
            return "BORDERLINE";
        }
        return "NOT_COMPLETED";
    }
}
