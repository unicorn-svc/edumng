package com.unicorn.edumng.enrollsvc.infra.controller;

import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.enrollsvc.biz.dto.response.StudentProfileResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.GetStudentProfileUseCase;
import com.unicorn.edumng.enrollsvc.infra.controller.dto.StudentListItemDto;
import com.unicorn.edumng.enrollsvc.infra.controller.dto.StudentListResponse;
import com.unicorn.edumng.enrollsvc.infra.gateway.entity.EnrollmentEntity;
import com.unicorn.edumng.enrollsvc.infra.gateway.repository.EnrollmentJpaRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 수강생 프로필 조회 컨트롤러
 *
 * <p>GET /api/v1/students — 수강생 목록 조회</p>
 * <p>GET /api/v1/students/{studentId}/profile — 수강생 프로필 조회</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Tag(name = "Student Profile", description = "수강생 프로필 관리")
@RestController
@RequestMapping("/api/v1/students")
@RequiredArgsConstructor
public class StudentProfileController {

    private final GetStudentProfileUseCase getStudentProfileUseCase;
    private final EnrollmentJpaRepository enrollmentJpaRepository;

    /** 환불 가능 기준일 (RESERVED 상태 기준 N일 이내) */
    private static final int REFUND_DEADLINE_DAYS = 7;

    /**
     * 수강생 목록 조회
     *
     * <p>status, courseId, keyword(이름/이메일) 기준으로 필터링한다.</p>
     *
     * <p>EnrollmentStatus 매핑:</p>
     * <ul>
     *   <li>RESERVED → pending-payment</li>
     *   <li>CONFIRMED → progress</li>
     *   <li>CANCELED → refund</li>
     *   <li>WAITLISTED → pending-payment</li>
     * </ul>
     */
    @Operation(summary = "수강생 목록 조회",
               description = "status·courseId·keyword 파라미터로 필터링한 수강생 목록을 반환한다.")
    @GetMapping
    public ResponseEntity<ApiResponse<StudentListResponse>> listStudents(
            @Parameter(description = "수강 상태 필터 (progress|completed|refund|pending-payment)")
            @RequestParam(required = false) String status,
            @Parameter(description = "강좌 ID 필터")
            @RequestParam(required = false) String courseId,
            @Parameter(description = "이름 또는 이메일 키워드 검색")
            @RequestParam(required = false) String keyword) {

        List<EnrollmentEntity> all = enrollmentJpaRepository.findAll();

        List<StudentListItemDto> items = all.stream()
                .filter(e -> courseId == null || courseId.isBlank() || courseId.equals(e.getCourseId()))
                .filter(e -> {
                    if (status == null || status.isBlank()) return true;
                    return status.equals(toUiStatus(e.getStatus()));
                })
                .filter(e -> {
                    if (keyword == null || keyword.isBlank()) return true;
                    String kw = keyword.toLowerCase();
                    return (e.getStudentName() != null && e.getStudentName().toLowerCase().contains(kw))
                            || (e.getStudentEmail() != null && e.getStudentEmail().toLowerCase().contains(kw));
                })
                .map(this::toItemDto)
                .toList();

        StudentListResponse response = StudentListResponse.builder()
                .items(items)
                .total(items.size())
                .build();

        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    /**
     * 수강생 프로필 조회
     */
    @Operation(summary = "수강생 프로필 조회",
               description = "수강생의 프로필 및 수강 이력 요약을 조회한다.")
    @GetMapping("/{studentId}/profile")
    public ResponseEntity<StudentProfileResponse> getProfile(
            @PathVariable String studentId) {
        StudentProfileResponse response = getStudentProfileUseCase.getStudentProfile(studentId);
        return ResponseEntity.ok(response);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * EnrollmentEntity → StudentListItemDto 변환
     */
    private StudentListItemDto toItemDto(EnrollmentEntity e) {
        return StudentListItemDto.builder()
                .studentId(e.getStudentId())
                .name(e.getStudentName())
                .status(toUiStatus(e.getStatus()))
                .currentCourse(e.getCourseId())
                .paymentMatchHint(e.getDepositorName())
                .refundDayLeft(calcRefundDayLeft(e))
                .build();
    }

    /**
     * DB 상태값 → UI 상태값 매핑
     */
    private String toUiStatus(String dbStatus) {
        if (dbStatus == null) return "pending-payment";
        return switch (dbStatus) {
            case "CONFIRMED"  -> "progress";
            case "CANCELED"   -> "refund";
            case "RESERVED",
                 "WAITLISTED" -> "pending-payment";
            default           -> "pending-payment";
        };
    }

    /**
     * RESERVED 상태의 환불 가능 잔여 일수 계산
     *
     * <p>RESERVED 이외 상태는 null 반환.</p>
     */
    private Integer calcRefundDayLeft(EnrollmentEntity e) {
        if (!"RESERVED".equals(e.getStatus()) || e.getReservedAt() == null) {
            return null;
        }
        LocalDate deadline = e.getReservedAt()
                .toInstant()
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
                .plusDays(REFUND_DEADLINE_DAYS);
        long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(ZoneOffset.UTC), deadline);
        return (int) Math.max(daysLeft, 0);
    }
}
