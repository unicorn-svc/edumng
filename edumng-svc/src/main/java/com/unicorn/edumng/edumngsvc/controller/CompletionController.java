package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.edumngsvc.dto.request.CompletionCalculationRequest;
import com.unicorn.edumng.edumngsvc.dto.response.CompletionCalculationResponse;
import com.unicorn.edumng.edumngsvc.service.CompletionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 수료 컨트롤러
 *
 * <p>강좌 수료 산정 및 수료증 발급을 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "Completion", description = "수료 산정 API")
@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CompletionController {

    private final CompletionService completionService;

    /**
     * 수료 산정 실행
     *
     * @param courseId 강좌 ID
     * @param request  수료 산정 요청
     * @return 수료 산정 결과
     */
    @Operation(summary = "수료 산정", description = "강좌의 수강생별 수료 여부를 산정하고 수료증 발급을 요청한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/{courseId}/completion-calculations")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CompletionCalculationResponse> calculateCompletion(
            @Parameter(description = "강좌 ID") @PathVariable String courseId,
            @Valid @RequestBody CompletionCalculationRequest request) {
        log.info("수료 산정 요청: courseId={}", courseId);
        CompletionCalculationResponse response = completionService.calculateCompletion(courseId, request);
        return ApiResponse.ok(response);
    }
}
