package com.unicorn.edumng.enrollsvc.infra.controller;

import com.unicorn.edumng.enrollsvc.biz.dto.request.RefundRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.RefundResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.RequestRefundUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 환불 요청 컨트롤러
 *
 * <p>POST /api/v1/refunds — 환불 요청</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Tag(name = "Refund", description = "환불 관리")
@RestController
@RequestMapping("/api/v1/refunds")
@RequiredArgsConstructor
public class RefundController {

    private final RequestRefundUseCase requestRefundUseCase;

    /**
     * 환불 요청
     */
    @Operation(summary = "환불 요청", description = "수강생이 환불을 요청한다. 환불 정책에 따라 환불 가능 금액이 계산된다.")
    @PostMapping
    public ResponseEntity<RefundResponse> requestRefund(
            @Valid @RequestBody RefundRequest request) {
        RefundResponse response = requestRefundUseCase.requestRefund(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
