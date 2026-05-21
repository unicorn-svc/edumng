package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.edumngsvc.config.security.JwtTokenProvider;
import com.unicorn.edumng.edumngsvc.dto.request.AuthLoginRequest;
import com.unicorn.edumng.edumngsvc.dto.request.AuthRefreshRequest;
import com.unicorn.edumng.edumngsvc.dto.response.AuthLoginResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.InstructorEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.InstructorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final InstructorRepository instructorRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final BCryptPasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public AuthLoginResponse login(AuthLoginRequest request) {
        InstructorEntity instructor = instructorRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("로그인 실패: email={} 없음", request.getEmail());
                    return new BusinessException(ErrorCode.UNAUTHORIZED);
                });

        if (instructor.getPasswordHash() == null
                || !passwordEncoder.matches(request.getPassword(), instructor.getPasswordHash())) {
            log.warn("로그인 실패: 비밀번호 불일치 email={}", request.getEmail());
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        String accessToken = jwtTokenProvider.createToken(
                instructor.getInstructorId(), instructor.getInstructorName());
        String refreshToken = jwtTokenProvider.createRefreshToken(instructor.getInstructorId());

        log.info("로그인 성공: instructorId={}", instructor.getInstructorId());
        return AuthLoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .instructorId(instructor.getInstructorId())
                .instructorName(instructor.getInstructorName())
                .email(instructor.getEmail())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AuthLoginResponse refresh(AuthRefreshRequest request) {
        String refreshToken = request.getRefreshToken();
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        String userId = jwtTokenProvider.getUserId(refreshToken);
        InstructorEntity instructor = instructorRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));

        String newAccessToken = jwtTokenProvider.createToken(
                instructor.getInstructorId(), instructor.getInstructorName());
        String newRefreshToken = jwtTokenProvider.createRefreshToken(instructor.getInstructorId());

        return AuthLoginResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .instructorId(instructor.getInstructorId())
                .instructorName(instructor.getInstructorName())
                .email(instructor.getEmail())
                .build();
    }
}
