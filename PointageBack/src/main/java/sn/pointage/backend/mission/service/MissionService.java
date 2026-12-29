package sn.pointage.backend.mission.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.pointage.backend.fleet.model.Driver;
import sn.pointage.backend.fleet.model.Vehicle;
import sn.pointage.backend.fleet.model.VehicleStatus;
import sn.pointage.backend.fleet.repository.DriverRepository;
import sn.pointage.backend.fleet.repository.VehicleRepository;
import sn.pointage.backend.mission.dto.MissionRequest;
import sn.pointage.backend.mission.model.Mission;
import sn.pointage.backend.mission.model.MissionStatus;
import sn.pointage.backend.mission.repository.MissionRepository;
import sn.pointage.backend.shared.exception.EntityExistException;
import sn.pointage.backend.shared.exception.EntityNotFoundException;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class MissionService {

    private static final Set<MissionStatus> ACTIVE_STATUSES = Set.of(
        MissionStatus.PLANIFIEE,
        MissionStatus.DEMANDE_DEMARRAGE,
        MissionStatus.EN_COURS,
        MissionStatus.EN_PAUSE,
        MissionStatus.EN_ANOMALIE
    );
    private static final SecureRandom RANDOM = new SecureRandom();

    private final MissionRepository missionRepository;
    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;

    public MissionService(MissionRepository missionRepository,
                          VehicleRepository vehicleRepository,
                          DriverRepository driverRepository) {
        this.missionRepository = missionRepository;
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
    }

    @Transactional(readOnly = true)
    public List<Mission> getAllMissions() {
        return missionRepository.findAllByOrderByPlannedStartTimeDesc();
    }

    @Transactional(readOnly = true)
    public Mission getMissionById(Long id) {
        return missionRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Mission non trouvée avec l'ID: " + id));
    }

    public Mission createMission(MissionRequest request) {
        if (!request.plannedEndTime().isAfter(request.plannedStartTime())) {
            throw new IllegalArgumentException("L'heure de fin prévue doit être postérieure à l'heure de départ prévue.");
        }

        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
            .orElseThrow(() -> new EntityNotFoundException("Véhicule non trouvé avec l'ID: " + request.vehicleId()));

        Driver driver = driverRepository.findById(request.driverId())
            .orElseThrow(() -> new EntityNotFoundException("Chauffeur non trouvé avec l'ID: " + request.driverId()));

        // Controle anti-chevauchement vehicule et chauffeur
        boolean vehicleBusy = missionRepository.existsByVehicleIdAndStatusInAndPlannedStartTimeLessThanAndPlannedEndTimeGreaterThan(
            vehicle.getId(), ACTIVE_STATUSES, request.plannedEndTime(), request.plannedStartTime()
        );
        if (vehicleBusy) {
            throw new EntityExistException("Conflit d'agenda : le véhicule " + vehicle.getRegistrationNumber() + " est déjà assigné sur ce créneau.");
        }

        boolean driverBusy = missionRepository.existsByDriverIdAndStatusInAndPlannedStartTimeLessThanAndPlannedEndTimeGreaterThan(
            driver.getId(), ACTIVE_STATUSES, request.plannedEndTime(), request.plannedStartTime()
        );
        if (driverBusy) {
            throw new EntityExistException("Conflit d'agenda : le chauffeur " + driver.getFullName() + " est déjà assigné sur ce créneau.");
        }

        Mission mission = new Mission();
        mission.setCode(generateUniqueCode());
        mission.setTitle(request.title().trim());
        mission.setStatus(MissionStatus.PLANIFIEE);
        mission.setVehicleId(vehicle.getId());
        mission.setVehicleReg(vehicle.getRegistrationNumber());
        mission.setDriverId(driver.getId());
        mission.setDriverName(driver.getFullName());
        mission.setOriginName(request.originName().trim());
        mission.setDestinationName(request.destinationName().trim());
        mission.setOriginSiteId(request.originSiteId());
        mission.setDestinationSiteId(request.destinationSiteId());
        mission.setPlannedStartTime(request.plannedStartTime());
        mission.setPlannedEndTime(request.plannedEndTime());
        mission.setDistanceKm(request.distanceKm() != null ? request.distanceKm() : 0.0);
        mission.setNotes(request.notes());

        return missionRepository.save(mission);
    }

    public Mission updateStatus(Long id, MissionStatus newStatus) {
        Mission mission = getMissionById(id);
        mission.setStatus(newStatus);

        if (newStatus == MissionStatus.EN_COURS && mission.getActualStartTime() == null) {
            mission.setActualStartTime(Instant.now());
            mission.setGpsDepartureDetected(true);
            vehicleRepository.findById(mission.getVehicleId()).ifPresent(v -> {
                v.setStatus(VehicleStatus.EN_MISSION);
                vehicleRepository.save(v);
            });
        } else if (newStatus == MissionStatus.TERMINEE) {
            mission.setActualEndTime(Instant.now());
            mission.setGpsArrivalDetected(true);
            mission.setCurrentProgressPercent(100);
            vehicleRepository.findById(mission.getVehicleId()).ifPresent(v -> {
                v.setStatus(VehicleStatus.DISPONIBLE);
                vehicleRepository.save(v);
            });
            driverRepository.findById(mission.getDriverId()).ifPresent(d -> {
                d.setCompletedMissions(d.getCompletedMissions() + 1);
                driverRepository.save(d);
            });
        }

        return missionRepository.save(mission);
    }

    public void deleteMission(Long id) {
        if (!missionRepository.existsById(id)) {
            throw new EntityNotFoundException("Mission non trouvée avec l'ID: " + id);
        }
        missionRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public String exportMissionsCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("code;title;status;vehicleReg;driverName;originName;destinationName;distanceKm;plannedStartTime;plannedEndTime\n");
        for (Mission m : getAllMissions()) {
            sb.append(csv(m.getCode())).append(';')
              .append(csv(m.getTitle())).append(';')
              .append(m.getStatus()).append(';')
              .append(csv(m.getVehicleReg())).append(';')
              .append(csv(m.getDriverName())).append(';')
              .append(csv(m.getOriginName())).append(';')
              .append(csv(m.getDestinationName())).append(';')
              .append(m.getDistanceKm()).append(';')
              .append(m.getPlannedStartTime()).append(';')
              .append(m.getPlannedEndTime()).append('\n');
        }
        return sb.toString();
    }

    private String generateUniqueCode() {
        int year = Year.now().getValue();
        for (int attempt = 0; attempt < 20; attempt++) {
            int seq = 100000 + RANDOM.nextInt(900000);
            String candidate = "MIS-" + year + "-" + seq;
            if (!missionRepository.existsByCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Impossible de générer un code de mission unique après plusieurs tentatives.");
    }

    private String csv(String value) {
        if (value == null) return "";
        // Protection basique contre l'injection de formule CSV (Excel)
        String safe = value.replace("\"", "\"\"");
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        return "\"" + safe + "\"";
    }
}
