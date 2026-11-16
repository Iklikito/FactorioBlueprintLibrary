package com.beans.blueprints.exception;

/** Maps to HTTP 500: the disk failed, not the client. */
public class StorageException extends RuntimeException {

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
