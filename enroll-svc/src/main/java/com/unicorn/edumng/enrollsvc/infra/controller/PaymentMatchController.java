package com.unicorn.edumng.enrollsvc.infra.controller;

import com.unicorn.edumng.enrollsvc.biz.dto.response.PaymentMatchListResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.ListPaymentMatchesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 입금 매칭 목록 조회 컨트롤러
 *
 * <p>GET /api/v1/payments/matches — 강좌별 입금 매칭 목록 조회</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Tag(name = "Payment Match", description = "입금 매칭 관리")
@RestController
@RequestMapping("/api/v1/payments/matches")
@RequiredArgsConstructor
public class PaymentMatchController {

    private final ListPaymentMatchesUseCase listPaymentMatchesUseCase;

    /**
     * 강좌별 입금 매칭 목록 조회
     */
    @Operation(summary = "입금 매칭 목록 조회",
               description = "강좌의 입금 매칭 목록을 조회한다. status 파라미터로 필터링 가능.")
    @GetMapping
    public ResponseEntity<PaymentMatchListResponse> list(
            @RequestParam String courseId,
            @RequestParam(required = false) String status) {
        PaymentMatchListResponse response = listPaymentMatchesUseCase.listPaymentMatches(courseId, status);
        return ResponseEntity.ok(response);
    }
}
