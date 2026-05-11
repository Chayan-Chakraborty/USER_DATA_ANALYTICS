package com.analytics.funnel;

import com.analytics.common.filter.EventFilter;
import com.analytics.common.filter.EventFilterSqlBuilder;
import com.analytics.common.filter.EventFilterSqlBuilder.FilterFragment;
import com.analytics.funnel.dto.FunnelRequest;
import com.analytics.funnel.dto.FunnelResult;
import com.analytics.funnel.dto.FunnelStepResult;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Sequential funnel using a single SQL query that:
 * 1. Self-joins ct_events per step on mobile_number.
 * 2. Enforces strict ordering (step N ts > step N-1 ts).
 * 3. Optionally enforces a sliding window per transition.
 */
@Service
@RequiredArgsConstructor
public class FunnelService {

    private final NamedParameterJdbcTemplate jdbc;

    @Cacheable(value = "funnelResults", key = "#req.toString()")
    public FunnelResult compute(FunnelRequest req) {
        List<String> steps = req.getSteps();
        EventFilter ef = req.getFilter();
        // event_name filter on the funnel base would be nonsensical; strip it.
        ef.setEventNames(null);
        FilterFragment base = EventFilterSqlBuilder.build(ef, "e0");

        StringBuilder select = new StringBuilder();
        StringBuilder from = new StringBuilder("FROM ct_events e0 ");
        StringBuilder where = new StringBuilder("WHERE ").append(base.whereClause())
                .append(" AND e0.event_name = :step0");
        MapSqlParameterSource p = base.params();
        p.addValue("step0", steps.get(0));

        select.append("MIN(e0.ts) AS t0, e0.mobile_number AS uid");

        for (int i = 1; i < steps.size(); i++) {
            String alias = "e" + i;
            String prev = "e" + (i - 1);
            from.append("LEFT JOIN ct_events ").append(alias)
                    .append(" ON ").append(alias).append(".mobile_number = e0.mobile_number")
                    .append(" AND ").append(alias).append(".event_name = :step").append(i)
                    .append(" AND ").append(alias).append(".ts > ").append(prev).append(".ts ");
            if (req.getWindowHours() != null) {
                from.append(" AND ").append(alias).append(".ts <= ")
                        .append(prev).append(".ts + INTERVAL :win HOUR ");
                p.addValue("win", req.getWindowHours());
            }
            select.append(", MIN(").append(alias).append(".ts) AS t").append(i);
            p.addValue("step" + i, steps.get(i));
        }

        String sql = "SELECT " + select + " " + from + where + " GROUP BY e0.mobile_number";

        StringBuilder outer = new StringBuilder("SELECT ");
        for (int i = 0; i < steps.size(); i++) {
            if (i > 0)
                outer.append(", ");
            outer.append("COUNT(t").append(i).append(") AS u").append(i);
        }
        for (int i = 1; i < steps.size(); i++) {
            outer.append(", AVG(TIMESTAMPDIFF(SECOND, t").append(i - 1).append(", t").append(i).append(")) AS dt")
                    .append(i);
        }
        outer.append(" FROM (").append(sql).append(") f");

        Map<String, Object> row = jdbc.queryForMap(outer.toString(), p);

        long[] users = new long[steps.size()];
        Double[] avgSec = new Double[steps.size()];
        for (int i = 0; i < steps.size(); i++) {
            users[i] = ((Number) row.get("u" + i)).longValue();
            if (i > 0) {
                Object v = row.get("dt" + i);
                avgSec[i] = v == null ? null : ((Number) v).doubleValue();
            }
        }

        List<FunnelStepResult> stepResults = new ArrayList<>();
        long start = users[0];
        for (int i = 0; i < steps.size(); i++) {
            double prevConv = i == 0 ? 1.0 : (users[i - 1] == 0 ? 0 : (double) users[i] / users[i - 1]);
            double startConv = start == 0 ? 0 : (double) users[i] / start;
            Double mins = avgSec[i] == null ? null : avgSec[i] / 60.0;
            stepResults.add(new FunnelStepResult(i, steps.get(i), users[i], prevConv, startConv, 1 - prevConv, mins));
        }
        long end = users[steps.size() - 1];
        return new FunnelResult(stepResults, start, end, start == 0 ? 0.0 : (double) end / start);
    }
}
