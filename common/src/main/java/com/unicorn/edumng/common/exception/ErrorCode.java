package com.unicorn.edumng.common.exception;

public enum ErrorCode {

    VALIDATION_ERROR("입력값 검증 오류"),
    NOT_FOUND("요청한 리소스를 찾을 수 없음"),
    CONFLICT("리소스 충돌 또는 중복"),
    UNAUTHORIZED("인증되지 않은 요청"),
    FORBIDDEN("접근 권한 없음"),
    EXTERNAL_TIMEOUT("외부 서비스 응답 타임아웃"),
    RATE_LIMITED("요청 횟수 초과"),
    INTERNAL_ERROR("서버 내부 오류");

    private final String message;

    ErrorCode(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
