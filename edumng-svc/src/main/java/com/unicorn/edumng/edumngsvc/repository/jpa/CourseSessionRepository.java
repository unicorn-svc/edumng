package com.unicorn.edumng.edumngsvc.repository.jpa;

import com.unicorn.edumng.edumngsvc.repository.entity.CourseSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 강좌 회차 JPA 리포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface CourseSessionRepository extends JpaRepository<CourseSessionEntity, String> {

    /**
     * 강좌별 회차 목록 조회 (회차 번호 순)
     */
    List<CourseSessionEntity> findByCourseIdOrderBySessionNoAsc(String courseId);

    /**
     * 강좌별 회차 수 조회
     */
    int countByCourseId(String courseId);

    /**
     * 이미 시작된 회차 중 가장 최근 회차 1건 (currentSession 계산용)
     */
    Optional<CourseSessionEntity> findTopByCourseIdAndStartsAtBeforeOrderBySessionNoDesc(
            String courseId, OffsetDateTime now);
}
