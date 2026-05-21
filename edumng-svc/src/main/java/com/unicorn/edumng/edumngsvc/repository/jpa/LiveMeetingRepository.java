package com.unicorn.edumng.edumngsvc.repository.jpa;

import com.unicorn.edumng.edumngsvc.repository.entity.LiveMeetingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Zoom 라이브 미팅 JPA 리포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface LiveMeetingRepository extends JpaRepository<LiveMeetingEntity, String> {

    /**
     * Zoom 미팅 번호로 조회
     */
    Optional<LiveMeetingEntity> findByZoomMeetingNo(String zoomMeetingNo);

    /**
     * 강좌별 미팅 목록 조회
     */
    List<LiveMeetingEntity> findByCourseId(String courseId);
}
