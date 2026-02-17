package com.nina.sse.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class EventData {

    private String status;
    private String clientId;
    private LocalDateTime timestamp;
    private String message;
    private NotificationMessage notificationMessage;
}
