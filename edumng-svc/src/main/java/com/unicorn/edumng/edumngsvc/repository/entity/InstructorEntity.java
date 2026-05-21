package com.unicorn.edumng.edumngsvc.repository.entity;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import com.unicorn.edumng.edumngsvc.domain.Instructor;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.*;

/**
 * 강사 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "instructor", schema = "edumng_svc")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InstructorEntity extends BaseTimeEntity {

    @Id
    @Column(name = "instructor_id", length = 40)
    private String instructorId;

    @Column(name = "email", length = 255, nullable = false, unique = true)
    private String email;

    @Column(name = "instructor_name", length = 80, nullable = false)
    private String instructorName;

    @Column(name = "business_no", length = 20, nullable = false)
    private String businessNo;

    @Column(name = "tax_type", length = 20, nullable = false)
    private String taxType;

    @Column(name = "industry_code", length = 20)
    private String industryCode;

    @Column(name = "onboarding_status", length = 20, nullable = false)
    private String onboardingStatus;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "bank_credential", columnDefinition = "jsonb")
    private String bankCredential;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "terms_profile", columnDefinition = "jsonb")
    private String termsProfile;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "instructor_profiles", columnDefinition = "jsonb")
    private String instructorProfiles;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "credentials_status", columnDefinition = "jsonb")
    private String credentialsStatus;

    /**
     * 도메인 객체로 변환
     */
    public Instructor toDomain() {
        return Instructor.builder()
                .instructorId(instructorId)
                .email(email)
                .instructorName(instructorName)
                .businessNo(businessNo)
                .taxType(taxType)
                .industryCode(industryCode)
                .onboardingStatus(onboardingStatus)
                .bankCredential(bankCredential)
                .termsProfile(termsProfile)
                .instructorProfiles(instructorProfiles)
                .credentialsStatus(credentialsStatus)
                .build();
    }

    /**
     * 도메인 객체에서 엔티티 생성
     */
    public static InstructorEntity fromDomain(Instructor domain) {
        return InstructorEntity.builder()
                .instructorId(domain.getInstructorId())
                .email(domain.getEmail())
                .instructorName(domain.getInstructorName())
                .businessNo(domain.getBusinessNo())
                .taxType(domain.getTaxType())
                .industryCode(domain.getIndustryCode())
                .onboardingStatus(domain.getOnboardingStatus())
                .bankCredential(domain.getBankCredential())
                .termsProfile(domain.getTermsProfile())
                .instructorProfiles(domain.getInstructorProfiles())
                .credentialsStatus(domain.getCredentialsStatus())
                .build();
    }
}
