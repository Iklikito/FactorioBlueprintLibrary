package com.beans.blueprints.i18n;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;

/**
 * Looks up texts in the language of the CURRENT request. The locale is resolved from the request
 * directly because 401 errors are produced in the security filters, before Spring MVC has set it.
 */
@Component
public class Messages {

    private final MessageSource messageSource;
    private final LocaleResolver localeResolver;

    public Messages(MessageSource messageSource, LocaleResolver localeResolver) {
        this.messageSource = messageSource;
        this.localeResolver = localeResolver;
    }

    public Locale locale() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return localeResolver.resolveLocale(attributes.getRequest());
        }
        return LocaleContextHolder.getLocale();
    }

    /** Never throws: a missing key shows the key itself, which is easy to spot and fix. */
    public String get(String key, Object... args) {
        return messageSource.getMessage(key, args, key, locale());
    }

    public String getOrDefault(String key, String defaultText) {
        return messageSource.getMessage(key, null, defaultText, locale());
    }

    public HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }
}
