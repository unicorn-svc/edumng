package com.unicorn.edumng.enrollsvc.infra.controller;

import com.unicorn.edumng.enrollsvc.biz.dto.request.SubmitEnrollmentRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.SubmitEnrollmentResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.SubmitEnrollmentUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 수강신청 접수 컨트롤러
 *
 * <p>POST /api/v1/enrollments — 수강신청 접수</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Tag(name = "Enrollment", description = "수강신청 관리")
@RestController
@RequestMapping("/api/v1/enrollments")
@RequiredArgsConstructor
public class EnrollmentController {

    private final SubmitEnrollmentUseCase submitEnrollmentUseCase;

    /**
     * 수강신청 접수
     */
    @Operation(summary = "수강신청 접수", description = "강좌에 수강 신청한다. 좌석이 없으면 대기열에 등록된다.")
    @PostMapping
    public ResponseEntity<SubmitEnrollmentResponse> submit(
            @Valid @RequestBody SubmitEnrollmentRequest request) {
        SubmitEnrollmentResponse response = submitEnrollmentUseCase.submitEnrollment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
