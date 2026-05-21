package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.common.security.UserPrincipal;
import com.unicorn.edumng.edumngsvc.dto.request.CreateCourseRequest;
import com.unicorn.edumng.edumngsvc.dto.response.AttendanceSessionResponse;
import com.unicorn.edumng.edumngsvc.dto.response.CourseListResponse;
import com.unicorn.edumng.edumngsvc.dto.response.CreateCourseResponse;
import com.unicorn.edumng.edumngsvc.dto.response.GetCourseResponse;
import com.unicorn.edumng.edumngsvc.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 강좌 컨트롤러
 *
 * <p>강좌 생성 및 관리를 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "Course", description = "강좌 관리 API")
@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @Operation(summary = "강좌 목록 조회", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping
    public ApiResponse<CourseListResponse> listCourses(
            @RequestParam(required = false) String status,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(courseService.listCourses(principal.userId(), status));
    }

    /**
     * 강좌 생성
     *
     * @param request 강좌 생성 요청
     * @return 생성된 강좌 정보
     */
    @Operation(summary = "강좌 생성", description = "신규 강좌를 생성하고 회차를 등록한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CreateCourseResponse> createCourse(
            @Valid @RequestBody CreateCourseRequest request) {
        log.info("강좌 생성 요청: instructorId={}, title={}", request.getInstructorId(), request.getTitle());
        CreateCourseResponse response = courseService.createCourse(request);
        return ApiResponse.ok(response);
    }

    @Operation(summary = "강좌 단건 조회", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/{courseId}")
    public ApiResponse<GetCourseResponse> getCourse(@PathVariable String courseId) {
        return ApiResponse.ok(courseService.getCourse(courseId));
    }

    @Operation(summary = "회차별 출결 현황 조회", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/{courseId}/sessions/{sessionNo}/attendance")
    public ApiResponse<AttendanceSessionResponse> getAttendanceSession(
            @PathVariable String courseId,
            @PathVariable int sessionNo) {
        return ApiResponse.ok(courseService.getAttendanceSession(courseId, sessionNo));
    }
}
