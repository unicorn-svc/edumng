package com.unicorn.edumng.edumngsvc.repository.jpa;

import com.unicorn.edumng.edumngsvc.repository.entity.CourseEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 강좌 JPA 리포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface CourseRepository extends JpaRepository<CourseEntity, String> {

    /**
     * 강사별 강좌 목록 조회
     */
    List<CourseEntity> findByInstructorId(String instructorId);

    /**
     * 강사별 활성 강좌 수 조회 (DRAFT, PUBLISHED)
     */
    @Query("SELECT COUNT(c) FROM CourseEntity c WHERE c.instructorId = :instructorId " +
           "AND c.status IN ('DRAFT', 'PUBLISHED')")
    int countActiveCoursesByInstructorId(@Param("instructorId") String instructorId);
}
