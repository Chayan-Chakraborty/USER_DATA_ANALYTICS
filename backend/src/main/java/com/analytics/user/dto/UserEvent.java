package com.analytics.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class UserEvent {
    private String eventName;
    private Instant eventTime;
    /** Extracted from event_properties.$."CT Session Id". */
    private String sessionId;
    private String properties; // raw JSON
}
