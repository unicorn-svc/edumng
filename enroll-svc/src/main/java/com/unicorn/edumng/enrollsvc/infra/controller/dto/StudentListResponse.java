package com.unicorn.edumng.enrollsvc.infra.controller.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * 수강생 목록 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class StudentListResponse {

    /** 수강생 목록 */
    private List<StudentListItemDto> items;

    /** 전체 수강생 수 */
    private int total;
}
