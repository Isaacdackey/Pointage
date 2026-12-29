package sn.pointage.backend.settings.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import sn.pointage.backend.security.AuthenticatedUser;
import sn.pointage.backend.settings.dto.SystemSettingsRequest;
import sn.pointage.backend.settings.model.SystemSettings;
import sn.pointage.backend.settings.service.SystemSettingsService;
import sn.pointage.backend.shared.response.RestResponse;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SystemSettingsController {

    private final SystemSettingsService settingsService;

    @GetMapping
    public ResponseEntity<RestResponse<SystemSettings>> getSettings() {
        return ResponseEntity.ok(RestResponse.success(
            settingsService.getSettings(),
            "Paramètres télématiques récupérés"
        ));
    }

    @PutMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<RestResponse<SystemSettings>> updateSettings(
        @Valid @RequestBody SystemSettingsRequest request,
        @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        String email = actor != null ? actor.email() : "admin";
        SystemSettings updated = settingsService.updateSettings(request, email);
        return ResponseEntity.ok(RestResponse.success(updated, "Paramètres télématiques enregistrés"));
    }
}
