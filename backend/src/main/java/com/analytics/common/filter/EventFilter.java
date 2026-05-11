package com.analytics.common.filter;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Global filter shared across all analytics endpoints.
 * Date range is REQUIRED to keep queries inside the partition (event_date).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Global event filter")
public class EventFilter {

    @Schema(example = "2026-04-01", required = true)
    private LocalDate startDate;

    @Schema(example = "2026-05-01", required = true)
    private LocalDate endDate;

    /** Filters on ct_events.mobile_number (the user identifier). */
    private String phoneNumber;

    private List<String> cities;
    private List<String> states;
    private List<String> eventNames;
    private List<String> platforms; // iOS / Android / Web
    private List<String> osVersions;
    private List<String> appVersions;
    private List<String> makes; // Apple, Samsung, ...
    private List<String> models;
    private List<String> roles; // CONTRACTOR, ARCHITECT, ...
    /** Kept for FE backward-compat; mapped to platforms when set. */
    private List<String> deviceTypes;

    /**
     * When false (default) is_internal=0 is enforced. Set true to include
     * internal/test users.
     */
    private Boolean includeInternal;

    /**
     * Custom event_properties filters: key -> value(s) (matched via JSON_EXTRACT).
     */
    private Map<String, List<String>> propertyFilters;
}
