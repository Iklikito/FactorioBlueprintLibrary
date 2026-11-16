package com.beans.blueprints.exception;

/** Maps to HTTP 400 for business-level input problems (empty file, unsupported file type...). */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
