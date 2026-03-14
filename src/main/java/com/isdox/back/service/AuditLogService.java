package com.isdox.back.service;

import com.isdox.back.domain.AuditLog;
import com.isdox.back.domain.enums.AuditAction;
import com.isdox.back.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.UUID;

import static com.isdox.back.security.tenant.TenantContext.clearTenant;
import static com.isdox.back.security.tenant.TenantContext.getTenantId;
import static com.isdox.back.security.tenant.TenantContext.setTenantId;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Async
    public void logAction(UUID institutionId, UUID actorId, String actorName, AuditAction action, String entityType, String entityId, String changes, String ipAddress) {
        log.debug("Asynchronously logging action: {} by user: {} for institution: {} on entity: {} ({})", action, actorId, institutionId, entityType, entityId);
        
        UUID originalTenantId = getTenantId();
        
        if (institutionId != null) {
            setTenantId(institutionId);
        }

        try {
            AuditLog auditLog = AuditLog.builder()
                    .institutionId(institutionId)
                    .actorId(actorId)
                    .actorName(actorName != null ? actorName : "Unknown")
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .changes(changes)
                    .ipAddress(ipAddress)
                    .build();
                    
            auditLogRepository.save(auditLog);
            log.debug("AuditLog saved successfully");
        } finally {
            if (originalTenantId != null) {
                setTenantId(originalTenantId);
            } else {
                clearTenant();
            }
        }
    }
}

