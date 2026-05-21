package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetCourseResponse {
    private String courseId;
    private String instructorId;
    private String title;
    private int capacity;
    private int price;
    private String publicUrl;
    private String status;
    private String completionPolicy;
    private String aiCopyRequestId;
}
