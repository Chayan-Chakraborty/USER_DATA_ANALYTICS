package com.analytics.common.filter;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Builds parameterized SQL fragments from {@link EventFilter}.
 * Returns a WHERE clause (without the WHERE keyword) and bound parameters.
 *
 * Schema reference (ct_events):
 * id, event_name, mobile_number, ts, name, identity, os_version, app_version,
 * make, model, platform, role, city, state, is_internal,
 * events (json), event_properties (json), event_properties_hash,
 * event_date (DATE, RANGE PARTITION), created_at, updated_at.
 *
 * The date range is enforced on BOTH event_date (partition pruning) and ts
 * (precise instant range).
 */
public final class EventFilterSqlBuilder {

    private EventFilterSqlBuilder() {
    }

    public static FilterFragment build(EventFilter f, String tableAlias) {
        if (f == null || f.getStartDate() == null || f.getEndDate() == null) {
            throw new IllegalArgumentException("startDate and endDate are required");
        }
        String a = tableAlias == null || tableAlias.isBlank() ? "" : tableAlias + ".";
        List<String> conds = new ArrayList<>();
        MapSqlParameterSource p = new MapSqlParameterSource();

        // Partition prune via event_date, exact range via ts.
        conds.add(a + "event_date BETWEEN :startDate AND :endDate");
        conds.add(a + "ts >= :tsStart AND " + a + "ts < :tsEnd");
        p.addValue("startDate", f.getStartDate());
        p.addValue("endDate", f.getEndDate());
        p.addValue("tsStart", f.getStartDate().atStartOfDay());
        p.addValue("tsEnd", f.getEndDate().plusDays(1).atStartOfDay());

        // Exclude internal/test traffic by default.
        if (f.getIncludeInternal() == null || !f.getIncludeInternal()) {
            conds.add("(" + a + "is_internal = 0 OR " + a + "is_internal IS NULL)");
        }

        if (StringUtils.hasText(f.getPhoneNumber())) {
            conds.add(a + "mobile_number = :phone");
            p.addValue("phone", f.getPhoneNumber());
        }

        // Frontend may still send deviceTypes — treat as platform alias.
        List<String> platforms = f.getPlatforms();
        if (CollectionUtils.isEmpty(platforms) && !CollectionUtils.isEmpty(f.getDeviceTypes())) {
            platforms = f.getDeviceTypes();
        }

        addIn(conds, p, a, "city", "cities", f.getCities());
        addIn(conds, p, a, "state", "states", f.getStates());
        addIn(conds, p, a, "event_name", "eventNames", f.getEventNames());
        addIn(conds, p, a, "platform", "platforms", platforms);
        addIn(conds, p, a, "os_version", "osVersions", f.getOsVersions());
        addIn(conds, p, a, "app_version", "appVersions", f.getAppVersions());
        addIn(conds, p, a, "make", "makes", f.getMakes());
        addIn(conds, p, a, "model", "models", f.getModels());
        addIn(conds, p, a, "role", "roles", f.getRoles());

        if (!CollectionUtils.isEmpty(f.getPropertyFilters())) {
            int i = 0;
            for (Map.Entry<String, List<String>> e : f.getPropertyFilters().entrySet()) {
                String key = e.getKey();
                if (!key.matches("[A-Za-z0-9_ .-]+")) {
                    throw new IllegalArgumentException("Invalid property key: " + key);
                }
                String pname = "prop_" + i++;
                conds.add("JSON_UNQUOTE(JSON_EXTRACT(" + a + "event_properties, '$.\"" + key + "\"')) IN (:" + pname
                        + ")");
                p.addValue(pname, e.getValue());
            }
        }
        return new FilterFragment(String.join(" AND ", conds), p);
    }

    private static void addIn(List<String> conds, MapSqlParameterSource p,
            String alias, String col, String paramName, List<String> vals) {
        if (CollectionUtils.isEmpty(vals))
            return;
        conds.add(alias + col + " IN (:" + paramName + ")");
        p.addValue(paramName, vals);
    }

    public record FilterFragment(String whereClause, MapSqlParameterSource params) {
    }
}
