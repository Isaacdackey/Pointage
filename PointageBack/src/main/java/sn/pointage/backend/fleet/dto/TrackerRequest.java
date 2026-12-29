package sn.pointage.backend.fleet.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import sn.pointage.backend.fleet.model.TrackerStatus;

public record TrackerRequest(
    @NotBlank(message = "L'identifiant (IMEI) du traceur est obligatoire")
    String identifier,

    @NotBlank(message = "Le fournisseur est obligatoire")
    String vendor,

    @NotBlank(message = "Le modèle est obligatoire")
    String model,

    String protocol,
    TrackerStatus status,

    @Min(value = 0, message = "La batterie doit être comprise entre 0 et 100")
    @Max(value = 100, message = "La batterie doit être comprise entre 0 et 100")
    Integer batteryPercent,

    Long vehicleId
) {}
