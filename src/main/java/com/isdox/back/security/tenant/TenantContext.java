package com.isdox.back.security.tenant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TenantContext {

    public static final UUID ANONYMOUS_TENANT_ID = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff");

    private static final ThreadLocal<UUID> currentTenant = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> rootTenant = ThreadLocal.withInitial(() -> false);

    public static void setTenantId(UUID tenantId) {
        currentTenant.set(tenantId);
    }

    public static UUID getTenantId() {
        return currentTenant.get();
    }

    public static void clearTenant() {
        currentTenant.remove();
    }

    public static void setRootTenant(boolean isRoot) {
        rootTenant.set(isRoot);
    }

    public static boolean isRootTenant() {
        return rootTenant.get();
    }

    public static void clearRootTenant() {
        rootTenant.remove();
    }
}
