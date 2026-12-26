package com.beans.blueprints.exception;

/**
 * Base of our business exceptions. It carries a message KEY (see messages*.properties), not text,
 * so the same exception can be shown in Georgian or English depending on the request.
 */
public abstract class ApiException extends RuntimeException {

    private final String messageKey;
    private final transient Object[] args;

    protected ApiException(String messageKey, Object... args) {
        super(messageKey);
        this.messageKey = messageKey;
        this.args = args;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public Object[] getArgs() {
        return args;
    }
}
