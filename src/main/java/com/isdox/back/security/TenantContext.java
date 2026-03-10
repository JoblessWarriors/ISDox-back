package com.isdox.back.security;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TenantContext {

    public static final UUID ANONYMOUS_TENANT_ID = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff");

    private static final ThreadLocal<UUID> currentTenant = new ThreadLocal<>();

    public static void setTenantId(UUID tenantId) {
        currentTenant.set(tenantId);
    }

    public static UUID getTenantId() {
        return currentTenant.get();
    }

    public static void clearTenant() {
        currentTenant.remove();
    }
}
