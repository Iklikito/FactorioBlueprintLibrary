package com.beans.blueprints.i18n;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.Locale;

/**
 * Picks the response language: ?lang=en wins, otherwise the Accept-Language header, otherwise the
 * default (Georgian). Unsupported languages such as fr also fall back to the default.
 * Stateless, like the rest of the API: nothing is stored in a session or cookie.
 */
public class RequestLocaleResolver extends AcceptHeaderLocaleResolver {

    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        String lang = request.getParameter("lang");
        if (lang != null && !lang.isBlank()) {
            Locale wanted = Locale.forLanguageTag(lang.trim());
            for (Locale supported : getSupportedLocales()) {
                if (supported.getLanguage().equals(wanted.getLanguage())) {
                    return supported;
                }
            }
        }
        return super.resolveLocale(request);
    }
}
