package com.unicorn.edumng.edumngsvc.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 강좌 생성 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class CreateCourseRequest {

    @NotBlank(message = "강사 ID는 필수입니다.")
    private String instructorId;

    @NotBlank(message = "강좌 제목은 필수입니다.")
    private String title;

    @Min(value = 1, message = "정원은 1명 이상이어야 합니다.")
    private int capacity;

    @Min(value = 0, message = "수강료는 0원 이상이어야 합니다.")
    private int price;

    @NotBlank(message = "강사 프로필 ID는 필수입니다.")
    private String selectedProfileId;

    @NotBlank(message = "커리큘럼 파일 ID는 필수입니다.")
    private String curriculumFileId;

    @NotNull(message = "회차 목록은 필수입니다.")
    @Size(min = 1, message = "회차는 최소 1개 이상이어야 합니다.")
    @Valid
    private List<CourseSessionInput> sessions;

    private CompletionPolicyDto completionPolicy;

    /** 회차 입력 */
    @Getter
    @NoArgsConstructor
    public static class CourseSessionInput {
        @Min(value = 1)
        private int sessionNo;

        @NotNull(message = "회차 시작 시간은 필수입니다.")
        private OffsetDateTime startsAt;

        @NotNull(message = "회차 종료 시간은 필수입니다.")
        private OffsetDateTime endsAt;

        private String topic;
    }

    /** 수료 정책 */
    @Getter
    @NoArgsConstructor
    public static class CompletionPolicyDto {
        private Double minAttendanceRate;
        private Boolean allowInstructorOverride;
    }
}
