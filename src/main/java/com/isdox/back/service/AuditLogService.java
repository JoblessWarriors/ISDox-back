package com.isdox.back.service;

import com.isdox.back.domain.AuditLog;
import com.isdox.back.domain.enums.AuditAction;
import com.isdox.back.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Async
    public void logAction(UUID actorId, String actorName, AuditAction action, String entityType, String entityId, String changes, String ipAddress) {
        log.debug("Asynchronously logging action: {} by user: {} on entity: {} ({})", action, actorId, entityType, entityId);
        
        AuditLog auditLog = AuditLog.builder()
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
    }
}
