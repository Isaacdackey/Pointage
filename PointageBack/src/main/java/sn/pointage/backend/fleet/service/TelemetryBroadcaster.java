package sn.pointage.backend.fleet.service;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import sn.pointage.backend.alert.model.Alert;
import sn.pointage.backend.fleet.model.GpsPosition;

@Service
@RequiredArgsConstructor
public class TelemetryBroadcaster {

    private final SimpMessagingTemplate messagingTemplate;

    public void broadcastPosition(GpsPosition position) {
        messagingTemplate.convertAndSend("/topic/positions", position);
    }

    public void broadcastAlert(Alert alert) {
        messagingTemplate.convertAndSend("/topic/alerts", alert);
    }
}
