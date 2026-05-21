package com.unicorn.edumng.edumngsvc.dto.request;

import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 수료 산정 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class CompletionCalculationRequest {

    private String instructorId;
    private Boolean includeBorderlineCards;
    private Boolean issueCertificates;
}
