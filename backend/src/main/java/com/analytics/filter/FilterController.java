package com.analytics.filter;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Returns distinct values for use in the global filter dropdowns.
 * Cached for 30 minutes (see CacheConfig). Excludes is_internal=1 rows.
 */
@RestController
@RequestMapping("/filters")
@RequiredArgsConstructor
public class FilterController {

    private final JdbcTemplate jdbc;

    @GetMapping("/options")
    @Cacheable("filterOptions")
    public Map<String, List<String>> options() {
        Map<String, List<String>> out = new LinkedHashMap<>();
        out.put("eventNames", distinct("event_name", 1000));
        out.put("cities", distinct("city", 500));
        out.put("states", distinct("state", 100));
        out.put("platforms", distinct("platform", 20));
        out.put("osVersions", distinct("os_version", 200));
        out.put("appVersions", distinct("app_version", 200));
        out.put("makes", distinct("make", 100));
        out.put("models", distinct("model", 500));
        out.put("roles", distinct("role", 50));
        // Backwards-compat alias for FE that still asks for deviceTypes.
        out.put("deviceTypes", out.get("platforms"));
        return out;
    }

    private List<String> distinct(String col, int limit) {
        // Column whitelisted via map keys above — safe to interpolate.
        String sql = "SELECT DISTINCT " + col + " FROM ct_events WHERE " + col +
                " IS NOT NULL AND " + col + " <> '' AND (is_internal = 0 OR is_internal IS NULL) " +
                "ORDER BY " + col + " LIMIT " + limit;
        return jdbc.queryForList(sql, String.class);
    }
}
