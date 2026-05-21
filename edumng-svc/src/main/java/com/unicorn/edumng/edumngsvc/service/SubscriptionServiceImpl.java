package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.edumngsvc.dto.request.CreateSubscriptionPaymentRequest;
import com.unicorn.edumng.edumngsvc.dto.request.SubscriptionUsageCheckRequest;
import com.unicorn.edumng.edumngsvc.dto.response.CreateSubscriptionPaymentResponse;
import com.unicorn.edumng.edumngsvc.dto.response.SubscriptionUsageCheckResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.SubscriptionEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 구독 서비스 구현체
 *
 * <p>구독 사용량 확인, 플랜 결제 및 업그레이드를 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final CourseRepository courseRepository;

    /**
     * 구독 사용량 한도 확인
     */
    @Override
    @Transactional(readOnly = true)
    public SubscriptionUsageCheckResponse checkUsage(SubscriptionUsageCheckRequest request) {
        log.debug("구독 사용량 확인: instructorId={}, usageType={}", request.getInstructorId(), request.getUsageType());

        SubscriptionEntity subscription = subscriptionRepository
                .findFirstByInstructorIdAndStatusIn(request.getInstructorId(), List.of("ACTIVE", "GRACE"))
                .orElse(null);

        if (subscription == null) {
            return SubscriptionUsageCheckResponse.builder()
                    .allowed(false)
                    .currentPlan("NONE")
                    .remaining(0)
                    .upgradeRequired(true)
                    .build();
        }

        String plan = subscription.getPlan();
        boolean allowed = true;
        int remaining = 0;
        boolean upgradeRequired = false;

        if ("COURSE_CREATE".equals(request.getUsageType())) {
            int currentCount = courseRepository.countActiveCoursesByInstructorId(request.getInstructorId());
            int limit = switch (plan) {
                case "FREE" -> 1;
                case "BASIC" -> 5;
                case "PRO" -> Integer.MAX_VALUE;
                default -> 0;
            };
            remaining = limit == Integer.MAX_VALUE ? 999 : Math.max(0, limit - currentCount);
            allowed = currentCount < limit;
            upgradeRequired = !allowed;
        }

        return SubscriptionUsageCheckResponse.builder()
                .allowed(allowed)
                .currentPlan(plan)
                .remaining(remaining)
                .upgradeRequired(upgradeRequired)
                .build();
    }

    /**
     * 구독 결제 생성 (플랜 업그레이드)
     */
    @Override
    @Transactional
    public CreateSubscriptionPaymentResponse createPayment(CreateSubscriptionPaymentRequest request) {
        log.info("구독 결제: instructorId={}, plan={}", request.getInstructorId(), request.getTargetPlan());

        // 기존 구독 CANCELED 처리 후 신규 구독 생성
        subscriptionRepository
                .findFirstByInstructorIdAndStatusIn(request.getInstructorId(), List.of("ACTIVE", "GRACE"))
                .ifPresent(existing -> {
                    SubscriptionEntity canceled = SubscriptionEntity.builder()
                            .subscriptionId(existing.getSubscriptionId())
                            .instructorId(existing.getInstructorId())
                            .plan(existing.getPlan())
                            .status("CANCELED")
                            .nextBillingAt(existing.getNextBillingAt())
                            .usageSnapshot(existing.getUsageSnapshot())
                            .build();
                    subscriptionRepository.save(canceled);
                });

        String subscriptionId = "sub_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        OffsetDateTime nextBilling = OffsetDateTime.now().plusMonths(1);

        SubscriptionEntity newSub = SubscriptionEntity.builder()
                .subscriptionId(subscriptionId)
                .instructorId(request.getInstructorId())
                .plan(request.getTargetPlan())
                .status("ACTIVE")
                .nextBillingAt(nextBilling)
                .usageSnapshot("{}")
                .build();
        subscriptionRepository.save(newSub);

        log.info("구독 생성 완료: subscriptionId={}, plan={}", subscriptionId, request.getTargetPlan());

        return CreateSubscriptionPaymentResponse.builder()
                .subscriptionId(subscriptionId)
                .plan(request.getTargetPlan())
                .status("ACTIVE")
                .nextBillingAt(nextBilling)
                .build();
    }
}
