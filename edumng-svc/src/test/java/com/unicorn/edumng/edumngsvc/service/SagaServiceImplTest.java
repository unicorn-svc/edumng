package com.unicorn.edumng.edumngsvc.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.edumngsvc.dto.request.RetrySagaRequest;
import com.unicorn.edumng.edumngsvc.dto.response.RetrySagaResponse;
import com.unicorn.edumng.edumngsvc.dto.response.SagaStatusResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.SagaInstanceEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.SagaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

/**
 * SagaServiceImpl 단위 테스트
 *
 * @author 데브-백
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class SagaServiceImplTest {

    @Mock
    private SagaRepository sagaRepository;

    @Spy
    private ObjectMapper objectMapper;

    @InjectMocks
    private SagaServiceImpl sagaService;

    // ── getStatus ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("존재하는 sagaId로 조회 시 상태를 반환한다")
    void getStatus_existingSaga_returnsStatus() {
        // given
        SagaInstanceEntity entity = SagaInstanceEntity.builder()
                .sagaId("saga_001")
                .sagaType("REFUND")
                .status("RUNNING")
                .currentStep("CANCEL_ENROLLMENT")
                .steps("[]")
                .retryCount(0)
                .build();
        given(sagaRepository.findById("saga_001")).willReturn(Optional.of(entity));

        // when
        SagaStatusResponse response = sagaService.getStatus("saga_001");

        // then
        assertThat(response.getSagaId()).isEqualTo("saga_001");
        assertThat(response.getStatus()).isEqualTo("RUNNING");
        assertThat(response.getSteps()).isEmpty();
    }

    @Test
    @DisplayName("존재하지 않는 sagaId로 조회 시 BusinessException이 발생한다")
    void getStatus_notFound_throwsBusinessException() {
        // given
        given(sagaRepository.findById("saga_999")).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> sagaService.getStatus("saga_999"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("saga_999");
    }

    @Test
    @DisplayName("steps JSON이 있으면 SagaStepDto 목록으로 파싱된다")
    void getStatus_withSteps_parsesCorrectly() {
        // given
        String stepsJson = "[{\"stepName\":\"CANCEL_ENROLLMENT\",\"status\":\"COMPLETED\",\"retryCount\":0}]";
        SagaInstanceEntity entity = SagaInstanceEntity.builder()
                .sagaId("saga_002")
                .sagaType("REFUND")
                .status("RUNNING")
                .currentStep("REFUND_PAYMENT")
                .steps(stepsJson)
                .retryCount(0)
                .build();
        given(sagaRepository.findById("saga_002")).willReturn(Optional.of(entity));

        // when
        SagaStatusResponse response = sagaService.getStatus("saga_002");

        // then
        assertThat(response.getSteps()).hasSize(1);
        assertThat(response.getSteps().get(0).getStepName()).isEqualTo("CANCEL_ENROLLMENT");
        assertThat(response.getSteps().get(0).getStatus()).isEqualTo("COMPLETED");
    }

    // ── retry ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("FAILED 상태 Saga 재시도 시 RETRY_ACCEPTED를 반환한다")
    void retry_failedSaga_returnsRetryAccepted() {
        // given
        SagaInstanceEntity entity = SagaInstanceEntity.builder()
                .sagaId("saga_003")
                .sagaType("REFUND")
                .status("FAILED")
                .currentStep("REFUND_PAYMENT")
                .steps("[]")
                .retryCount(1)
                .build();
        given(sagaRepository.findById("saga_003")).willReturn(Optional.of(entity));
        given(sagaRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        RetrySagaRequest request = buildRetryRequest("admin_user");

        // when
        RetrySagaResponse response = sagaService.retry("saga_003", request);

        // then
        assertThat(response.getSagaId()).isEqualTo("saga_003");
        assertThat(response.getStatus()).isEqualTo("RETRY_ACCEPTED");
        verify(sagaRepository).save(any(SagaInstanceEntity.class));
    }

    @Test
    @DisplayName("FAILED가 아닌 Saga 재시도 시 BusinessException이 발생한다")
    void retry_nonFailedSaga_throwsBusinessException() {
        // given
        SagaInstanceEntity entity = SagaInstanceEntity.builder()
                .sagaId("saga_004")
                .sagaType("REFUND")
                .status("RUNNING")
                .currentStep("REFUND_PAYMENT")
                .steps("[]")
                .retryCount(0)
                .build();
        given(sagaRepository.findById("saga_004")).willReturn(Optional.of(entity));

        RetrySagaRequest request = buildRetryRequest("admin_user");

        // when & then
        assertThatThrownBy(() -> sagaService.retry("saga_004", request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("FAILED");
    }

    @Test
    @DisplayName("재시도 시 retryCount가 1 증가한다")
    void retry_incrementsRetryCount() {
        // given
        SagaInstanceEntity entity = SagaInstanceEntity.builder()
                .sagaId("saga_005")
                .sagaType("REFUND")
                .status("FAILED")
                .currentStep("REFUND_PAYMENT")
                .steps("[]")
                .retryCount(2)
                .build();
        given(sagaRepository.findById("saga_005")).willReturn(Optional.of(entity));

        org.mockito.ArgumentCaptor<SagaInstanceEntity> captor =
                org.mockito.ArgumentCaptor.forClass(SagaInstanceEntity.class);
        given(sagaRepository.save(captor.capture())).willAnswer(inv -> inv.getArgument(0));

        RetrySagaRequest request = buildRetryRequest("admin_user");

        // when
        sagaService.retry("saga_005", request);

        // then
        SagaInstanceEntity saved = captor.getValue();
        assertThat(saved.getRetryCount()).isEqualTo(3);
        assertThat(saved.getStatus()).isEqualTo("RUNNING");
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private RetrySagaRequest buildRetryRequest(String requestedBy) {
        try {
            RetrySagaRequest req = new RetrySagaRequest();
            java.lang.reflect.Field field = req.getClass().getDeclaredField("requestedBy");
            field.setAccessible(true);
            field.set(req, requestedBy);
            return req;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
