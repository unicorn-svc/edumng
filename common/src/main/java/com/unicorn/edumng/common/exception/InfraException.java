package com.unicorn.edumng.common.exception;

public class InfraException extends RuntimeException {

    private final ErrorCode errorCode;
    private final String detail;

    public InfraException(ErrorCode errorCode, String detail, Throwable cause) {
        super(errorCode.getMessage() + (detail != null ? ": " + detail : ""), cause);
        this.errorCode = errorCode;
        this.detail = detail;
    }

    public InfraException(ErrorCode errorCode, String detail) {
        this(errorCode, detail, null);
    }

    public InfraException(ErrorCode errorCode) {
        this(errorCode, null, null);
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public String getDetail() {
        return detail;
    }
}
