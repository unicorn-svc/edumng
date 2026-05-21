package com.unicorn.edumng.enrollsvc.infra.controller;

import com.unicorn.edumng.enrollsvc.biz.dto.request.CompensateEnrollmentRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.CompensateEnrollmentResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.CancelEnrollmentForCompensationUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 수강신청 Saga 보상 취소 컨트롤러
 *
 * <p>POST /api/v1/compensations/enrollments/{enrollmentId}/cancel — 수강신청 보상 취소</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Tag(name = "Compensation", description = "Saga 보상 API (내부 서비스간 호출)")
@RestController
@RequestMapping("/api/v1/compensations/enrollments")
@RequiredArgsConstructor
public class EnrollmentCompensationController {

    private final CancelEnrollmentForCompensationUseCase cancelEnrollmentForCompensationUseCase;

    /**
     * 수강신청 보상 취소
     *
     * <p>환불 Saga 실패 시 호출되는 보상 엔드포인트. 멱등성을 보장한다.</p>
     */
    @Operation(summary = "수강신청 보상 취소",
               description = "환불 Saga 보상 단계에서 호출. CANCELED 상태이면 멱등 응답.")
    @PostMapping("/{enrollmentId}/cancel")
    public ResponseEntity<CompensateEnrollmentResponse> compensate(
            @PathVariable String enrollmentId,
            @Valid @RequestBody CompensateEnrollmentRequest request) {
        CompensateEnrollmentResponse response =
                cancelEnrollmentForCompensationUseCase.cancelEnrollmentForCompensation(enrollmentId, request);
        return ResponseEntity.ok(response);
    }
}
