package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.edumngsvc.dto.request.RetrySagaRequest;
import com.unicorn.edumng.edumngsvc.dto.response.RetrySagaResponse;
import com.unicorn.edumng.edumngsvc.dto.response.SagaStatusResponse;
import com.unicorn.edumng.edumngsvc.service.SagaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Saga 컨트롤러
 *
 * <p>환불·보상 Saga의 상태 조회 및 재시도를 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "Saga", description = "Saga 운영 API")
@RestController
@RequestMapping("/api/v1/sagas")
@RequiredArgsConstructor
public class SagaController {

    private final SagaService sagaService;

    /**
     * Saga 상태 조회
     *
     * @param sagaId Saga ID
     * @return Saga 상태 및 단계 목록
     */
    @Operation(summary = "Saga 상태 조회", description = "특정 Saga의 현재 상태와 단계 진행 상황을 조회한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/{sagaId}")
    public ApiResponse<SagaStatusResponse> getStatus(
            @Parameter(description = "Saga ID") @PathVariable String sagaId) {
        log.debug("Saga 상태 조회: sagaId={}", sagaId);
        SagaStatusResponse response = sagaService.getStatus(sagaId);
        return ApiResponse.ok(response);
    }

    /**
     * 실패한 Saga 보상 단계 재시도
     *
     * @param sagaId  Saga ID
     * @param request 재시도 요청
     * @return 재시도 접수 결과
     */
    @Operation(summary = "Saga 재시도", description = "FAILED 상태의 Saga 보상 단계를 재시도한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/{sagaId}/retry")
    public ApiResponse<RetrySagaResponse> retry(
            @Parameter(description = "Saga ID") @PathVariable String sagaId,
            @Valid @RequestBody RetrySagaRequest request) {
        log.info("Saga 재시도 요청: sagaId={}", sagaId);
        RetrySagaResponse response = sagaService.retry(sagaId, request);
        return ApiResponse.ok(response);
    }
}
