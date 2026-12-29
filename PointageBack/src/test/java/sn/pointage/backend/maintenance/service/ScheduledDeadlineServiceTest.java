package sn.pointage.backend.maintenance.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import sn.pointage.backend.fleet.model.Vehicle;
import sn.pointage.backend.fleet.repository.VehicleRepository;
import sn.pointage.backend.maintenance.dto.ScheduledDeadlineRequest;
import sn.pointage.backend.maintenance.model.DeadlineStatus;
import sn.pointage.backend.maintenance.model.DeadlineType;
import sn.pointage.backend.maintenance.model.ScheduledDeadline;
import sn.pointage.backend.maintenance.repository.ScheduledDeadlineRepository;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduledDeadlineServiceTest {

    @Mock
    private ScheduledDeadlineRepository deadlineRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private ScheduledDeadlineService service;

    @Test
    void shouldComputeStatusesAccurately() {
        Vehicle v = new Vehicle();
        v.setId(1L);
        v.setRegistrationNumber("DK-4920-BA");
        v.setOdometerKm(65000);

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(v));
        when(deadlineRepository.save(any(ScheduledDeadline.class))).thenAnswer(inv -> inv.getArgument(0));

        ScheduledDeadline expired = service.createDeadline(new ScheduledDeadlineRequest(
            1L, DeadlineType.ASSURANCE, "Assurance", LocalDate.now().minusDays(1), 7, null, "AXA", null
        ));
        ScheduledDeadline urgent = service.createDeadline(new ScheduledDeadlineRequest(
            1L, DeadlineType.VISITE_TECHNIQUE, "VT", LocalDate.now().plusDays(2), 7, null, "CTA", null
        ));
        ScheduledDeadline upcoming = service.createDeadline(new ScheduledDeadlineRequest(
            1L, DeadlineType.VIDANGE, "Vidange", LocalDate.now().plusDays(5), 7, 75000, "Total", null
        ));
        ScheduledDeadline valid = service.createDeadline(new ScheduledDeadlineRequest(
            1L, DeadlineType.ASSURANCE, "Assurance OK", LocalDate.now().plusDays(30), 7, null, "AXA", null
        ));

        assertEquals(DeadlineStatus.EXPIRE, expired.getStatus());
        assertEquals(DeadlineStatus.URGENT, urgent.getStatus());
        assertEquals(DeadlineStatus.A_PREVOIR, upcoming.getStatus());
        assertEquals(DeadlineStatus.VALIDE, valid.getStatus());
    }
}
