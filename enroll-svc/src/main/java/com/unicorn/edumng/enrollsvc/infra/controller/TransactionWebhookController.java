package com.unicorn.edumng.enrollsvc.infra.controller;

import com.unicorn.edumng.enrollsvc.biz.dto.request.TransactionWebhookRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.WebhookAcceptedResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.ReceiveTransactionWebhookUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 거래내역 Gateway 웹훅 수신 컨트롤러
 *
 * <p>POST /api/v1/webhooks/transactions — 무통장 입금 거래내역 수신</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Tag(name = "Transaction Webhook", description = "거래내역 Gateway 웹훅")
@RestController
@RequestMapping("/api/v1/webhooks/transactions")
@RequiredArgsConstructor
public class TransactionWebhookController {

    private final ReceiveTransactionWebhookUseCase receiveTransactionWebhookUseCase;

    /**
     * 거래내역 웹훅 수신
     *
     * <p>X-Webhook-Signature 헤더로 HMAC-SHA256 서명 검증 후 처리한다.</p>
     */
    @Operation(summary = "거래내역 웹훅 수신",
               description = "은행 Gateway로부터 무통장 입금 거래내역을 수신한다. HMAC-SHA256 서명 필수.")
    @PostMapping
    public ResponseEntity<WebhookAcceptedResponse> receive(
            @RequestHeader(value = "X-Webhook-Signature", required = false) String signature,
            @Valid @RequestBody TransactionWebhookRequest request) {
        WebhookAcceptedResponse response = receiveTransactionWebhookUseCase.receiveTransactionWebhook(request, signature);
        return ResponseEntity.ok(response);
    }
}
