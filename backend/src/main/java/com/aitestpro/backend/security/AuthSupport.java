package com.aitestpro.backend.security;

import com.aitestpro.backend.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Helper to read the authenticated Swing / API user from the SecurityContext.
 */
public final class AuthSupport {

    private AuthSupport() {
    }

    public static UserPrincipal requirePrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw new BusinessException("Please sign in to continue.");
        }
        return principal;
    }

    public static Long requireUserId() {
        return requirePrincipal().getId();
    }

    public static UserPrincipal currentPrincipalOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            return principal;
        }
        return null;
    }
}
