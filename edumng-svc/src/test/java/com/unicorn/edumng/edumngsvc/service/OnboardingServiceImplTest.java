package com.unicorn.edumng.edumngsvc.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicorn.edumng.edumngsvc.dto.request.InstructorOnboardingRequest;
import com.unicorn.edumng.edumngsvc.dto.response.InstructorOnboardingResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.InstructorEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.InstructorRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.SubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * OnboardingServiceImpl 단위 테스트
 *
 * @author 데브-백
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class OnboardingServiceImplTest {

    @Mock
    private InstructorRepository instructorRepository;

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Spy
    private ObjectMapper objectMapper;

    @InjectMocks
    private OnboardingServiceImpl onboardingService;

    private InstructorOnboardingRequest request;

    @BeforeEach
    void setUp() {
        request = buildRequest("test@example.com", "홍길동", "123-45-67890");
    }

    @Test
    @DisplayName("신규 강사 온보딩 시 FREE 트라이얼 구독이 활성화된다")
    void saveOnboarding_newInstructor_activatesTrial() {
        // given
        given(instructorRepository.findByEmail("test@example.com")).willReturn(Optional.empty());
        given(instructorRepository.save(any(InstructorEntity.class))).willAnswer(inv -> inv.getArgument(0));
        given(subscriptionRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        // when
        InstructorOnboardingResponse response = onboardingService.saveOnboarding(request);

        // then
        assertThat(response.isTrialActivated()).isTrue();
        assertThat(response.getInstructorId()).isNotBlank().startsWith("inst_");
        verify(subscriptionRepository, times(1)).save(any());
    }

    @Test
    @DisplayName("기존 강사 재온보딩 시 트라이얼을 다시 활성화하지 않는다")
    void saveOnboarding_existingInstructor_doesNotActivateTrial() {
        // given
        InstructorEntity existing = InstructorEntity.builder()
                .instructorId("inst_existing123")
                .email("test@example.com")
                .instructorName("홍길동")
                .businessNo("123-45-67890")
                .taxType("GENERAL")
                .onboardingStatus("COMPLETED")
                .bankCredential("{}")
                .termsProfile("{}")
                .instructorProfiles("[]")
                .build();
        given(instructorRepository.findByEmail("test@example.com")).willReturn(Optional.of(existing));
        given(instructorRepository.save(any(InstructorEntity.class))).willAnswer(inv -> inv.getArgument(0));

        // when
        InstructorOnboardingResponse response = onboardingService.saveOnboarding(request);

        // then
        assertThat(response.isTrialActivated()).isFalse();
        assertThat(response.getInstructorId()).isEqualTo("inst_existing123");
        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Zoom과 약관 모두 연결 시 onboardingStatus가 COMPLETED가 된다")
    void saveOnboarding_allConnected_statusCompleted() {
        // given
        given(instructorRepository.findByEmail("test@example.com")).willReturn(Optional.empty());
        given(instructorRepository.save(any(InstructorEntity.class))).willAnswer(inv -> inv.getArgument(0));
        given(subscriptionRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        // when
        InstructorOnboardingResponse response = onboardingService.saveOnboarding(request);

        // then
        assertThat(response.getOnboardingStatus()).isEqualTo("COMPLETED");
        assertThat(response.getChecklist()).contains("ACCOUNT_CONNECTED", "TERMS_READY");
    }

    @Test
    @DisplayName("저장된 강사 엔티티의 이메일이 요청과 일치한다")
    void saveOnboarding_savedEntityMatchesRequest() {
        // given
        given(instructorRepository.findByEmail("test@example.com")).willReturn(Optional.empty());
        given(instructorRepository.save(any(InstructorEntity.class))).willAnswer(inv -> inv.getArgument(0));
        given(subscriptionRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        ArgumentCaptor<InstructorEntity> captor = ArgumentCaptor.forClass(InstructorEntity.class);

        // when
        onboardingService.saveOnboarding(request);

        // then
        verify(instructorRepository).save(captor.capture());
        InstructorEntity saved = captor.getValue();
        assertThat(saved.getEmail()).isEqualTo("test@example.com");
        assertThat(saved.getInstructorName()).isEqualTo("홍길동");
        assertThat(saved.getBusinessNo()).isEqualTo("123-45-67890");
    }

    // ── Helper ───────────────────────────────────────────────────────────────

    private InstructorOnboardingRequest buildRequest(String email, String name, String businessNo) {
        // Lombok @NoArgsConstructor + @Getter로 생성자가 없으므로 Reflection 사용
        try {
            InstructorOnboardingRequest req = new InstructorOnboardingRequest();
            setField(req, "email", email);
            setField(req, "instructorName", name);
            setField(req, "businessNo", businessNo);
            setField(req, "taxType", "GENERAL");
            setField(req, "zoomOAuthConnected", Boolean.TRUE);
            setField(req, "discordBotConnected", Boolean.TRUE);

            InstructorOnboardingRequest.BankCredentialDto bank =
                    new InstructorOnboardingRequest.BankCredentialDto();
            setField(bank, "bankName", "국민은행");
            setField(bank, "accountNoMasked", "****-1234");
            setField(bank, "accountHolder", name);
            setField(bank, "connectionType", "OPEN_BANKING");
            setField(req, "bankCredential", bank);

            InstructorOnboardingRequest.TermsProfileDto terms =
                    new InstructorOnboardingRequest.TermsProfileDto();
            setField(terms, "ecommerceBusinessNo", businessNo);
            setField(terms, "refundPolicyVersion", "1.0");
            setField(terms, "earlyBirdRatio", 0.1);
            setField(req, "termsProfile", terms);

            return req;
        } catch (Exception e) {
            throw new RuntimeException("테스트 요청 생성 실패", e);
        }
    }

    private void setField(Object obj, String fieldName, Object value) throws Exception {
        java.lang.reflect.Field field = findField(obj.getClass(), fieldName);
        field.setAccessible(true);
        field.set(obj, value);
    }

    private java.lang.reflect.Field findField(Class<?> clazz, String name) throws NoSuchFieldException {
        try {
            return clazz.getDeclaredField(name);
        } catch (NoSuchFieldException e) {
            if (clazz.getSuperclass() != null) {
                return findField(clazz.getSuperclass(), name);
            }
            throw e;
        }
    }
}
