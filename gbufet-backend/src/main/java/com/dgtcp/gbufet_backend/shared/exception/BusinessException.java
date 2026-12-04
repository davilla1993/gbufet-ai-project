package com.dgtcp.gbufet_backend.shared.exception;

public class BusinessException extends GbufetException {
    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, String code) {
        super(message, code);
    }
}
