package com.werabe.inventory.service;

import java.util.Set;

/**
 * Provides the current actor to business services.
 *
 * <p>This interface is intentionally framework-neutral. Desktop and web
 * adapters can implement it without changing service logic.</p>
 */
public interface ActorProvider {

    Integer getCurrentUserId();

    default String getCurrentUsername() {
        return "system";
    }

    /**
     * Display name used by audit descriptions. Adapters can override this with
     * the user's full name; the default keeps this interface framework-neutral.
     */
    default String getCurrentUserDisplayName() {
        return getCurrentUsername();
    }

    default Set<String> getRoles() {
        return Set.of();
    }

    default Set<String> getPermissions() {
        return Set.of();
    }

    /**
     * Mirrors the existing desktop authorization rule: administrators are
     * always allowed; otherwise the exact permission code must be present.
     */
    default boolean hasPermission(String permissionCode) {
        boolean admin = getRoles().stream().anyMatch(role -> role.equalsIgnoreCase("ADMIN"));
        return admin || getPermissions().contains(permissionCode);
    }

    ActorProvider NO_ACTOR = new ActorProvider() {
        @Override
        public Integer getCurrentUserId() {
            return null;
        }

        @Override
        public String getCurrentUsername() {
            return "system";
        }

        @Override
        public Set<String> getRoles() {
            return Set.of();
        }

        @Override
        public Set<String> getPermissions() {
            return Set.of();
        }
    };
}
