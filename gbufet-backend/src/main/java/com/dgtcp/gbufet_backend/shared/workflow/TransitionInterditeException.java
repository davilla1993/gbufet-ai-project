package com.dgtcp.gbufet_backend.shared.workflow;

import com.dgtcp.gbufet_backend.shared.exception.BusinessException;

/** Transition absente du circuit (400) : distincte des autres refus métier pour être tracée au journal. */
public class TransitionInterditeException extends BusinessException {
    public TransitionInterditeException(String message) {
        super(message);
    }
}
