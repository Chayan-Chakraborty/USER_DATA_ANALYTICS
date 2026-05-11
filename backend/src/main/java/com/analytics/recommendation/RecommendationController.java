package com.analytics.recommendation;

import com.analytics.funnel.FunnelService;
import com.analytics.funnel.dto.FunnelRequest;
import com.analytics.funnel.dto.FunnelResult;
import com.analytics.funnel.dto.FunnelStepResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Phase 1: rule-based insights derived from funnel results.
 * Phase 2: this controller can proxy to the Python FastAPI service for ML
 * insights.
 */
@RestController
@RequestMapping("/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final FunnelService funnel;

    @PostMapping("/funnel")
    public Map<String, Object> funnelInsights(@RequestBody FunnelRequest req) {
        FunnelResult r = funnel.compute(req);
        List<String> insights = new ArrayList<>();

        FunnelStepResult worst = null;
        for (FunnelStepResult s : r.getSteps()) {
            if (s.getIndex() == 0)
                continue;
            if (worst == null || s.getDropOffRate() > worst.getDropOffRate())
                worst = s;
        }
        if (worst != null && worst.getDropOffRate() > 0.5) {
            insights.add(String.format("Users drop off heavily (%.0f%%) at step %d (%s).",
                    worst.getDropOffRate() * 100, worst.getIndex() + 1, worst.getEventName()));
        }
        if (r.getOverallConversion() < 0.1) {
            insights.add(String.format("Overall funnel conversion is low (%.1f%%) — review entry-to-exit path.",
                    r.getOverallConversion() * 100));
        }
        for (FunnelStepResult s : r.getSteps()) {
            if (s.getAvgMinutesFromPrev() != null && s.getAvgMinutesFromPrev() > 60) {
                insights.add(String.format("Step %d (%s) takes on average %.0f minutes — consider UX simplification.",
                        s.getIndex() + 1, s.getEventName(), s.getAvgMinutesFromPrev()));
            }
        }
        if (insights.isEmpty())
            insights.add("Funnel performance looks healthy.");

        return Map.of("funnel", r, "insights", insights);
    }
}
