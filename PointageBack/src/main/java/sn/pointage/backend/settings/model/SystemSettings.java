package sn.pointage.backend.settings.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "system_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemSettings {

    public static final Long SINGLETON_ID = 1L;

    @Id
    private Long id;

    @Column(nullable = false)
    @Builder.Default
    private Integer maxSpeedKph = 90;

    @Column(nullable = false)
    @Builder.Default
    private Integer signalLossMinutes = 15;

    @Column(nullable = false)
    @Builder.Default
    private Integer departureDelayToleranceMinutes = 20;

    @Column(nullable = false)
    @Builder.Default
    private Integer geofenceRadiusMeters = 500;

    private String updatedBy;

    @UpdateTimestamp
    private Instant updatedAt;
}
