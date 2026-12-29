package sn.pointage.backend.fleet.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import sn.pointage.backend.alert.model.Alert;
import sn.pointage.backend.alert.repository.AlertRepository;
import sn.pointage.backend.fleet.dto.GpsIngestRequest;
import sn.pointage.backend.fleet.model.GpsPosition;
import sn.pointage.backend.fleet.model.Vehicle;
import sn.pointage.backend.fleet.repository.DriverRepository;
import sn.pointage.backend.fleet.repository.GpsPositionRepository;
import sn.pointage.backend.fleet.repository.TrackerRepository;
import sn.pointage.backend.fleet.repository.VehicleRepository;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FleetServiceTest {

    @Mock private VehicleRepository vehicleRepository;
    @Mock private DriverRepository driverRepository;
    @Mock private TrackerRepository trackerRepository;
    @Mock private GpsPositionRepository gpsPositionRepository;
    @Mock private AlertRepository alertRepository;

    @Test
    void shouldNotOverwriteNewerPositionWithOutOfOrderPacket() {
        FleetService service = new FleetService(
            vehicleRepository, driverRepository, trackerRepository, gpsPositionRepository, alertRepository, 90.0
        );

        Instant newerTime = Instant.parse("2026-12-29T12:10:00Z");
        Instant olderTime = Instant.parse("2026-12-29T12:05:00Z");

        Vehicle v = new Vehicle();
        v.setId(1L);
        v.setRegistrationNumber("DK-1234-AA");
        v.setLastLatitude(14.7000);
        v.setLastLongitude(-17.4500);
        v.setLastGpsTime(newerTime);

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(v));
        when(gpsPositionRepository.findByTrackerIdAndEventTime("TRK-1", olderTime)).thenReturn(Optional.empty());
        when(gpsPositionRepository.save(any(GpsPosition.class))).thenAnswer(inv -> inv.getArgument(0));
        when(trackerRepository.findByIdentifier("TRK-1")).thenReturn(Optional.empty());

        service.recordGpsPosition(new GpsIngestRequest(1L, "TRK-1", 14.6000, -17.3000, 60.0, 90, true, olderTime));

        assertEquals(newerTime, v.getLastGpsTime());
        assertEquals(14.7000, v.getLastLatitude());
        verify(vehicleRepository, never()).save(v);
    }

    @Test
    void shouldCreateOverspeedAlertWhenSpeedExceedsThreshold() {
        FleetService service = new FleetService(
            vehicleRepository, driverRepository, trackerRepository, gpsPositionRepository, alertRepository, 90.0
        );

        Instant now = Instant.parse("2026-12-29T12:15:00Z");
        Vehicle v = new Vehicle();
        v.setId(1L);
        v.setRegistrationNumber("DK-1234-AA");

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(v));
        when(gpsPositionRepository.findByTrackerIdAndEventTime("TRK-1", now)).thenReturn(Optional.empty());
        when(gpsPositionRepository.save(any(GpsPosition.class))).thenAnswer(inv -> inv.getArgument(0));
        when(trackerRepository.findByIdentifier("TRK-1")).thenReturn(Optional.empty());

        service.recordGpsPosition(new GpsIngestRequest(1L, "TRK-1", 14.7000, -17.4500, 118.0, 90, true, now));

        verify(alertRepository, times(1)).save(any(Alert.class));
    }
}
