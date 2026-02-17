package com.nina.sse.model;
import lombok.*;

import java.time.LocalDateTime;

@Builder
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class NotificationMessage {

    private String title;
    private String content;
    private LocalDateTime timestamp;
    private String severity;
}
