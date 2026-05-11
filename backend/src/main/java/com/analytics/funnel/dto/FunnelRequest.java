package com.analytics.funnel.dto;

import com.analytics.common.filter.EventFilter;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class FunnelRequest {
    @NotEmpty
    @Size(min = 2, max = 10)
    private List<String> steps; // ordered event_name list
    private Integer windowHours; // max time between consecutive steps; null = no limit
    private EventFilter filter;
}
