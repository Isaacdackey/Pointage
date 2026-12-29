package sn.pointage.backend.audit.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import sn.pointage.backend.audit.model.AuditLog;
import sn.pointage.backend.audit.service.AuditLogService;
import sn.pointage.backend.shared.response.RestResponse;

import java.util.List;

@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<RestResponse<List<AuditLog>>> getRecentLogs() {
        return ResponseEntity.ok(RestResponse.success(
            auditLogService.getRecentLogs(),
            "Journal d'audit récupéré"
        ));
    }
}
