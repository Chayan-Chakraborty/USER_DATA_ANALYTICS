package com.analytics.analytics;

import com.analytics.analytics.dto.AnalyticsOverview;
import com.analytics.analytics.dto.EventCount;
import com.analytics.analytics.dto.TimeSeriesPoint;
import com.analytics.common.filter.EventFilter;
import com.analytics.common.filter.EventFilterSqlBuilder;
import com.analytics.common.filter.EventFilterSqlBuilder.FilterFragment;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Heavy aggregations are issued in parallel using CompletableFuture
 * to keep dashboard latency low. Each method is a single, parameterized SQL
 * query.
 *
 * User identifier = ct_events.mobile_number (no user_id column in this schema).
 * Time column = ct_events.ts (DATETIME).
 * Partition prune = ct_events.event_date (DATE RANGE PARTITION).
 */
@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final NamedParameterJdbcTemplate jdbc;

    @Cacheable(value = "analyticsOverview", key = "#filter.toString()")
    public AnalyticsOverview overview(EventFilter filter) {
        FilterFragment f = EventFilterSqlBuilder.build(filter, "e");

        CompletableFuture<List<TimeSeriesPoint>> dauF = CompletableFuture.supplyAsync(() -> dauSeries(f));
        CompletableFuture<List<TimeSeriesPoint>> evF = CompletableFuture.supplyAsync(() -> eventsSeries(f));
        CompletableFuture<List<EventCount>> topF = CompletableFuture.supplyAsync(() -> topEvents(f, 10));
        CompletableFuture<long[]> totalsF = CompletableFuture.supplyAsync(() -> totals(f));
        CompletableFuture<Long> mauF = CompletableFuture.supplyAsync(() -> mau(filter));
        CompletableFuture<Double> retF = CompletableFuture.supplyAsync(() -> retention7d(f));

        CompletableFuture.allOf(dauF, evF, topF, totalsF, mauF, retF).join();

        long[] tot = totalsF.join();
        List<TimeSeriesPoint> dauSeries = dauF.join();
        long latestDau = dauSeries.isEmpty() ? 0 : dauSeries.get(dauSeries.size() - 1).getValue();

        return AnalyticsOverview.builder()
                .dau(latestDau)
                .mau(mauF.join())
                .totalEvents(tot[0])
                .uniqueUsers(tot[1])
                .retention7d(retF.join())
                .dauSeries(dauSeries)
                .eventsSeries(evF.join())
                .topEvents(topF.join())
                .build();
    }

    private long[] totals(FilterFragment f) {
        String sql = "SELECT COUNT(*) AS c, COUNT(DISTINCT e.mobile_number) AS u "
                + "FROM ct_events e WHERE " + f.whereClause();
        return jdbc.queryForObject(sql, f.params(), (rs, i) -> new long[] { rs.getLong("c"), rs.getLong("u") });
    }

    public List<TimeSeriesPoint> dauSeries(FilterFragment f) {
        String sql = """
                SELECT e.event_date AS d, COUNT(DISTINCT e.mobile_number) AS v
                FROM ct_events e
                WHERE %s
                GROUP BY e.event_date
                ORDER BY d
                """.formatted(f.whereClause());
        return jdbc.query(sql, f.params(),
                (rs, i) -> new TimeSeriesPoint(rs.getDate("d").toLocalDate(), rs.getLong("v")));
    }

    public List<TimeSeriesPoint> eventsSeries(FilterFragment f) {
        String sql = """
                SELECT e.event_date AS d, COUNT(*) AS v
                FROM ct_events e
                WHERE %s
                GROUP BY e.event_date
                ORDER BY d
                """.formatted(f.whereClause());
        return jdbc.query(sql, f.params(),
                (rs, i) -> new TimeSeriesPoint(rs.getDate("d").toLocalDate(), rs.getLong("v")));
    }

    public List<EventCount> topEvents(FilterFragment f, int limit) {
        String sql = """
                SELECT e.event_name AS n, COUNT(*) AS c
                FROM ct_events e
                WHERE %s
                GROUP BY e.event_name
                ORDER BY c DESC
                LIMIT :_limit
                """.formatted(f.whereClause());
        f.params().addValue("_limit", limit);
        return jdbc.query(sql, f.params(),
                (rs, i) -> new EventCount(rs.getString("n"), rs.getLong("c")));
    }

    /**
     * MAU = distinct users in last 30 days ending at endDate (independent of filter
     * range). Uses event_date for partition pruning.
     */
    public long mau(EventFilter filter) {
        String sql = """
                SELECT COUNT(DISTINCT mobile_number)
                FROM ct_events
                WHERE event_date BETWEEN :startDate AND :endDate
                  AND ts >= :tsStart AND ts < :tsEnd
                  AND (is_internal = 0 OR is_internal IS NULL)
                """;
        var p = new org.springframework.jdbc.core.namedparam.MapSqlParameterSource()
                .addValue("startDate", filter.getEndDate().minusDays(29))
                .addValue("endDate", filter.getEndDate())
                .addValue("tsStart", filter.getEndDate().minusDays(29).atStartOfDay())
                .addValue("tsEnd", filter.getEndDate().plusDays(1).atStartOfDay());
        Long v = jdbc.queryForObject(sql, p, Long.class);
        return v == null ? 0 : v;
    }

    /**
     * 7-day retention: of users first seen on day D in [startDate, endDate-7],
     * the fraction that returned on or after D+7.
     */
    public double retention7d(FilterFragment f) {
        String sql = """
                WITH first_seen AS (
                  SELECT mobile_number AS uid, MIN(ts) AS first_t
                  FROM ct_events e
                  WHERE %s
                  GROUP BY mobile_number
                )
                SELECT
                  COUNT(DISTINCT fs.uid) AS cohort,
                  COUNT(DISTINCT CASE WHEN ev.mobile_number IS NOT NULL THEN fs.uid END) AS retained
                FROM first_seen fs
                LEFT JOIN ct_events ev
                  ON ev.mobile_number = fs.uid
                 AND ev.ts >= fs.first_t + INTERVAL 7 DAY
                """.formatted(f.whereClause());
        return jdbc.queryForObject(sql, f.params(), (rs, i) -> {
            long c = rs.getLong("cohort");
            long r = rs.getLong("retained");
            return c == 0 ? 0.0 : (double) r / c;
        });
    }
}
