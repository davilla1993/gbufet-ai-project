package com.dgtcp.gbufet_backend.shared.exception;

import lombok.Getter;

@Getter
public class GbufetException extends RuntimeException {
    private final String message;
    /** Code machine optionnel, recopié dans {@code ErrorResponse.code} (cf. ErrorCodes). */
    private final String code;

    public GbufetException(String message) {
        this(message, null);
    }

    public GbufetException(String message, String code) {
        super(message);
        this.message = message;
        this.code = code;
    }
}
