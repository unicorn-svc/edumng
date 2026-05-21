package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.dto.request.CreateCourseRequest;
import com.unicorn.edumng.edumngsvc.dto.response.AttendanceSessionResponse;
import com.unicorn.edumng.edumngsvc.dto.response.CourseListResponse;
import com.unicorn.edumng.edumngsvc.dto.response.CreateCourseResponse;
import com.unicorn.edumng.edumngsvc.dto.response.GetCourseResponse;

/**
 * 강좌 서비스 인터페이스
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface CourseService {

    /**
     * 강좌·회차·커리큘럼 통합 등록
     *
     * @param request 강좌 생성 요청
     * @return 강좌 생성 응답
     */
    CreateCourseResponse createCourse(CreateCourseRequest request);

    /**
     * 강좌 목록 조회
     *
     * @param instructorId 강사 ID
     * @param status 필터 상태 (open/progress/done, null이면 전체)
     * @return 강좌 목록 응답
     */
    CourseListResponse listCourses(String instructorId, String status);

    /**
     * 강좌 단건 조회
     *
     * @param courseId 강좌 ID
     * @return 강좌 상세 응답
     */
    GetCourseResponse getCourse(String courseId);

    /**
     * 회차별 출결 현황 조회
     *
     * @param courseId  강좌 ID
     * @param sessionNo 회차 번호
     * @return 회차 출결 응답
     */
    AttendanceSessionResponse getAttendanceSession(String courseId, int sessionNo);
}
