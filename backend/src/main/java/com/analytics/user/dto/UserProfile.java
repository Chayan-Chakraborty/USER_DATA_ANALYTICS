package com.analytics.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfile {
    /** mobile_number — primary user identifier in ct_events. */
    private String userId;
    private String phoneNumber;
    private String name;
    private String identity;
    private String role;
    private String city;
    private String state;
    private String make;
    private String model;
    /**
     * Mapped from ct_events.platform (iOS / Android / Web). Kept as deviceType for
     * FE compat.
     */
    private String deviceType;
    private String osVersion;
    private String appVersion;
    private long totalEvents;
    private String firstSeen;
    private String lastSeen;
}
