package com.unicorn.edumng.enrollsvc.infra.gateway.repository;

import com.unicorn.edumng.enrollsvc.infra.gateway.entity.RefundEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * 환불 JPA 레포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface RefundJpaRepository extends JpaRepository<RefundEntity, String> {

    /**
     * 신청 ID의 가장 최근 환불 조회
     */
    @Query("SELECT r FROM RefundEntity r WHERE r.enrollmentId = :enrollmentId ORDER BY r.requestedAt DESC")
    Optional<RefundEntity> findLatestByEnrollmentId(@Param("enrollmentId") String enrollmentId);
}
