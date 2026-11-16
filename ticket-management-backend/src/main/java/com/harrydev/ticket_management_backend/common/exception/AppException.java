package com.harrydev.ticket_management_backend.common.exception;

import lombok.Getter;

@Getter

public class AppException extends RuntimeException {
    private ErrorCode errorCode;

    public AppException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}
