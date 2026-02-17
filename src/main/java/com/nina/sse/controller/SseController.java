package com.nina.sse.controller;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.nina.sse.service.EventService;
import com.nina.sse.service.HeartbeatService;
import com.nina.sse.service.SseEmitterManager;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.springframework.http.MediaType.TEXT_EVENT_STREAM_VALUE;

/**
 *
 */
@RestController
@RequestMapping("/api/sse")
@Slf4j
@AllArgsConstructor
public class SseController {

    private final SseEmitterManager emitterManager;
    private final EventService eventService;
    private final HeartbeatService heartbeatService;

    /**
     * subscription endpoint
     * primer poziva: curl.exe --http1.1 -N -H "Last-Event-ID: 42" http://localhost:8080/api/sse/subscribe/1
     */
    @GetMapping(value = "/subscribe/{clientId}", produces = TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(
            @PathVariable String clientId,
            @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId) {
        log.info("Client {} subscribing, last event id {}", clientId, lastEventId != null ? lastEventId : "none");

        SseEmitter emitter = emitterManager.createEmitter(clientId);

        emitter.onCompletion(() -> heartbeatService.stopHeartbeat(clientId));
        emitter.onTimeout(() -> heartbeatService.startHeartbeat(clientId));
        emitter.onError((ex) -> heartbeatService.startHeartbeat(clientId));


        eventService.sendConnectionEstablished(clientId);
        heartbeatService.startHeartbeat(clientId);

        return emitter;
    }


    /**
     * data streaming demonstracija
     * @param clientId
     * @return
     * primer poziva: curl.exe --http1.1 -N http://localhost:8080/api/sse/stream/2?type=temperature
     */
    @GetMapping(value = "/stream/{clientId}", produces = TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamData(
            @PathVariable String clientId,
            @RequestParam(defaultValue = "sensor") String type) {
        log.info("Client: {} subscribing to {} data stream", clientId, type);
        SseEmitter emitter = emitterManager.createEmitter(clientId);

        //dedicated scheduler for this
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
        executor.scheduleAtFixedRate(() -> {
            try {
                eventService.streamData(clientId);
            } catch (Exception ex) {
                log.error("Stream error for client {}: {}", clientId, ex.getMessage());
                executor.shutdown();
            }
        }, 0, 2, TimeUnit.SECONDS);

        emitter.onCompletion(() -> {
            executor.shutdown();
            log.info("Stopped data streaminng for client: {}", clientId);
        });

        emitter.onTimeout(() -> {
            executor.shutdown();
            log.warn("Data streaming timed out for client: {}", clientId);
        });

        emitter.onError((ex) -> {
            executor.shutdown();
            log.error("Stopped data error for client: {}. Error: {}", clientId, ex.getMessage());
        });

        return emitter;
    }
}
