package com.unicorn.edumng.edumngsvc.repository.jpa;

import com.unicorn.edumng.edumngsvc.repository.entity.SubscriptionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 구독 JPA 리포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface SubscriptionRepository extends JpaRepository<SubscriptionEntity, String> {

    /**
     * 강사별 활성 구독 조회
     */
    Optional<SubscriptionEntity> findFirstByInstructorIdAndStatusIn(
            String instructorId, java.util.List<String> statuses);
}
