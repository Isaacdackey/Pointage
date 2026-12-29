package sn.pointage.backend.site.dto;

import sn.pointage.backend.site.model.SiteVisitLog;

import java.time.LocalDateTime;

public record SiteVisitLogResponse(
    Long id,
    Long siteId,
    String siteName,
    String vehicleId,
    String vehicleReg,
    String driverName,
    LocalDateTime enteredAt,
    LocalDateTime exitedAt,
    Integer durationMinutes,
    boolean wasStopConfirmed,
    String missionId
) {
    public static SiteVisitLogResponse fromEntity(SiteVisitLog log) {
        Long siteId = log.getSite() != null ? log.getSite().getId() : null;
        return new SiteVisitLogResponse(
            log.getId(),
            siteId,
            log.getSiteName(),
            log.getVehicleId(),
            log.getVehicleReg(),
            log.getDriverName(),
            log.getEnteredAt(),
            log.getExitedAt(),
            log.getDurationMinutes(),
            log.isWasStopConfirmed(),
            log.getMissionId()
        );
    }
}
