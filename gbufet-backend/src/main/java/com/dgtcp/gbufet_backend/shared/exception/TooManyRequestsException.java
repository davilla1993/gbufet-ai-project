package com.dgtcp.gbufet_backend.shared.exception;

/** Trop de requêtes sur une période donnée : réponse 429. */
public class TooManyRequestsException extends RuntimeException {

    public TooManyRequestsException(String message) {
        super(message);
    }
}
