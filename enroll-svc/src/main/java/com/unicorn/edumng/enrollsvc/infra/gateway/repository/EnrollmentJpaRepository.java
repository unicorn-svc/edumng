package com.unicorn.edumng.enrollsvc.infra.gateway.repository;

import com.unicorn.edumng.enrollsvc.infra.gateway.entity.EnrollmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 수강신청 JPA 레포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface EnrollmentJpaRepository extends JpaRepository<EnrollmentEntity, String> {

    /**
     * 강좌의 활성 신청 수 조회 (RESERVED + CONFIRMED)
     */
    @Query("SELECT COUNT(e) FROM EnrollmentEntity e WHERE e.courseId = :courseId AND e.status IN ('RESERVED', 'CONFIRMED')")
    int countActiveByCourseId(@Param("courseId") String courseId);

    /**
     * 강좌의 대기열 첫 번째 신청 조회 (예약 시각 기준 오름차순)
     */
    @Query("SELECT e FROM EnrollmentEntity e WHERE e.courseId = :courseId AND e.status = 'WAITLISTED' ORDER BY e.reservedAt ASC")
    List<EnrollmentEntity> findWaitlistedByCourseIdOrderByReservedAt(@Param("courseId") String courseId);

    /**
     * 강좌별 상태별 수 집계
     */
    @Query("SELECT e.status, COUNT(e) FROM EnrollmentEntity e WHERE e.courseId = :courseId GROUP BY e.status")
    List<Object[]> countByCourseIdGroupByStatus(@Param("courseId") String courseId);

    /**
     * 수강생 전체 신청 목록
     */
    List<EnrollmentEntity> findByStudentId(String studentId);
}
