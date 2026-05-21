package com.unicorn.edumng.edumngsvc.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 알림 발송 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class NotificationRequestDto {

    @NotBlank(message = "강사 ID는 필수입니다.")
    private String instructorId;

    @NotBlank(message = "템플릿 키는 필수입니다.")
    private String templateKey;

    private List<String> channels;

    @NotEmpty(message = "수신자는 최소 1명 이상이어야 합니다.")
    private List<RecipientDto> recipients;

    private Boolean nightBlock;

    /** 수신자 DTO */
    @Getter
    @NoArgsConstructor
    public static class RecipientDto {
        private String studentId;
        private String email;
        private String phone;
    }
}
