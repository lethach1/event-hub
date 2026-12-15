package com.eventhub.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<Long> currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof EventHubPrincipal eventHubPrincipal) {
            return Optional.of(eventHubPrincipal.getUserId());
        }
        return Optional.empty();
    }

    public static Long requireCurrentUserId() {
        return currentUserId().orElseThrow(() -> new IllegalStateException("Unauthenticated"));
    }
}
