package com.nina.sse.controller;

import com.nina.sse.model.NotificationMessage;
import com.nina.sse.service.EventService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * kontroler namenjen okidanju slanja poruka
 *
 * Pregled arhitekture:
 * - SseController: zaduzen za uspostavljanje konekcije klijenta sa serverom i obavljanje operacija sa konekcijom
 * - Trigger endpointi: primer odvajanja biznis logike od implementacije sse konekcije. Kontroler sluzi kao primer
 *  okidaca slanja poruke putem emitera
 *
 */
@RestController
@RequestMapping("/api/trigger-sse-event")
@Slf4j
@AllArgsConstructor
public class TriggerEventController {

    private final EventService eventService;


    /**
     * Primer poziva:
     *
     * Invoke-RestMethod `
     *   -Method POST `
     *   -Uri "http://localhost:8080/api/trigger-sse-event/send/1" `
     *   -ContentType "application/json" `
     *   -Body '{
     *     "title": "Test",
     *     "content": "Hello",
     *     "severity": "INFO"
     *   }'
     *
     * @param clientId
     * @param notification
     * @return
     */
    @PostMapping("/send/{clientId}")
    public ResponseEntity<String> sendNotification(
            @PathVariable String clientId,
            @RequestBody NotificationMessage notification) {

        notification.setTimestamp(LocalDateTime.now());

        eventService.sendNotification(clientId, notification);

        return ResponseEntity.ok(String.format(
                "Notification '%s' sent to client: %s",
                notification.getTitle(),
                clientId
        ));
    }
}
