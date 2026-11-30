package com.werabe.inventory.api.service;

import com.werabe.inventory.service.ActorProvider;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

/**
 * Applies the existing USER_ADMIN permission from the database-backed RBAC
 * model to sensitive user/role/permission management facades.
 */
@Service
public class AdminAccessGuard {

    static final String USER_ADMIN = "USER_ADMIN";

    private final ActorProvider actorProvider;

    public AdminAccessGuard(ActorProvider actorProvider) {
        this.actorProvider = actorProvider;
    }

    public void requireUserAdmin() {
        if (!actorProvider.hasPermission(USER_ADMIN)) {
            throw new AccessDeniedException("Access denied");
        }
    }
}
