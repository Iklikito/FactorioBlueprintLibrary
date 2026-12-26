package com.beans.blueprints.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/** Security audit trail. Logs who and why, never the password or the Authorization header. */
@Component
public class AuthenticationAuditListener {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationAuditListener.class);

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        log.warn("Authentication failed for user '{}': {}",
                LogSafe.clean(event.getAuthentication().getName()),
                event.getException().getClass().getSimpleName());
    }

    /** Basic auth authenticates every request, so successes are only interesting while debugging. */
    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        log.debug("Authenticated user '{}'", LogSafe.clean(event.getAuthentication().getName()));
    }
}
