package com.example.crm.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

public final class CustomerAccess {
    private CustomerAccess() {
    }

    public static Long clientScope(Authentication authentication) {
        boolean customer = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_CUSTOMER"));
        if (!customer) {
            return null;
        }
        if (authentication.getPrincipal() instanceof CrmPrincipal principal && principal.clientId() != null) {
            return principal.clientId();
        }
        throw new AccessDeniedException("Аккаунт не связан с клиентом.");
    }

    public static void requireClient(Long clientScope, Long requestedClientId) {
        if (clientScope != null && !clientScope.equals(requestedClientId)) {
            throw new AccessDeniedException("Данные другого клиента.");
        }
    }
}
