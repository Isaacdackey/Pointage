package sn.pointage.backend.fleet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record DriverRequest(
    @NotBlank(message = "Le nom complet du chauffeur est obligatoire")
    String fullName,

    @NotBlank(message = "Le numéro de permis est obligatoire")
    String licenseNumber,

    @NotBlank(message = "Le téléphone est obligatoire")
    String phone,

    @Pattern(regexp = "ACTIF|CONGE|SUSPENDU", message = "Statut invalide (ACTIF, CONGE, SUSPENDU)")
    String status,

    Long assignedVehicleId
) {}
