package com.nina.sse.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

@Service
@Slf4j
@AllArgsConstructor
public class HeartbeatService {

    private final SseEmitterManager emitterManager;
    private final TaskScheduler taskScheduler;

    /**
     * thread safe nacin cuvanja heartbeat taskova
     */
    private final Map<String, ScheduledFuture<?>> heartbeatTasks = new ConcurrentHashMap<>();

    public void startHeartbeat(String clientId) {
        ScheduledFuture<?> task = taskScheduler.scheduleAtFixedRate(
                () -> {
                    try {
                        emitterManager.sendHeartbeat(clientId);
                    } catch (Exception ex) {
                        log.error("Error sending a heartbeat for client {}. Error: {}", clientId, ex.getMessage());
                    }
                },
                Duration.ofSeconds(5)
        );

        heartbeatTasks.put(clientId, task);
        log.info("Started heartbeat for client: {}", clientId);
    }

    public void stopHeartbeat(String clientId) {
        ScheduledFuture<?> task = heartbeatTasks.remove(clientId);

        if( task != null) {
            boolean cancelled = task.cancel(false);

            if(cancelled) {
                log.info("Stopped heartbeat for client: {}", clientId);
            } else {
                log.debug("Heartbeat task for client: {} was already completed.", clientId);
            }
        }

    }

    public int getActiveHeartbeatCount() {
        return heartbeatTasks.size();
    }

    public boolean isHeartbeatActive(String clientId) {
        ScheduledFuture<?> task  = heartbeatTasks.get(clientId);
        return task != null && task.isCancelled() && !task.isDone();
    }
}
