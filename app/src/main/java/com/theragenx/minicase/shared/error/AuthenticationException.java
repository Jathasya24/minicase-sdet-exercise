package com.theragenx.minicase.shared.error;

/** The caller sent no token or an unknown one. Answered with 401. */
public class AuthenticationException extends RuntimeException {

    public AuthenticationException(String message) {
        super(message);
    }
}
