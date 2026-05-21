package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CourseListItemResponse {
    private String courseId;
    private String title;
    private String status;
    private int sessions;
    private int price;
    private int capacity;
    private int enrolledCount;
    private int paidCount;
    private int pendingCount;
    private int cancelledCount;
    private Integer dDay;
    private Integer currentSession;
    private Integer attendanceRate;
    private Integer completionRate;
    private Integer reviewCount;
    private Integer repurchaseEstimate;
}
