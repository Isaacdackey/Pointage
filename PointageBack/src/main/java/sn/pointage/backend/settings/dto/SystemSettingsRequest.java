package sn.pointage.backend.settings.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SystemSettingsRequest(
    @NotNull @Min(40) @Max(150)
    Integer maxSpeedKph,

    @NotNull @Min(5) @Max(120)
    Integer signalLossMinutes,

    @NotNull @Min(5) @Max(60)
    Integer departureDelayToleranceMinutes,

    @NotNull @Min(100) @Max(5000)
    Integer geofenceRadiusMeters
) {}
