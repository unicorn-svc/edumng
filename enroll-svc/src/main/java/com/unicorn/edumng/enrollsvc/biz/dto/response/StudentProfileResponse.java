package com.unicorn.edumng.enrollsvc.biz.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * 수강생 프로필 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class StudentProfileResponse {

    private String studentId;
    private String name;
    private String email;
    private int totalEnrollments;
    private int completedCourses;
    private List<String> segments;
}
