package com.unicorn.edumng.edumngsvc.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.edumngsvc.repository.entity.InstructorEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.InstructorRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 강사 자격증명 연동 상태 조회 및 토글
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "Credentials Status", description = "강사 자격증명 연동 상태")
@RestController
@RequestMapping("/api/v1/instructors")
@RequiredArgsConstructor
public class CredentialStatusController {

    private static final List<CredentialMeta> CREDENTIAL_TYPES = List.of(
        CredentialMeta.of("BANK",         "계좌 (무통장 입금)",   "가상계좌 또는 오픈뱅킹 연결"),
        CredentialMeta.of("ZOOM",         "Zoom OAuth",          "라이브 미팅 자동 생성"),
        CredentialMeta.of("DISCORD",      "디스코드 봇",          "수강생 채널 자동 초대"),
        CredentialMeta.of("NOTIFICATION", "알림 발신자",          "카카오톡·문자 수강 안내 발송")
    );

    private final InstructorRepository instructorRepository;
    private final ObjectMapper objectMapper;

    @Operation(summary = "자격증명 연동 상태 조회",
               description = "계좌·Zoom·디스코드·알림발신자 연동 상태 조회",
               security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/{instructorId}/credentials/status")
    public ApiResponse<CredentialStatusResponse> getCredentialStatus(@PathVariable String instructorId) {
        InstructorEntity entity = instructorRepository.findById(instructorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "강사를 찾을 수 없습니다."));

        Map<String, Boolean> stored = parseStatus(entity.getCredentialsStatus());

        List<CredentialItem> items = CREDENTIAL_TYPES.stream().map(meta -> {
            boolean connected = stored.getOrDefault(meta.type, false);
            return CredentialItem.builder()
                    .type(meta.type)
                    .label(meta.label)
                    .status(connected ? "CONNECTED" : "NOT_CONNECTED")
                    .detail(connected ? "연결됨" : meta.defaultDetail)
                    .build();
        }).toList();

        return ApiResponse.ok(CredentialStatusResponse.builder()
                .instructorId(instructorId)
                .items(items)
                .build());
    }

    @Operation(summary = "자격증명 연동/해제",
               description = "특정 자격증명 타입의 연동 상태를 토글한다.",
               security = @SecurityRequirement(name = "bearerAuth"))
    @PutMapping("/{instructorId}/credentials/{type}")
    public ApiResponse<CredentialItem> updateCredential(
            @PathVariable String instructorId,
            @PathVariable String type,
            @RequestBody CredentialUpdateRequest request) {

        InstructorEntity entity = instructorRepository.findById(instructorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "강사를 찾을 수 없습니다."));

        boolean validType = CREDENTIAL_TYPES.stream().anyMatch(m -> m.type.equals(type));
        if (!validType) throw new BusinessException(ErrorCode.INTERNAL_ERROR, "지원하지 않는 자격증명 타입입니다: " + type);

        Map<String, Boolean> stored = new HashMap<>(parseStatus(entity.getCredentialsStatus()));
        stored.put(type, request.isConnected());

        try {
            String updatedJson = objectMapper.writeValueAsString(stored);
            InstructorEntity updated = InstructorEntity.builder()
                    .instructorId(entity.getInstructorId())
                    .email(entity.getEmail())
                    .instructorName(entity.getInstructorName())
                    .businessNo(entity.getBusinessNo())
                    .taxType(entity.getTaxType())
                    .industryCode(entity.getIndustryCode())
                    .onboardingStatus(entity.getOnboardingStatus())
                    .bankCredential(entity.getBankCredential())
                    .termsProfile(entity.getTermsProfile())
                    .instructorProfiles(entity.getInstructorProfiles())
                    .credentialsStatus(updatedJson)
                    .build();
            instructorRepository.save(updated);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "자격증명 상태 저장 실패");
        }

        CredentialMeta meta = CREDENTIAL_TYPES.stream().filter(m -> m.type.equals(type)).findFirst().orElseThrow();
        return ApiResponse.ok(CredentialItem.builder()
                .type(type)
                .label(meta.label)
                .status(request.isConnected() ? "CONNECTED" : "NOT_CONNECTED")
                .detail(request.isConnected() ? "연결됨" : meta.defaultDetail)
                .build());
    }

    private Map<String, Boolean> parseStatus(String json) {
        if (json == null || json.isBlank()) return new HashMap<>();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("credentials_status JSON 파싱 실패: {}", e.getMessage());
            return new HashMap<>();
        }
    }

    @Getter
    @Builder
    public static class CredentialStatusResponse {
        private String instructorId;
        private List<CredentialItem> items;
    }

    @Getter
    @Builder
    public static class CredentialItem {
        private String type;
        private String label;
        private String status;
        private String detail;
    }

    @Getter
    public static class CredentialUpdateRequest {
        private boolean connected;
    }

    private record CredentialMeta(String type, String label, String defaultDetail) {
        static CredentialMeta of(String type, String label, String detail) {
            return new CredentialMeta(type, label, detail);
        }
    }
}
