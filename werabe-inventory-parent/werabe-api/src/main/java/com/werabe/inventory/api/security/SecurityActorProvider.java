package com.werabe.inventory.api.security;

import com.werabe.inventory.service.ActorProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

/**
 * Reads the current actor from Spring Security's SecurityContext.
 * There is no static/global session state and no fallback user ID.
 */
@Component
public class SecurityActorProvider implements ActorProvider {

    @Override
    public Integer getCurrentUserId() {
        return currentPrincipal().map(ApiUserPrincipal::userId).orElse(null);
    }

    @Override
    public String getCurrentUsername() {
        return currentPrincipal()
                .map(ApiUserPrincipal::username)
                .filter(username -> !username.isBlank())
                .orElse("system");
    }

    @Override
    public String getCurrentUserDisplayName() {
        return getCurrentUsername();
    }

    @Override
    public Set<String> getRoles() {
        return currentPrincipal().map(ApiUserPrincipal::roles).orElseGet(Set::of);
    }

    @Override
    public Set<String> getPermissions() {
        return currentPrincipal().map(ApiUserPrincipal::permissions).orElseGet(Set::of);
    }

    private Optional<ApiUserPrincipal> currentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        if (authentication.getPrincipal() instanceof ApiUserPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }
}
