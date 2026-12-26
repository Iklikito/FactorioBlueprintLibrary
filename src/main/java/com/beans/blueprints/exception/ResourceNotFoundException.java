package com.beans.blueprints.exception;

import org.springframework.context.support.DefaultMessageSourceResolvable;

import java.util.Locale;

/** Maps to HTTP 404. */
public class ResourceNotFoundException extends ApiException {

    /** "Post", 5 -> error.notFound with the resource name itself translated (resource.post). */
    public ResourceNotFoundException(String resource, Long id) {
        super("error.notFound",
                new DefaultMessageSourceResolvable(
                        new String[]{"resource." + resource.toLowerCase(Locale.ROOT)}, resource),
                String.valueOf(id)); // a String, so MessageFormat does not print 1,234
    }

    public ResourceNotFoundException(String messageKey) {
        super(messageKey);
    }
}
