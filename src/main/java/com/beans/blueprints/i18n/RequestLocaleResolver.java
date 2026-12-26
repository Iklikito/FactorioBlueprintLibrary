package com.beans.blueprints.i18n;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.Locale;

/**
 * Picks the response language: ?lang=en wins, otherwise the Accept-Language header, otherwise the
 * default (Georgian). Unsupported languages such as fr also fall back to the default, even if
 * the browser sends Accept-Language: en together with ?lang=fr.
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
            // An explicit but unsupported ?lang=fr means "not available": use the default, not the header
            return getDefaultLocale();
        }
        return super.resolveLocale(request);
    }
}
