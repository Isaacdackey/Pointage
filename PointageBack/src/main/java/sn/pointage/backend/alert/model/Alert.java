package sn.pointage.backend.alert.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "alerts",
    indexes = {
        @Index(name = "idx_alerts_status_occurred", columnList = "status, occurredAt"),
        @Index(name = "idx_alerts_vehicle", columnList = "vehicleId")
    }
)
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertSeverity severity;

    @Column(nullable = false)
    private Long vehicleId;

    @Column(nullable = false)
    private String vehicleReg;

    private String driverName;

    private Long missionId;

    @Column(nullable = false)
    private Instant occurredAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertStatus status = AlertStatus.NOUVELLE;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    private String routeInfo;

    private String detectedLocation;

    private Double currentSpeedKph;

    private Double maxSpeedAllowed;

    private String assignedTo;

    private String actionType;

    @Column(columnDefinition = "TEXT")
    private String resolutionNote;

    private Instant handledAt;

    public Alert() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public AlertType getType() {
        return type;
    }

    public void setType(AlertType type) {
        this.type = type;
    }

    public AlertSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(AlertSeverity severity) {
        this.severity = severity;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public String getVehicleReg() {
        return vehicleReg;
    }

    public void setVehicleReg(String vehicleReg) {
        this.vehicleReg = vehicleReg;
    }

    public String getDriverName() {
        return driverName;
    }

    public void setDriverName(String driverName) {
        this.driverName = driverName;
    }

    public Long getMissionId() {
        return missionId;
    }

    public void setMissionId(Long missionId) {
        this.missionId = missionId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(Instant occurredAt) {
        this.occurredAt = occurredAt;
    }

    public AlertStatus getStatus() {
        return status;
    }

    public void setStatus(AlertStatus status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRouteInfo() {
        return routeInfo;
    }

    public void setRouteInfo(String routeInfo) {
        this.routeInfo = routeInfo;
    }

    public String getDetectedLocation() {
        return detectedLocation;
    }

    public void setDetectedLocation(String detectedLocation) {
        this.detectedLocation = detectedLocation;
    }

    public Double getCurrentSpeedKph() {
        return currentSpeedKph;
    }

    public void setCurrentSpeedKph(Double currentSpeedKph) {
        this.currentSpeedKph = currentSpeedKph;
    }

    public Double getMaxSpeedAllowed() {
        return maxSpeedAllowed;
    }

    public void setMaxSpeedAllowed(Double maxSpeedAllowed) {
        this.maxSpeedAllowed = maxSpeedAllowed;
    }

    public String getAssignedTo() {
        return assignedTo;
    }

    public void setAssignedTo(String assignedTo) {
        this.assignedTo = assignedTo;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }

    public void setResolutionNote(String resolutionNote) {
        this.resolutionNote = resolutionNote;
    }

    public Instant getHandledAt() {
        return handledAt;
    }

    public void setHandledAt(Instant handledAt) {
        this.handledAt = handledAt;
    }
}
