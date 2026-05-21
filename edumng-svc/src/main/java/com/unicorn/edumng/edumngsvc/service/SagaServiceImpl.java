package com.unicorn.edumng.edumngsvc.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.edumngsvc.dto.request.RetrySagaRequest;
import com.unicorn.edumng.edumngsvc.dto.response.RetrySagaResponse;
import com.unicorn.edumng.edumngsvc.dto.response.SagaStatusResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.SagaInstanceEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.SagaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Saga 서비스 구현체
 *
 * <p>환불·보상 Saga의 상태 조회 및 재시도를 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SagaServiceImpl implements SagaService {

    private final SagaRepository sagaRepository;
    private final ObjectMapper objectMapper;

    /**
     * Saga 상태 조회
     */
    @Override
    @Transactional(readOnly = true)
    public SagaStatusResponse getStatus(String sagaId) {
        log.debug("Saga 상태 조회: sagaId={}", sagaId);

        SagaInstanceEntity entity = sagaRepository.findById(sagaId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "Saga를 찾을 수 없습니다: " + sagaId));

        // steps JSON 파싱
        List<SagaStatusResponse.SagaStepDto> steps = parseSteps(entity.getSteps());

        return SagaStatusResponse.builder()
                .sagaId(entity.getSagaId())
                .status(entity.getStatus())
                .steps(steps)
                .build();
    }

    /**
     * 실패한 Saga 보상 단계 재시도
     */
    @Override
    @Transactional
    public RetrySagaResponse retry(String sagaId, RetrySagaRequest request) {
        log.info("Saga 재시도: sagaId={}, requestedBy={}", sagaId, request.getRequestedBy());

        SagaInstanceEntity entity = sagaRepository.findById(sagaId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "Saga를 찾을 수 없습니다: " + sagaId));

        if (!"FAILED".equals(entity.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "FAILED 상태의 Saga만 재시도할 수 있습니다.");
        }

        SagaInstanceEntity retried = SagaInstanceEntity.builder()
                .sagaId(entity.getSagaId())
                .sagaType(entity.getSagaType())
                .status("RUNNING")
                .currentStep(entity.getCurrentStep())
                .steps(entity.getSteps())
                .retryCount(entity.getRetryCount() + 1)
                .build();
        sagaRepository.save(retried);

        log.info("Saga 재시도 접수: sagaId={}, retryCount={}", sagaId, retried.getRetryCount());

        return RetrySagaResponse.builder()
                .sagaId(sagaId)
                .status("RETRY_ACCEPTED")
                .build();
    }

    // ── Private ──────────────────────────────────────────────────────────────

    private List<SagaStatusResponse.SagaStepDto> parseSteps(String stepsJson) {
        if (stepsJson == null || stepsJson.isBlank() || "[]".equals(stepsJson)) {
            return List.of();
        }
        try {
            List<Map<String, Object>> rawSteps = objectMapper.readValue(stepsJson,
                    new TypeReference<>() {});
            return rawSteps.stream()
                    .map(step -> SagaStatusResponse.SagaStepDto.builder()
                            .stepName((String) step.getOrDefault("stepName", ""))
                            .status((String) step.getOrDefault("status", "UNKNOWN"))
                            .retryCount(step.get("retryCount") instanceof Number n ? n.intValue() : 0)
                            .build())
                    .toList();
        } catch (Exception e) {
            log.warn("Saga steps 파싱 실패: {}", e.getMessage());
            return List.of();
        }
    }
}
