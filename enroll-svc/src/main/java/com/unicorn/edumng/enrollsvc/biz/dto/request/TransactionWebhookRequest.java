package com.unicorn.edumng.enrollsvc.biz.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 거래내역 Gateway 웹훅 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class TransactionWebhookRequest {

    @NotBlank(message = "Provider 거래 ID는 필수입니다")
    private String providerTransactionId;

    @NotBlank(message = "은행 코드는 필수입니다")
    private String bankCode;

    @NotBlank(message = "계좌번호는 필수입니다")
    private String accountNoMasked;

    @NotBlank(message = "입금자명은 필수입니다")
    private String depositorName;

    @NotNull(message = "입금액은 필수입니다")
    private Integer amount;

    private String memo;

    @NotNull(message = "거래 시각은 필수입니다")
    private OffsetDateTime transactedAt;
}
