package com.unicorn.edumng.enrollsvc.infra.controller.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 수강생 목록 단건 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class StudentListItemDto {

    /** 수강생 ID */
    private String studentId;

    /** 수강생 이름 */
    private String name;

    /**
     * 수강 상태 (UI 표시용)
     * progress | completed | refund | pending-payment
     */
    private String status;

    /** 현재 수강 중인 강좌 ID */
    private String currentCourse;

    /** 입금 확인 힌트 (입금자명) */
    private String paymentMatchHint;

    /** 환불 가능 잔여 일수 */
    private Integer refundDayLeft;
}
