package com.unicorn.edumng.enrollsvc.infra.gateway.repository;

import com.unicorn.edumng.enrollsvc.infra.gateway.entity.StudentProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 수강생 프로필 JPA 레포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface StudentProfileJpaRepository extends JpaRepository<StudentProfileEntity, String> {

    /**
     * 이메일로 수강생 조회
     */
    Optional<StudentProfileEntity> findByEmail(String email);
}
