package com.unicorn.edumng.common.security;

import java.util.Collections;
import java.util.Set;

public record UserPrincipal(
        String userId,
        String tenantId,
        Set<String> roles
) {
    public UserPrincipal(String userId, String tenantId, Set<String> roles) {
        this.userId = userId;
        this.tenantId = tenantId;
        this.roles = roles != null ? Collections.unmodifiableSet(roles) : Collections.emptySet();
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }
}
