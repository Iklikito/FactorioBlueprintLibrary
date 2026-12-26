package com.beans.blueprints.exception;

/** Maps to HTTP 403: the caller is known but may not touch someone else's post/review. */
public class ForbiddenException extends ApiException {

    public ForbiddenException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
