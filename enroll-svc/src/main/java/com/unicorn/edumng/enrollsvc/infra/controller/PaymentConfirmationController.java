package com.unicorn.edumng.enrollsvc.infra.controller;

import com.unicorn.edumng.enrollsvc.biz.dto.request.ConfirmPaymentRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.ConfirmPaymentResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.ConfirmPaymentMatchUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 입금 매칭 확정 컨트롤러
 *
 * <p>POST /api/v1/payments/matches/{matchId}/confirm — 입금 매칭 확정</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Tag(name = "Payment Match", description = "입금 매칭 관리")
@RestController
@RequestMapping("/api/v1/payments/matches")
@RequiredArgsConstructor
public class PaymentConfirmationController {

    private final ConfirmPaymentMatchUseCase confirmPaymentMatchUseCase;

    /**
     * 입금 매칭 확정
     */
    @Operation(summary = "입금 매칭 확정",
               description = "강사가 입금 매칭을 확정하여 수강신청을 CONFIRMED 상태로 전환한다.")
    @PostMapping("/{matchId}/confirm")
    public ResponseEntity<ConfirmPaymentResponse> confirm(
            @PathVariable String matchId,
            @Valid @RequestBody ConfirmPaymentRequest request) {
        ConfirmPaymentResponse response = confirmPaymentMatchUseCase.confirmPaymentMatch(matchId, request);
        return ResponseEntity.ok(response);
    }
}
