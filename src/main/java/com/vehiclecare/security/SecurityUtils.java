package com.vehiclecare.security;

import com.vehiclecare.entity.Role;
import com.vehiclecare.exception.ForbiddenException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<AuthenticatedUser> optionalCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            return Optional.empty();
        }
        return Optional.of(user);
    }

    public static AuthenticatedUser currentUser() {
        return optionalCurrentUser()
                .orElseThrow(() -> new ForbiddenException("Authentication required."));
    }

    public static UUID currentUserId() {
        return currentUser().getId();
    }

    public static boolean isAdmin() {
        return optionalCurrentUser().map(user -> user.getRole() == Role.ADMIN).orElse(false);
    }

    public static void requireAdmin() {
        if (!isAdmin()) {
            throw new ForbiddenException("Administrator access is required.");
        }
    }

    public static void requireSelfOrAdmin(UUID ownerId) {
        AuthenticatedUser user = currentUser();
        if (user.getRole() != Role.ADMIN && !user.getId().equals(ownerId)) {
            throw new ForbiddenException("You cannot access another customer's information.");
        }
    }
}
