package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

/**
 * 강좌 생성 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class CreateCourseResponse {

    private String courseId;
    private String publicUrl;
    private String curriculumParseStatus;
    private String copyGenerationStatus;
    private String aiCopyRequestId;
}
