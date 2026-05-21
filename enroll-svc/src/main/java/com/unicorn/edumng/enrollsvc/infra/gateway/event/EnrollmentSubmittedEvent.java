package com.unicorn.edumng.enrollsvc.infra.gateway.event;

import com.unicorn.edumng.common.domain.BaseDomainEvent;
import com.unicorn.edumng.enrollsvc.biz.domain.Enrollment;
import lombok.Getter;

/**
 * EnrollmentSubmitted 도메인 이벤트
 *
 * <p>수강신청 접수 완료 시 발행. MSK 토픽: edumng.enrollment.submitted</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
public class EnrollmentSubmittedEvent extends BaseDomainEvent {

    public static final String EVENT_TYPE = "EnrollmentSubmitted";

    private final String enrollmentId;
    private final String courseId;
    private final String studentId;
    private final String studentEmail;
    private final String status;

    private EnrollmentSubmittedEvent(Enrollment enrollment) {
        super(enrollment.getEnrollmentId(), null);
        this.enrollmentId = enrollment.getEnrollmentId();
        this.courseId = enrollment.getCourseId();
        this.studentId = enrollment.getStudentId();
        this.studentEmail = enrollment.getStudentEmail();
        this.status = enrollment.getStatus().name();
    }

    /**
     * 수강신청 도메인으로부터 이벤트 생성
     *
     * @param enrollment 수강신청
     * @return EnrollmentSubmittedEvent
     */
    public static EnrollmentSubmittedEvent of(Enrollment enrollment) {
        return new EnrollmentSubmittedEvent(enrollment);
    }

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }
}
