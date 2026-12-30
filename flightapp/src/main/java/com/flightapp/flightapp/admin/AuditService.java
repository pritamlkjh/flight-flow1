package com.flightapp.flightapp.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository auditLogRepository;

    public void record(String actorEmail, String action, String entityType, String entityId, String beforeJson, String afterJson) {
        auditLogRepository.save(AuditLog.builder()
            .actorEmail(actorEmail != null ? actorEmail : "system@flightflow.in")
            .action(action)
            .entityType(entityType)
            .entityId(entityId)
            .beforeJson(beforeJson)
            .afterJson(afterJson)
            .build());
    }
}
