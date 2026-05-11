package com.analytics.funnel.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class FunnelStepResult {
    private int index;
    private String eventName;
    private long users;
    private double conversionFromPrev; // 0..1, 1.0 for first step
    private double conversionFromStart; // 0..1
    private double dropOffRate; // 1 - conversionFromPrev
    private Double avgMinutesFromPrev; // null for first step
}
