package com.dgtcp.gbufet_backend.auth.twofa.service;

/** Email non remis : message mal formé ou serveur SMTP injoignable / en refus. */
public class EmailDeliveryException extends RuntimeException {
    public EmailDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
