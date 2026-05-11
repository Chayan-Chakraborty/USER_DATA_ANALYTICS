package com.analytics.analytics.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
public class AnalyticsOverview {
    private long dau; // Daily active users (latest day in range)
    private long mau; // Monthly active users (last 30d ending at endDate)
    private long totalEvents;
    private long uniqueUsers;
    private double retention7d; // % of users active 7d after first seen in range
    private List<TimeSeriesPoint> dauSeries;
    private List<TimeSeriesPoint> eventsSeries;
    private List<EventCount> topEvents;
}
