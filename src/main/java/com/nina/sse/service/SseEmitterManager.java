package com.nina.sse.service;

import lombok.extern.slf4j.Slf4j;
import com.nina.sse.model.SseEvent;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;


/**
 * Core servis koji upravlja sse emiterima
 *
 * U ovoj klasi demonstrirano je:
 * 1. thread-safe skladistenje emitera u lokalnoj memoriji: ConcurrentHashMap za pristup postojecim emiterima
 * 2. generisanje Event Id-ja: AtomicLong koriscen za kreiranje sekvence identifikatora dogadjaja
 * 3. Lifecycle management (upravljanje dogadjajima zivotnog veka emitera): completion/timeout/error callbacks
 * 4. Error handling
 * 5. konfiguracija timeout dogadjaja
 */

@Service
@Slf4j
public class SseEmitterManager {

    private final ConcurrentHashMap<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    private final AtomicLong evenIdCounter = new AtomicLong(0);

    private static final long TIMEOUT = 300_000L;

    public SseEmitter createEmitter(String clientId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT);

        emitter.onCompletion(() -> {
            log.info("SSE connection completed normally for client: {}", clientId);
            removeEmitter(clientId);
        });

        emitter.onTimeout(() -> {
            log.warn("SSE connection timed out for client: {} (timeout: {} ms", clientId, TIMEOUT);
            removeEmitter(clientId);
        });

        emitter.onError(ex -> {
            log.info("SSE error for client: {} - {}", clientId, ex.getMessage());
            removeEmitter(clientId);
        });

        emitters.put(clientId, emitter);
        log.info("Created SSE emitter for client: {}", clientId);
        return emitter;
    }


    /**
     * Thread-safe uklanjanje emittera iz lokalne memorije.
     * Poziva se unutar lifecycle callback-a
     * @param clientId
     *
     */
    private void removeEmitter(String clientId) {
        emitters.remove(clientId);
        log.info("Emitter removed for client: {}. Remaining connections: {} ", clientId, emitters.size());
    }

    /**
     * Slanje dogadjaja kliejntu
     * @param clientId
     * @param event
     */
    public void sendToClient(String clientId, SseEvent event) {
        SseEmitter emitter = emitters.get(clientId);

        if (emitter == null) {
            log.warn("Send unsuccessful for client {}; client not connected", clientId);
            return;
        }

        try {
            String eventId = String.valueOf(evenIdCounter.incrementAndGet());
            emitter.send(SseEmitter.event()
                    .id(eventId)
                    .data(event.getData())
                    .build());

            log.info("Event {} sent to client {}", eventId, clientId);
        } catch (IOException ex) {
            log.error("Failed to send to client: {}. Error: {}", clientId, ex.getMessage());
        }
    }

    /**
     * metoda koja implementira slanje heartbeat signala
     * poruka najmanjeg payload-a koja je namenjena samo odrzavanju konekcije sa klijentom
     * na svakih n sekundi salje se signal
     * @param clientId
     */
    public void sendHeartbeat(String clientId) {
        SseEmitter emitter = emitters.get(clientId);

        if (emitter == null) {
            return;
        }

        try {
            emitter.send(SseEmitter.event()
                    .comment("heartbeat")
                    .build());

        } catch (IOException ex) {
            log.error("Failed to send heartbeat to client {}. Error: {}", clientId, ex.getMessage());
            removeEmitter(clientId);
        }
    }
}
