package com.unicorn.edumng.edumngsvc.dto.request;

import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Saga 재시도 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class RetrySagaRequest {

    private String requestedBy;
    private String idempotencyKey;
}
