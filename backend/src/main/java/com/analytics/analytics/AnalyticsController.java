package com.analytics.analytics;

import com.analytics.analytics.dto.AnalyticsOverview;
import com.analytics.common.filter.EventFilter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "Dashboard KPIs & time-series")
public class AnalyticsController {

    private final AnalyticsService service;

    @PostMapping("/overview")
    public AnalyticsOverview overview(@RequestBody EventFilter filter) {
        return service.overview(filter);
    }
}
