package com.unicorn.edumng.edumngsvc.repository.jpa;

import com.unicorn.edumng.edumngsvc.repository.entity.NotificationRequestEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 알림 요청 JPA 리포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface NotificationRepository extends JpaRepository<NotificationRequestEntity, String> {

    /**
     * 강사별 알림 요청 목록 조회 (최신순)
     */
    List<NotificationRequestEntity> findByInstructorIdOrderByCreatedAtDesc(String instructorId);
}
