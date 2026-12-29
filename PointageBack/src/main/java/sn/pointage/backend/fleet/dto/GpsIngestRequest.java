package sn.pointage.backend.fleet.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.Instant;

public record GpsIngestRequest(
    @NotNull(message = "Le véhicule est obligatoire")
    Long vehicleId,

    @NotBlank(message = "L'identifiant du tracker est obligatoire")
    String trackerId,

    @NotNull(message = "La latitude est obligatoire")
    @DecimalMin(value = "-90.0", message = "La latitude doit être comprise entre -90 et 90")
    @DecimalMax(value = "90.0", message = "La latitude doit être comprise entre -90 et 90")
    Double latitude,

    @NotNull(message = "La longitude est obligatoire")
    @DecimalMin(value = "-180.0", message = "La longitude doit être comprise entre -180 et 180")
    @DecimalMax(value = "180.0", message = "La longitude doit être comprise entre -180 et 180")
    Double longitude,

    @PositiveOrZero(message = "La vitesse ne peut pas être négative")
    @DecimalMax(value = "300.0", message = "La vitesse est hors plage réaliste")
    Double speedKph,

    @Min(value = 0, message = "Le cap doit être compris entre 0 et 359")
    @Max(value = 359, message = "Le cap doit être compris entre 0 et 359")
    Integer heading,

    Boolean ignition,
    Instant eventTime
) {}
