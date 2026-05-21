package com.unicorn.edumng.edumngsvc.repository.jpa;

import com.unicorn.edumng.edumngsvc.repository.entity.AttendanceRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 출결 기록 JPA 리포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface AttendanceRepository extends JpaRepository<AttendanceRecordEntity, String> {

    /**
     * 강좌·수강생별 출결 기록 조회
     */
    List<AttendanceRecordEntity> findByCourseIdAndStudentId(String courseId, String studentId);

    /**
     * 강좌별 수강생 고유 참여 횟수 조회
     */
    @Query("SELECT COUNT(DISTINCT a.studentId) FROM AttendanceRecordEntity a WHERE a.courseId = :courseId")
    int countDistinctStudentsByCourseId(@Param("courseId") String courseId);

    /**
     * 강좌·수강생별 참여 횟수 조회 (출석률 계산용)
     */
    @Query("SELECT COUNT(a) FROM AttendanceRecordEntity a WHERE a.courseId = :courseId AND a.studentId = :studentId")
    int countByCourseIdAndStudentId(@Param("courseId") String courseId, @Param("studentId") String studentId);

    /**
     * 강좌·회차별 출결 기록 전체 조회
     */
    List<AttendanceRecordEntity> findByCourseIdAndSessionId(String courseId, String sessionId);

    /**
     * 강좌별 30분 이상 참여(출석+지각) 기록 수
     */
    @Query("SELECT COUNT(a) FROM AttendanceRecordEntity a WHERE a.courseId = :courseId AND a.minutes >= 30")
    long countPresentLate(@Param("courseId") String courseId);

    /**
     * 강좌별 전체 출결 기록 수
     */
    long countByCourseId(String courseId);
}
