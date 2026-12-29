package sn.pointage.backend.mission.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import sn.pointage.backend.fleet.model.Driver;
import sn.pointage.backend.fleet.model.Vehicle;
import sn.pointage.backend.fleet.repository.DriverRepository;
import sn.pointage.backend.fleet.repository.VehicleRepository;
import sn.pointage.backend.mission.dto.MissionRequest;
import sn.pointage.backend.mission.repository.MissionRepository;
import sn.pointage.backend.shared.exception.EntityExistException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MissionServiceTest {

    @Mock private MissionRepository missionRepository;
    @Mock private VehicleRepository vehicleRepository;
    @Mock private DriverRepository driverRepository;

    @InjectMocks
    private MissionService service;

    @Test
    void shouldRejectOverlappingVehicleMission() {
        Vehicle v = new Vehicle();
        v.setId(1L);
        v.setRegistrationNumber("DK-4920-BA");
        Driver d = new Driver();
        d.setId(2L);
        d.setFullName("Samba Kane");

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(v));
        when(driverRepository.findById(2L)).thenReturn(Optional.of(d));
        when(missionRepository.existsByVehicleIdAndStatusInAndPlannedStartTimeLessThanAndPlannedEndTimeGreaterThan(
            eq(1L), any(), any(), any()
        )).thenReturn(true);

        Instant start = Instant.parse("2026-12-30T08:00:00Z");
        Instant end = Instant.parse("2026-12-30T12:00:00Z");

        assertThrows(EntityExistException.class, () -> service.createMission(
            new MissionRequest("Livraison", 1L, 2L, "Dakar", "Diamniadio", null, null, start, end, 35.0, null)
        ));
    }

    @Test
    void shouldRejectEndBeforeStart() {
        Instant start = Instant.parse("2026-12-30T12:00:00Z");
        Instant end = Instant.parse("2026-12-30T08:00:00Z");

        assertThrows(IllegalArgumentException.class, () -> service.createMission(
            new MissionRequest("Livraison", 1L, 2L, "Dakar", "Diamniadio", null, null, start, end, 35.0, null)
        ));
    }
}
