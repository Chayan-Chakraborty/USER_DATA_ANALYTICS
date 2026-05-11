package com.analytics.funnel.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class FunnelResult {
    private List<FunnelStepResult> steps;
    private long startUsers;
    private long endUsers;
    private double overallConversion;
}
