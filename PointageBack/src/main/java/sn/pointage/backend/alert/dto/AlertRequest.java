package sn.pointage.backend.alert.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import sn.pointage.backend.alert.model.AlertSeverity;
import sn.pointage.backend.alert.model.AlertType;

public record AlertRequest(
    @NotNull(message = "Le type d'alerte est obligatoire")
    AlertType type,

    @NotNull(message = "La sévérité est obligatoire")
    AlertSeverity severity,

    @NotNull(message = "Le véhicule est obligatoire")
    Long vehicleId,

    @NotBlank(message = "La description est obligatoire")
    String description,

    String driverName,
    Long missionId,
    String routeInfo,
    String detectedLocation,
    Double currentSpeedKph,
    Double maxSpeedAllowed
) {}
