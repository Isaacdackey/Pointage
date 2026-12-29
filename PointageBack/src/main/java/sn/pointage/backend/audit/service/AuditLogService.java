package sn.pointage.backend.audit.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.pointage.backend.audit.model.AuditLog;
import sn.pointage.backend.audit.repository.AuditLogRepository;
import sn.pointage.backend.security.AuthenticatedUser;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public List<AuditLog> getRecentLogs() {
        return auditLogRepository.findTop200ByOrderByOccurredAtDesc();
    }

    @Transactional
    public void record(String action, String targetEntity, String details) {
        record(resolveActor(), resolveRole(), action, targetEntity, details, null);
    }

    @Transactional
    public void record(String actor, String role, String action, String targetEntity, String details, String ipAddress) {
        AuditLog entry = AuditLog.builder()
            .actor(actor != null ? actor : "system")
            .role(role != null ? role : "SYSTEM")
            .action(action)
            .targetEntity(targetEntity != null ? targetEntity : "-")
            .details(details)
            .ipAddress(ipAddress)
            .build();
        auditLogRepository.save(entry);
    }

    private String resolveActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user.email();
        }
        return "system";
    }

    private String resolveRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user.role().name();
        }
        return "SYSTEM";
    }
}
