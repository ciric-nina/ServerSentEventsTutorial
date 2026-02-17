package com.nina.sse.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.nina.sse.model.EventData;
import com.nina.sse.model.NotificationMessage;
import com.nina.sse.model.SseEvent;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * biznis logika razlicitih sse eventa
 * bussiness logika odvojena od elementarnih operacija menadzmenta emittera
 *
 */
@Service
@Slf4j
@AllArgsConstructor
public class EventService {

    private final SseEmitterManager emitterManager;

    public void sendConnectionEstablished(String clientId) {
        SseEvent event = SseEvent.builder()
                .data(EventData.builder()
                        .clientId(clientId)
                        .timestamp(LocalDateTime.now())
                        .message("SSE connection established successfully")
                        .build())
                .comment("Inital connection event")
                .type("init")
                .build();

        emitterManager.sendToClient(clientId, event);
        log.info("Sent connection event to client: {}", clientId);
    }

    public void sendNotification(String clientId, NotificationMessage notification) {
        SseEvent event = SseEvent.builder()
                .type("notification")
                .data(EventData.builder()
                        .notificationMessage(notification)
                        .build())
                .build();

        emitterManager.sendToClient(clientId, event);
        log.info("Notification: {} sent to client: {}", notification.getTitle(), clientId);
    }

    public void streamData(String clientId) {
        SseEvent event = SseEvent.builder()
                .type("data-stream")
                .data(EventData.builder()
                        .message("Server's time: %s" + LocalDateTime.now().toString())
                        .build())
                .build();

        emitterManager.sendToClient(clientId, event);
    }
}
