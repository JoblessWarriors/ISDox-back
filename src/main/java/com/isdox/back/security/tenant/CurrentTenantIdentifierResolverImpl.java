package com.isdox.back.security.tenant;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.stereotype.Component;

import java.util.UUID;

import static com.isdox.back.security.tenant.TenantContext.ANONYMOUS_TENANT_ID;
import static com.isdox.back.security.tenant.TenantContext.getTenantId;
import static com.isdox.back.security.tenant.TenantContext.isRootTenant;

@Component
public class CurrentTenantIdentifierResolverImpl implements CurrentTenantIdentifierResolver<UUID> {

    @Override
    public UUID resolveCurrentTenantIdentifier() {
        UUID tenantId = getTenantId();
        if (tenantId != null) {
            return tenantId;
        }

        return ANONYMOUS_TENANT_ID;
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return true;
    }

    @Override
    public boolean isRoot(UUID tenantId) {
        return isRootTenant();
    }
}

