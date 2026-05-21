package com.unicorn.edumng.enrollsvc.biz.usecase.out;

import com.unicorn.edumng.enrollsvc.biz.domain.StudentProfile;

import java.util.Optional;

/**
 * 수강생 프로필 조회·저장 아웃바운드 UseCase
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface StudentProfileReader {

    /**
     * 수강생 ID로 프로필을 조회한다.
     *
     * @param studentId 수강생 ID
     * @return 수강생 프로필 (없으면 empty)
     */
    Optional<StudentProfile> findById(String studentId);

    /**
     * 이메일로 수강생 ID를 조회한다.
     *
     * @param email 이메일
     * @return 수강생 프로필 (없으면 empty)
     */
    Optional<StudentProfile> findByEmail(String email);

    /**
     * 수강생 프로필을 저장한다.
     *
     * @param profile 저장할 프로필
     * @return 저장된 프로필
     */
    StudentProfile save(StudentProfile profile);
}
