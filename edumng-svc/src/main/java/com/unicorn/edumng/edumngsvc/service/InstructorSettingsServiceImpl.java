package com.unicorn.edumng.edumngsvc.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.edumngsvc.dto.response.InstructorSettingsResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.InstructorEntity;
import com.unicorn.edumng.edumngsvc.repository.entity.SubscriptionEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.InstructorRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class InstructorSettingsServiceImpl implements InstructorSettingsService {

    private final InstructorRepository instructorRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public InstructorSettingsResponse getSettings(String instructorId) {
        InstructorEntity instructor = instructorRepository.findById(instructorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "강사를 찾을 수 없습니다."));

        Optional<SubscriptionEntity> subscription = subscriptionRepository
                .findFirstByInstructorIdAndStatusIn(instructorId, List.of("ACTIVE", "TRIAL"));

        Map<String, Object> termsProfile = parseJson(instructor.getTermsProfile());
        List<Map<String, Object>> profiles = parseJsonList(instructor.getInstructorProfiles());

        double earlyBirdRatio = toDouble(termsProfile.get("earlyBirdRatio"), 0.3);
        String ecommerceRegNo = (String) termsProfile.get("ecommerceBusinessNo");

        String planName = subscription.map(SubscriptionEntity::getPlan).orElse("FREE");
        String planExpiry = subscription
                .map(s -> s.getNextBillingAt() != null ? s.getNextBillingAt().toLocalDate().toString() : "")
                .orElse("");

        return InstructorSettingsResponse.builder()
                .instructorId(instructor.getInstructorId())
                .name(instructor.getInstructorName())
                .nickname(instructor.getInstructorName())
                .email(instructor.getEmail())
                .planName(planName)
                .planExpiry(planExpiry)
                .earlyBirdRatio(earlyBirdRatio)
                .profiles(profiles)
                .termsVersions(Collections.emptyList())
                .aiUsageKrw(0)
                .aiLimitKrw(0)
                .referralCode("")
                .referralCount(0)
                .referralRewardKrw(0)
                .businessName(null)
                .representative(null)
                .businessRegNo(instructor.getBusinessNo())
                .ecommerceRegNo(ecommerceRegNo)
                .address(null)
                .contactPhone(null)
                .contactEmail(instructor.getEmail())
                .build();
    }

    private Map<String, Object> parseJson(String json) {
        if (json == null || json.isBlank()) return Collections.emptyMap();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("JSON 파싱 실패: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseJsonList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("JSON 리스트 파싱 실패: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private double toDouble(Object value, double defaultValue) {
        if (value instanceof Number n) return n.doubleValue();
        return defaultValue;
    }
}
