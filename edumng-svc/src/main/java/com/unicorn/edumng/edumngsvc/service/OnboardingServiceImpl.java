package com.unicorn.edumng.edumngsvc.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.edumngsvc.domain.Instructor;
import com.unicorn.edumng.edumngsvc.dto.request.InstructorOnboardingRequest;
import com.unicorn.edumng.edumngsvc.dto.response.InstructorOnboardingResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.InstructorEntity;
import com.unicorn.edumng.edumngsvc.repository.entity.SubscriptionEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.InstructorRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 강사 온보딩 서비스 구현체
 *
 * <p>강사 등록, 계좌/Zoom/Discord 연결, 약관 프로필, 구독 트라이얼 활성화를 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OnboardingServiceImpl implements OnboardingService {

    private final InstructorRepository instructorRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final ObjectMapper objectMapper;

    /**
     * 강사 온보딩 정보 저장
     *
     * <p>신규 강사이면 FREE 트라이얼 구독을 자동 활성화한다.</p>
     */
    @Override
    @Transactional
    public InstructorOnboardingResponse saveOnboarding(InstructorOnboardingRequest request) {
        log.info("강사 온보딩: email={}", request.getEmail());

        // 기존 강사 확인 (이메일 기준)
        boolean isNew = instructorRepository.findByEmail(request.getEmail()).isEmpty();
        String instructorId = isNew
                ? "inst_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12)
                : instructorRepository.findByEmail(request.getEmail())
                        .map(InstructorEntity::getInstructorId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "강사를 찾을 수 없습니다."));

        // 온보딩 완료 체크리스트
        List<String> checklist = new ArrayList<>();
        String onboardingStatus = "NEEDS_ACTION";

        try {
            String bankCredentialJson = objectMapper.writeValueAsString(request.getBankCredential());
            String termsProfileJson = objectMapper.writeValueAsString(request.getTermsProfile());
            // 강사 프로필 미입력 시 빈 배열 저장 → 후속 강의 등록 단계에서 추가 요구
            String profilesJson = objectMapper.writeValueAsString(
                    request.getInstructorProfiles() != null ? request.getInstructorProfiles() : List.of());

            checklist.add("ACCOUNT_CONNECTED");
            if (Boolean.TRUE.equals(request.getZoomOAuthConnected())) {
                checklist.add("ZOOM_CONNECTED");
            }
            if (Boolean.TRUE.equals(request.getDiscordBotConnected())) {
                checklist.add("DISCORD_CONNECTED");
            }
            if (request.getTermsProfile() != null) {
                checklist.add("TERMS_READY");
            }

            boolean allReady = checklist.contains("ACCOUNT_CONNECTED") && checklist.contains("TERMS_READY");
            onboardingStatus = allReady ? "COMPLETED" : "NEEDS_ACTION";

            InstructorEntity entity = InstructorEntity.builder()
                    .instructorId(instructorId)
                    .email(request.getEmail())
                    .instructorName(request.getInstructorName())
                    .businessNo(request.getBusinessNo())
                    .taxType(request.getTaxType())
                    .industryCode(request.getIndustryCode())
                    .onboardingStatus(onboardingStatus)
                    .bankCredential(bankCredentialJson)
                    .termsProfile(termsProfileJson)
                    .instructorProfiles(profilesJson)
                    .build();

            instructorRepository.save(entity);

        } catch (Exception e) {
            log.error("온보딩 저장 실패: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "온보딩 저장 중 오류가 발생했습니다.");
        }

        // 신규 강사 — FREE 트라이얼 구독 자동 활성화
        boolean trialActivated = false;
        if (isNew) {
            SubscriptionEntity subscription = SubscriptionEntity.builder()
                    .subscriptionId("sub_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12))
                    .instructorId(instructorId)
                    .plan("FREE")
                    .status("ACTIVE")
                    .usageSnapshot("{}")
                    .build();
            subscriptionRepository.save(subscription);
            trialActivated = true;
            log.info("FREE 트라이얼 구독 활성화: instructorId={}", instructorId);
        }

        log.info("온보딩 완료: instructorId={}, status={}", instructorId, onboardingStatus);

        return InstructorOnboardingResponse.builder()
                .instructorId(instructorId)
                .trialActivated(trialActivated)
                .onboardingStatus(onboardingStatus)
                .checklist(checklist)
                .build();
    }
}
