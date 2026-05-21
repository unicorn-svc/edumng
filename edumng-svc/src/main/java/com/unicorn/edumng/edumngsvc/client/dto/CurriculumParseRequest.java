package com.unicorn.edumng.edumngsvc.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 커리큘럼 파싱 요청 DTO
 *
 * <p>ai-svc CurriculumParseRequest 스키마와 일치한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CurriculumParseRequest {

    /** 업로드된 파일 ID */
    private String fileId;

    /** 강사 ID */
    private String instructorId;

    /** 예상 템플릿 유형 (선택) */
    private String expectedTemplate;
}
