package com.unicorn.edumng.enrollsvc.infra.gateway.repository;

import com.unicorn.edumng.enrollsvc.infra.gateway.entity.PaymentMatchEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 입금 매칭 JPA 레포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface PaymentMatchJpaRepository extends JpaRepository<PaymentMatchEntity, String> {

    /**
     * 강좌의 매칭 목록 조회 (enrollment_id 경유)
     */
    @Query("SELECT p FROM PaymentMatchEntity p WHERE p.enrollmentId IN " +
            "(SELECT e.enrollmentId FROM EnrollmentEntity e WHERE e.courseId = :courseId)")
    List<PaymentMatchEntity> findByCourseId(@Param("courseId") String courseId);

    /**
     * 강좌의 매칭 목록 상태 필터 조회
     */
    @Query("SELECT p FROM PaymentMatchEntity p WHERE p.enrollmentId IN " +
            "(SELECT e.enrollmentId FROM EnrollmentEntity e WHERE e.courseId = :courseId) AND p.status = :status")
    List<PaymentMatchEntity> findByCourseIdAndStatus(@Param("courseId") String courseId,
                                                      @Param("status") String status);

    /**
     * 거래 ID 존재 여부
     */
    boolean existsByTransactionId(String transactionId);
}
