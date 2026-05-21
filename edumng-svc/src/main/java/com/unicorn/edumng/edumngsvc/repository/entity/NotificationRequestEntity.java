package com.unicorn.edumng.edumngsvc.repository.entity;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import com.unicorn.edumng.edumngsvc.domain.NotificationRequestDomain;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.*;

/**
 * 알림 요청 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "notification_request", schema = "edumng_svc")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequestEntity extends BaseTimeEntity {

    @Id
    @Column(name = "request_id", length = 40)
    private String requestId;

    @Column(name = "instructor_id", length = 40, nullable = false)
    private String instructorId;

    @Column(name = "template_key", length = 80, nullable = false)
    private String templateKey;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "channels", columnDefinition = "jsonb")
    private String channels;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "recipients", columnDefinition = "jsonb")
    private String recipients;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    /**
     * 도메인 객체로 변환
     */
    public NotificationRequestDomain toDomain() {
        return NotificationRequestDomain.builder()
                .requestId(requestId)
                .instructorId(instructorId)
                .templateKey(templateKey)
                .channels(channels)
                .recipients(recipients)
                .status(status)
                .build();
    }

    /**
     * 도메인 객체에서 엔티티 생성
     */
    public static NotificationRequestEntity fromDomain(NotificationRequestDomain domain) {
        return NotificationRequestEntity.builder()
                .requestId(domain.getRequestId())
                .instructorId(domain.getInstructorId())
                .templateKey(domain.getTemplateKey())
                .channels(domain.getChannels())
                .recipients(domain.getRecipients())
                .status(domain.getStatus())
                .build();
    }
}
