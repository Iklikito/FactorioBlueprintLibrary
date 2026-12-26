package com.beans.blueprints.exception;

/** Maps to HTTP 400 for business-level input problems (empty file, unsupported file type...). */
public class BadRequestException extends ApiException {

    public BadRequestException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
