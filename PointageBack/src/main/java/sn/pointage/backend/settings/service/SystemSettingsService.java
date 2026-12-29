package sn.pointage.backend.settings.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.pointage.backend.audit.service.AuditLogService;
import sn.pointage.backend.settings.dto.SystemSettingsRequest;
import sn.pointage.backend.settings.model.SystemSettings;
import sn.pointage.backend.settings.repository.SystemSettingsRepository;

@Service
@RequiredArgsConstructor
public class SystemSettingsService {

    private final SystemSettingsRepository repository;
    private final AuditLogService auditLogService;

    @Value("${app.telematics.max-speed-kph:90}")
    private int defaultMaxSpeedKph;

    @Transactional(readOnly = true)
    public SystemSettings getSettings() {
        return repository.findById(SystemSettings.SINGLETON_ID)
            .orElseGet(() -> SystemSettings.builder()
                .id(SystemSettings.SINGLETON_ID)
                .maxSpeedKph(defaultMaxSpeedKph)
                .signalLossMinutes(15)
                .departureDelayToleranceMinutes(20)
                .geofenceRadiusMeters(500)
                .build());
    }

    @Transactional
    public SystemSettings updateSettings(SystemSettingsRequest request, String actorEmail) {
        SystemSettings current = repository.findById(SystemSettings.SINGLETON_ID)
            .orElseGet(() -> SystemSettings.builder().id(SystemSettings.SINGLETON_ID).build());

        current.setMaxSpeedKph(request.maxSpeedKph());
        current.setSignalLossMinutes(request.signalLossMinutes());
        current.setDepartureDelayToleranceMinutes(request.departureDelayToleranceMinutes());
        current.setGeofenceRadiusMeters(request.geofenceRadiusMeters());
        current.setUpdatedBy(actorEmail);

        SystemSettings saved = repository.save(current);

        auditLogService.record(
            "CONFIG_RULE_UPDATE",
            "Seuils télématiques globaux",
            String.format(
                "Vitesse=%d km/h, Silence=%d min, Retard=%d min, Rayon=%d m",
                saved.getMaxSpeedKph(),
                saved.getSignalLossMinutes(),
                saved.getDepartureDelayToleranceMinutes(),
                saved.getGeofenceRadiusMeters()
            )
        );
        return saved;
    }
}
