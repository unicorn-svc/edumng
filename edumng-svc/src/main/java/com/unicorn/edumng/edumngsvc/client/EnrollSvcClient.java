package com.unicorn.edumng.edumngsvc.client;

import com.unicorn.edumng.edumngsvc.client.dto.EnrollmentSummaryResponse;

/**
 * enroll-svc 클라이언트 인터페이스
 *
 * <p>enroll-svc의 수강신청 집계 엔드포인트 호출 계약을 정의한다.</p>
 * <p>장애 시 0으로 채워진 기본 응답을 반환한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface EnrollSvcClient {

    /**
     * 강좌의 수강신청 현황 집계를 조회한다.
     *
     * <p>enroll-svc GET /api/v1/courses/{courseId}/enrollment-summary 호출.
     * 타임아웃(2s) 또는 장애 시 0으로 채워진 기본 응답을 반환한다.</p>
     *
     * @param courseId 강좌 ID
     * @return 수강신청 집계 (reservedCount, confirmedCount, waitlistCount 등)
     */
    EnrollmentSummaryResponse getEnrollmentSummary(String courseId);
}
