package com.dalchini.common.exception;

import lombok.Getter;

@Getter
public class InvalidStateTransitionException extends RuntimeException {
    private final String errorCode;

    public InvalidStateTransitionException(String message) {
        super(message);
        this.errorCode = "INVALID_STATE_TRANSITION";
    }

    public InvalidStateTransitionException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
}
