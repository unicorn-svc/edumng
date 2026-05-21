package com.unicorn.edumng.enrollsvc.biz.usecase.out;

import com.unicorn.edumng.enrollsvc.biz.domain.Enrollment;
import com.unicorn.edumng.enrollsvc.biz.domain.EnrollmentSummary;

import java.util.List;
import java.util.Optional;

/**
 * 수강신청 조회 아웃바운드 UseCase
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface EnrollmentReader {

    /**
     * 신청 ID로 수강신청을 조회한다.
     *
     * @param enrollmentId 신청 ID
     * @return 수강신청 (없으면 empty)
     */
    Optional<Enrollment> findById(String enrollmentId);

    /**
     * 강좌의 활성 신청 수를 조회한다.
     *
     * @param courseId 강좌 ID
     * @return 활성 신청 수 (RESERVED + CONFIRMED)
     */
    int countActiveByCoursId(String courseId);

    /**
     * 강좌의 대기열 첫 번째 신청을 조회한다.
     *
     * @param courseId 강좌 ID
     * @return 대기열 첫 번째 신청 (없으면 empty)
     */
    Optional<Enrollment> findFirstWaitlistedByCourseId(String courseId);

    /**
     * 강좌의 신청 요약을 조회한다 (CQRS Read Model).
     *
     * @param courseId 강좌 ID
     * @return 신청 요약
     */
    EnrollmentSummary getEnrollmentSummary(String courseId);

    /**
     * 수강생의 전체 신청 목록을 조회한다.
     *
     * @param studentId 수강생 ID
     * @return 신청 목록
     */
    List<Enrollment> findByStudentId(String studentId);
}
