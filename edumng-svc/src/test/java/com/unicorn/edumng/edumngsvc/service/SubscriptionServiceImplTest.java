package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.dto.request.CreateSubscriptionPaymentRequest;
import com.unicorn.edumng.edumngsvc.dto.request.SubscriptionUsageCheckRequest;
import com.unicorn.edumng.edumngsvc.dto.response.CreateSubscriptionPaymentResponse;
import com.unicorn.edumng.edumngsvc.dto.response.SubscriptionUsageCheckResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.SubscriptionEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.SubscriptionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

/**
 * SubscriptionServiceImpl 단위 테스트
 *
 * @author 데브-백
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class SubscriptionServiceImplTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private SubscriptionServiceImpl subscriptionService;

    // ── checkUsage ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("구독이 없으면 allowed=false, upgradeRequired=true를 반환한다")
    void checkUsage_noSubscription_returnsNotAllowed() {
        // given
        given(subscriptionRepository.findFirstByInstructorIdAndStatusIn(
                eq("inst_001"), any())).willReturn(Optional.empty());

        SubscriptionUsageCheckRequest request = buildUsageCheckRequest("inst_001", "COURSE_CREATE");

        // when
        SubscriptionUsageCheckResponse response = subscriptionService.checkUsage(request);

        // then
        assertThat(response.isAllowed()).isFalse();
        assertThat(response.getCurrentPlan()).isEqualTo("NONE");
        assertThat(response.isUpgradeRequired()).isTrue();
    }

    @Test
    @DisplayName("FREE 플랜이고 강좌가 1개 이상이면 강좌 생성 불가")
    void checkUsage_freePlan_courseCountAtLimit_returnsNotAllowed() {
        // given
        SubscriptionEntity sub = SubscriptionEntity.builder()
                .subscriptionId("sub_001")
                .instructorId("inst_001")
                .plan("FREE")
                .status("ACTIVE")
                .usageSnapshot("{}")
                .build();
        given(subscriptionRepository.findFirstByInstructorIdAndStatusIn(
                eq("inst_001"), any())).willReturn(Optional.of(sub));
        given(courseRepository.countActiveCoursesByInstructorId("inst_001")).willReturn(1);

        SubscriptionUsageCheckRequest request = buildUsageCheckRequest("inst_001", "COURSE_CREATE");

        // when
        SubscriptionUsageCheckResponse response = subscriptionService.checkUsage(request);

        // then
        assertThat(response.isAllowed()).isFalse();
        assertThat(response.getRemaining()).isEqualTo(0);
        assertThat(response.isUpgradeRequired()).isTrue();
        assertThat(response.getCurrentPlan()).isEqualTo("FREE");
    }

    @Test
    @DisplayName("PRO 플랜이면 강좌 개수에 무관하게 허용된다")
    void checkUsage_proPlan_alwaysAllowed() {
        // given
        SubscriptionEntity sub = SubscriptionEntity.builder()
                .subscriptionId("sub_002")
                .instructorId("inst_002")
                .plan("PRO")
                .status("ACTIVE")
                .usageSnapshot("{}")
                .build();
        given(subscriptionRepository.findFirstByInstructorIdAndStatusIn(
                eq("inst_002"), any())).willReturn(Optional.of(sub));
        given(courseRepository.countActiveCoursesByInstructorId("inst_002")).willReturn(100);

        SubscriptionUsageCheckRequest request = buildUsageCheckRequest("inst_002", "COURSE_CREATE");

        // when
        SubscriptionUsageCheckResponse response = subscriptionService.checkUsage(request);

        // then
        assertThat(response.isAllowed()).isTrue();
        assertThat(response.getRemaining()).isEqualTo(999);
        assertThat(response.getCurrentPlan()).isEqualTo("PRO");
    }

    @Test
    @DisplayName("BASIC 플랜은 최대 5개 강좌를 허용한다")
    void checkUsage_basicPlan_limitFive() {
        // given
        SubscriptionEntity sub = SubscriptionEntity.builder()
                .subscriptionId("sub_003")
                .instructorId("inst_003")
                .plan("BASIC")
                .status("ACTIVE")
                .usageSnapshot("{}")
                .build();
        given(subscriptionRepository.findFirstByInstructorIdAndStatusIn(
                eq("inst_003"), any())).willReturn(Optional.of(sub));
        given(courseRepository.countActiveCoursesByInstructorId("inst_003")).willReturn(3);

        SubscriptionUsageCheckRequest request = buildUsageCheckRequest("inst_003", "COURSE_CREATE");

        // when
        SubscriptionUsageCheckResponse response = subscriptionService.checkUsage(request);

        // then
        assertThat(response.isAllowed()).isTrue();
        assertThat(response.getRemaining()).isEqualTo(2);
    }

    // ── createPayment ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("구독 결제 시 신규 구독 엔티티가 ACTIVE 상태로 저장된다")
    void createPayment_savesNewActiveSubscription() {
        // given
        given(subscriptionRepository.findFirstByInstructorIdAndStatusIn(
                eq("inst_004"), any())).willReturn(Optional.empty());
        given(subscriptionRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        CreateSubscriptionPaymentRequest request = buildPaymentRequest("inst_004", "BASIC");

        // when
        CreateSubscriptionPaymentResponse response = subscriptionService.createPayment(request);

        // then
        assertThat(response.getSubscriptionId()).isNotBlank().startsWith("sub_");
        assertThat(response.getPlan()).isEqualTo("BASIC");
        assertThat(response.getStatus()).isEqualTo("ACTIVE");
        assertThat(response.getNextBillingAt()).isNotNull();
        verify(subscriptionRepository).save(any());
    }

    @Test
    @DisplayName("기존 ACTIVE 구독이 있으면 CANCELED 처리 후 신규 구독을 생성한다")
    void createPayment_existingSubscription_canceledThenNew() {
        // given
        SubscriptionEntity existing = SubscriptionEntity.builder()
                .subscriptionId("sub_old")
                .instructorId("inst_005")
                .plan("FREE")
                .status("ACTIVE")
                .usageSnapshot("{}")
                .build();
        given(subscriptionRepository.findFirstByInstructorIdAndStatusIn(
                eq("inst_005"), any())).willReturn(Optional.of(existing));
        given(subscriptionRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        CreateSubscriptionPaymentRequest request = buildPaymentRequest("inst_005", "PRO");

        // when
        CreateSubscriptionPaymentResponse response = subscriptionService.createPayment(request);

        // then
        assertThat(response.getPlan()).isEqualTo("PRO");
        // save 2번 호출: 기존 CANCELED + 신규 ACTIVE
        verify(subscriptionRepository, org.mockito.Mockito.times(2)).save(any());
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private SubscriptionUsageCheckRequest buildUsageCheckRequest(String instructorId, String usageType) {
        try {
            SubscriptionUsageCheckRequest req = new SubscriptionUsageCheckRequest();
            setField(req, "instructorId", instructorId);
            setField(req, "usageType", usageType);
            return req;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private CreateSubscriptionPaymentRequest buildPaymentRequest(String instructorId, String targetPlan) {
        try {
            CreateSubscriptionPaymentRequest req = new CreateSubscriptionPaymentRequest();
            setField(req, "instructorId", instructorId);
            setField(req, "targetPlan", targetPlan);
            return req;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void setField(Object obj, String fieldName, Object value) throws Exception {
        java.lang.reflect.Field field = obj.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(obj, value);
    }
}
