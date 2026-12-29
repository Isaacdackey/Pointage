package sn.pointage.backend.alert.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.pointage.backend.alert.dto.AlertRequest;
import sn.pointage.backend.alert.model.Alert;
import sn.pointage.backend.alert.model.AlertStatus;
import sn.pointage.backend.alert.repository.AlertRepository;
import sn.pointage.backend.fleet.model.Vehicle;
import sn.pointage.backend.fleet.repository.VehicleRepository;
import sn.pointage.backend.shared.exception.EntityNotFoundException;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class AlertService {

    private final AlertRepository alertRepository;
    private final VehicleRepository vehicleRepository;

    public AlertService(AlertRepository alertRepository, VehicleRepository vehicleRepository) {
        this.alertRepository = alertRepository;
        this.vehicleRepository = vehicleRepository;
    }

    @Transactional(readOnly = true)
    public List<Alert> getAllAlerts() {
        return alertRepository.findAllByOrderByOccurredAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Alert> getActiveAlerts() {
        return alertRepository.findByStatus(AlertStatus.NOUVELLE);
    }

    public Alert createAlert(AlertRequest request) {
        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
            .orElseThrow(() -> new EntityNotFoundException("Véhicule introuvable avec l'ID: " + request.vehicleId()));

        Alert alert = new Alert();
        alert.setType(request.type());
        alert.setSeverity(request.severity());
        alert.setStatus(AlertStatus.NOUVELLE);
        alert.setVehicleId(vehicle.getId());
        alert.setVehicleReg(vehicle.getRegistrationNumber());
        alert.setDriverName(request.driverName() != null ? request.driverName() : vehicle.getAssignedDriverName());
        alert.setMissionId(request.missionId());
        alert.setRouteInfo(request.routeInfo());
        alert.setDetectedLocation(request.detectedLocation());
        alert.setCurrentSpeedKph(request.currentSpeedKph());
        alert.setMaxSpeedAllowed(request.maxSpeedAllowed());
        alert.setDescription(request.description().trim());
        alert.setOccurredAt(Instant.now());
        return alertRepository.save(alert);
    }

    public Alert updateAlertStatus(Long id, AlertStatus status, String resolutionNote, String assignedTo, String actionType) {
        Alert alert = alertRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Alerte non trouvée avec l'ID: " + id));

        alert.setStatus(status);
        if (resolutionNote != null) alert.setResolutionNote(resolutionNote);
        if (assignedTo != null) alert.setAssignedTo(assignedTo);
        if (actionType != null) alert.setActionType(actionType);
        alert.setHandledAt(Instant.now());

        return alertRepository.save(alert);
    }
}
