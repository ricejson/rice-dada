package com.rice.dada.exception;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public static void require(boolean condition, int code, String message) {
        if (!condition) {
            throw new BusinessException(code, message);
        }
    }
}
