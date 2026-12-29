package sn.pointage.backend.fleet.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.pointage.backend.alert.model.Alert;
import sn.pointage.backend.alert.model.AlertSeverity;
import sn.pointage.backend.alert.model.AlertStatus;
import sn.pointage.backend.alert.model.AlertType;
import sn.pointage.backend.alert.repository.AlertRepository;
import sn.pointage.backend.fleet.dto.DriverRequest;
import sn.pointage.backend.fleet.dto.GpsIngestRequest;
import sn.pointage.backend.fleet.dto.TrackerRequest;
import sn.pointage.backend.fleet.dto.VehicleRequest;
import sn.pointage.backend.fleet.model.*;
import sn.pointage.backend.fleet.repository.*;
import sn.pointage.backend.settings.model.SystemSettings;
import sn.pointage.backend.settings.repository.SystemSettingsRepository;
import sn.pointage.backend.shared.exception.EntityExistException;
import sn.pointage.backend.shared.exception.EntityNotFoundException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class FleetService {

    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final TrackerRepository trackerRepository;
    private final GpsPositionRepository gpsPositionRepository;
    private final AlertRepository alertRepository;
    private final double maxSpeedKph;

    @Autowired(required = false)
    private TelemetryBroadcaster telemetryBroadcaster;

    @Autowired(required = false)
    private SystemSettingsRepository systemSettingsRepository;

    public FleetService(
        VehicleRepository vehicleRepository,
        DriverRepository driverRepository,
        TrackerRepository trackerRepository,
        GpsPositionRepository gpsPositionRepository,
        AlertRepository alertRepository,
        @Value("${app.telematics.max-speed-kph:90}") double maxSpeedKph
    ) {
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.trackerRepository = trackerRepository;
        this.gpsPositionRepository = gpsPositionRepository;
        this.alertRepository = alertRepository;
        this.maxSpeedKph = maxSpeedKph;
    }

    // --- Véhicules ---
    @Transactional(readOnly = true)
    public List<Vehicle> getAllVehicles() {
        return vehicleRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Vehicle getVehicleById(Long id) {
        return vehicleRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Véhicule non trouvé avec l'ID: " + id));
    }

    public Vehicle createVehicle(VehicleRequest request) {
        if (vehicleRepository.findByRegistrationNumber(request.registrationNumber().trim()).isPresent()) {
            throw new EntityExistException("Un véhicule avec cette immatriculation existe déjà: " + request.registrationNumber());
        }

        Vehicle v = new Vehicle();
        copyProperties(request, v);
        return vehicleRepository.save(v);
    }

    public Vehicle updateVehicle(Long id, VehicleRequest request) {
        Vehicle v = getVehicleById(id);
        copyProperties(request, v);
        return vehicleRepository.save(v);
    }

    public void deleteVehicle(Long id) {
        if (!vehicleRepository.existsById(id)) {
            throw new EntityNotFoundException("Véhicule non trouvé avec l'ID: " + id);
        }
        vehicleRepository.deleteById(id);
    }

    private void copyProperties(VehicleRequest request, Vehicle v) {
        v.setRegistrationNumber(request.registrationNumber().trim());
        v.setMake(request.make().trim());
        v.setModel(request.model().trim());
        v.setType(request.type());
        if (request.status() != null) v.setStatus(request.status());
        v.setCurrentTrackerId(request.currentTrackerId());
        v.setAssignedDriverId(request.assignedDriverId());
        if (request.odometerKm() != null) v.setOdometerKm(request.odometerKm());
        v.setTechnicalInspectionExpiry(request.technicalInspectionExpiry());
        v.setInsuranceExpiry(request.insuranceExpiry());
        v.setRegistrationCardNumber(request.registrationCardNumber());
        if (request.canCutEngineRemotely() != null) v.setCanCutEngineRemotely(request.canCutEngineRemotely());

        if (request.assignedDriverId() != null) {
            driverRepository.findById(request.assignedDriverId()).ifPresent(d -> {
                v.setAssignedDriverName(d.getFullName());
                v.setAssignedDriverPhone(d.getPhone());
            });
        }
    }

    // --- Télématique Passive (GPS Ingestion deduplication + anti-recul) ---
    public GpsPosition recordGpsPosition(GpsIngestRequest request) {
        Vehicle v = getVehicleById(request.vehicleId());
        Instant eventTime = request.eventTime() != null ? request.eventTime() : Instant.now();
        String trackerId = request.trackerId().trim();

        // Deduplication stricte (trackerId, eventTime)
        Optional<GpsPosition> existing = gpsPositionRepository.findByTrackerIdAndEventTime(trackerId, eventTime);
        if (existing.isPresent()) {
            return existing.get();
        }

        double speed = request.speedKph() != null ? request.speedKph() : 0.0;

        GpsPosition pos = new GpsPosition();
        pos.setVehicleId(v.getId());
        pos.setTrackerId(trackerId);
        pos.setLatitude(request.latitude());
        pos.setLongitude(request.longitude());
        pos.setSpeedKph(speed);
        pos.setHeading(request.heading() != null ? request.heading() : 0);
        pos.setIgnition(request.ignition() != null ? request.ignition() : false);
        pos.setEventTime(eventTime);
        pos.setReceivedAt(Instant.now());

        GpsPosition saved = gpsPositionRepository.save(pos);

        // Anti-hors-sequence : ne jamais ecraser une position plus recente par un paquet retarde
        if (v.getLastGpsTime() == null || !saved.getEventTime().isBefore(v.getLastGpsTime())) {
            v.setLastLatitude(saved.getLatitude());
            v.setLastLongitude(saved.getLongitude());
            v.setLastSpeedKph(saved.getSpeedKph());
            v.setLastHeading(saved.getHeading());
            v.setLastIgnition(saved.getIgnition());
            v.setLastGpsTime(saved.getEventTime());
            vehicleRepository.save(v);
        }

        // Mettre à jour le traceur lastSeenAt
        trackerRepository.findByIdentifier(trackerId).ifPresent(t -> {
            if (t.getLastSeenAt() == null || !saved.getReceivedAt().isBefore(t.getLastSeenAt())) {
                t.setLastSeenAt(saved.getReceivedAt());
            }
            t.setVehicleId(v.getId());
            trackerRepository.save(t);
        });

        // Diffusion temps reel WebSocket STOMP
        if (telemetryBroadcaster != null) {
            telemetryBroadcaster.broadcastPosition(saved);
        }

        // Seuil dynamique depuis system_settings (ou valeur env par defaut)
        double effectiveMaxSpeed = maxSpeedKph;
        if (systemSettingsRepository != null) {
            effectiveMaxSpeed = systemSettingsRepository.findById(SystemSettings.SINGLETON_ID)
                .map(s -> s.getMaxSpeedKph().doubleValue())
                .orElse(maxSpeedKph);
        }

        // Detection automatique d'exces de vitesse
        if (speed > effectiveMaxSpeed) {
            Alert alert = new Alert();
            alert.setType(AlertType.EXCES_VITESSE);
            alert.setSeverity(speed > effectiveMaxSpeed + 20 ? AlertSeverity.CRITIQUE : AlertSeverity.MAJEURE);
            alert.setStatus(AlertStatus.NOUVELLE);
            alert.setVehicleId(v.getId());
            alert.setVehicleReg(v.getRegistrationNumber());
            alert.setDriverName(v.getAssignedDriverName());
            alert.setOccurredAt(saved.getEventTime());
            alert.setCurrentSpeedKph(speed);
            alert.setMaxSpeedAllowed(effectiveMaxSpeed);
            alert.setDescription(String.format(
                "Excès de vitesse détecté : %.1f km/h (seuil autorisé : %.0f km/h)",
                speed, effectiveMaxSpeed
            ));
            Alert savedAlert = alertRepository.save(alert);
            if (telemetryBroadcaster != null) {
                telemetryBroadcaster.broadcastAlert(savedAlert);
            }
        }

        return saved;
    }

    // --- Chauffeurs (Driver) ---
    @Transactional(readOnly = true)
    public List<Driver> getAllDrivers() {
        return driverRepository.findAll();
    }

    public Driver createDriver(DriverRequest request) {
        Driver driver = new Driver();
        driver.setFullName(request.fullName().trim());
        driver.setLicenseNumber(request.licenseNumber().trim());
        driver.setPhone(request.phone().trim());
        driver.setStatus(request.status() != null ? request.status() : "ACTIF");
        driver.setAssignedVehicleId(request.assignedVehicleId());
        return driverRepository.save(driver);
    }

    // --- Traceurs (Tracker) ---
    @Transactional(readOnly = true)
    public List<Tracker> getAllTrackers() {
        return trackerRepository.findAll();
    }

    public Tracker createTracker(TrackerRequest request) {
        if (trackerRepository.findByIdentifier(request.identifier().trim()).isPresent()) {
            throw new EntityExistException("Un traceur avec cet identifiant existe déjà: " + request.identifier());
        }
        Tracker tracker = new Tracker();
        tracker.setIdentifier(request.identifier().trim());
        tracker.setVendor(request.vendor().trim());
        tracker.setModel(request.model().trim());
        tracker.setProtocol(request.protocol() != null && !request.protocol().isBlank() ? request.protocol().trim() : "TCP/GT06");
        tracker.setStatus(request.status() != null ? request.status() : TrackerStatus.ACTIF);
        tracker.setBatteryPercent(request.batteryPercent() != null ? request.batteryPercent() : 100);
        tracker.setVehicleId(request.vehicleId());
        return trackerRepository.save(tracker);
    }
}
