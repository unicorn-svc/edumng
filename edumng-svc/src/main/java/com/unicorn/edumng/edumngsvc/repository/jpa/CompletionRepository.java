package com.unicorn.edumng.edumngsvc.repository.jpa;

import com.unicorn.edumng.edumngsvc.repository.entity.CompletionResultEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 수료 결과 JPA 리포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface CompletionRepository extends JpaRepository<CompletionResultEntity, String> {

    /**
     * 강좌별 수료 결과 목록 조회
     */
    List<CompletionResultEntity> findByCourseId(String courseId);

    /**
     * 강좌별 수료 상태 카운트 조회
     */
    @Query("SELECT c.status, COUNT(c) FROM CompletionResultEntity c WHERE c.courseId = :courseId GROUP BY c.status")
    List<Object[]> countByCourseIdGroupByStatus(@Param("courseId") String courseId);
}
