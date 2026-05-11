package com.analytics.analytics.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class EventCount {
    private String eventName;
    private long count;
}
