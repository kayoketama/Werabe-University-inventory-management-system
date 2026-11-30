package com.werabe.inventory.api.service;

import com.werabe.inventory.service.ActorProvider;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

/**
 * Applies the pre-existing REPORTS_EXPORT permission from the database-backed
 * RBAC model to report reads. No new permission is introduced.
 */
@Service
public class ReportAccessGuard {

    static final String REPORTS_EXPORT = "REPORTS_EXPORT";

    private final ActorProvider actorProvider;

    public ReportAccessGuard(ActorProvider actorProvider) {
        this.actorProvider = actorProvider;
    }

    public void requireReportAccess() {
        if (!actorProvider.hasPermission(REPORTS_EXPORT)) {
            throw new AccessDeniedException("Access denied");
        }
    }
}
