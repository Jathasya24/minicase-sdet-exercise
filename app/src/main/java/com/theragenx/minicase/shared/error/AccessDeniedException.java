package com.theragenx.minicase.shared.error;

/** The caller is known but may not do this. Answered with 403. */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
