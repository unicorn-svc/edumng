package com.unicorn.edumng.enrollsvc.infra.controller;

import com.unicorn.edumng.enrollsvc.biz.dto.response.EnrollmentSummaryResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.GetEnrollmentSummaryUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 수강신청 현황 요약 컨트롤러 (Cockpit CQRS Read Model)
 *
 * <p>GET /api/v1/courses/{courseId}/enrollment-summary — 강좌별 현황 요약</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Tag(name = "Enrollment Summary", description = "수강신청 현황 요약 (Cockpit)")
@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class EnrollmentSummaryController {

    private final GetEnrollmentSummaryUseCase getEnrollmentSummaryUseCase;

    /**
     * 강좌별 수강신청 현황 요약 조회
     */
    @Operation(summary = "수강신청 현황 요약", description = "강좌의 신청·확정·대기·미매칭 현황을 조회한다.")
    @GetMapping("/{courseId}/enrollment-summary")
    public ResponseEntity<EnrollmentSummaryResponse> getSummary(
            @PathVariable String courseId) {
        EnrollmentSummaryResponse response = getEnrollmentSummaryUseCase.getEnrollmentSummary(courseId);
        return ResponseEntity.ok(response);
    }
}
