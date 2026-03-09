package com.isdox.back.security;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

import static com.isdox.back.security.TenantContext.SYSTEM_TENANT_ID;
import static com.isdox.back.security.TenantContext.getTenantId;

@Component
public class CurrentTenantIdentifierResolverImpl implements CurrentTenantIdentifierResolver<UUID> {

    @Override
    public UUID resolveCurrentTenantIdentifier() {
        UUID tenantId = getTenantId();
        if (tenantId != null) {
            return tenantId;
        }

        if (RequestContextHolder.getRequestAttributes() == null) {
            return SYSTEM_TENANT_ID;
        }


        ServletRequestAttributes attr = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        String authHeader = attr.getRequest().getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return SYSTEM_TENANT_ID;
        }
        
        throw new IllegalStateException("Tenant context is missing for the authenticated request. " +
                "The JWT must contain a 'tenantId' claim.");
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return true;
    }
}
