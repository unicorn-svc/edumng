package com.unicorn.edumng.enrollsvc.infra.gateway.impl;

import com.unicorn.edumng.enrollsvc.biz.domain.StudentProfile;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.StudentProfileReader;
import com.unicorn.edumng.enrollsvc.infra.gateway.entity.StudentProfileEntity;
import com.unicorn.edumng.enrollsvc.infra.gateway.repository.StudentProfileJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 수강생 프로필 Gateway 구현체
 *
 * <p>StudentProfileReader 아웃바운드 포트를 JPA로 구현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Component
@RequiredArgsConstructor
public class StudentProfileGateway implements StudentProfileReader {

    private final StudentProfileJpaRepository studentProfileJpaRepository;

    @Override
    public Optional<StudentProfile> findById(String studentId) {
        return studentProfileJpaRepository.findById(studentId)
                .map(StudentProfileEntity::toDomain);
    }

    @Override
    public Optional<StudentProfile> findByEmail(String email) {
        return studentProfileJpaRepository.findByEmail(email)
                .map(StudentProfileEntity::toDomain);
    }

    @Override
    public StudentProfile save(StudentProfile profile) {
        StudentProfileEntity entity = StudentProfileEntity.fromDomain(profile);
        return studentProfileJpaRepository.save(entity).toDomain();
    }
}
