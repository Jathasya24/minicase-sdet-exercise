package com.theragenx.minicase.shared.error;

/** The requested resource does not exist. Answered with 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
