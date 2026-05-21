package com.unicorn.edumng.edumngsvc.repository.jpa;

import com.unicorn.edumng.edumngsvc.repository.entity.InstructorEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 강사 JPA 리포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface InstructorRepository extends JpaRepository<InstructorEntity, String> {

    /**
     * 이메일로 강사 조회
     */
    Optional<InstructorEntity> findByEmail(String email);
}
