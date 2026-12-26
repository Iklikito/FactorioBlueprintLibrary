package com.beans.blueprints.exception;

/** Maps to HTTP 409, e.g. username or email already taken. */
public class ConflictException extends ApiException {

    public ConflictException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
