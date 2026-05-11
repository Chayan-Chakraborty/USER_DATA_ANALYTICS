package com.analytics.user;

import com.analytics.common.web.PageResponse;
import com.analytics.user.dto.UserEvent;
import com.analytics.user.dto.UserProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * userId in this service == ct_events.mobile_number.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final NamedParameterJdbcTemplate jdbc;

    private static final String PROFILE_COLS = """
            MAX(name)        AS name,
            MAX(identity)    AS identity,
            MAX(role)        AS role,
            MAX(city)        AS city,
            MAX(state)       AS state,
            MAX(make)        AS make,
            MAX(model)       AS model,
            MAX(platform)    AS platform,
            MAX(os_version)  AS os_version,
            MAX(app_version) AS app_version,
            COUNT(*)         AS total,
            MIN(ts)          AS first_t,
            MAX(ts)          AS last_t
            """;

    public UserProfile profile(String userId) {
        String sql = "SELECT mobile_number AS user_id, " + PROFILE_COLS + """
                FROM ct_events
                WHERE mobile_number = :uid
                GROUP BY mobile_number
                """;
        var p = new MapSqlParameterSource("uid", userId);
        return jdbc.query(sql, p, rs -> {
            if (!rs.next())
                throw new NoSuchElementException("User not found: " + userId);
            return mapProfile(rs);
        });
    }

    public PageResponse<UserEvent> timeline(String userId, int page, int size) {
        int offset = page * size;
        String sql = """
                SELECT event_name, ts,
                       JSON_UNQUOTE(JSON_EXTRACT(event_properties, '$."CT Session Id"')) AS session_id,
                       event_properties
                FROM ct_events
                WHERE mobile_number = :uid
                ORDER BY ts DESC
                LIMIT :limit OFFSET :offset
                """;
        var p = new MapSqlParameterSource()
                .addValue("uid", userId).addValue("limit", size).addValue("offset", offset);
        List<UserEvent> rows = jdbc.query(sql, p, (rs, i) -> new UserEvent(
                rs.getString("event_name"),
                rs.getTimestamp("ts").toInstant(),
                rs.getString("session_id"),
                rs.getString("event_properties")));
        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM ct_events WHERE mobile_number = :uid",
                new MapSqlParameterSource("uid", userId), Long.class);
        return PageResponse.of(rows, total == null ? 0 : total, page, size);
    }

    public PageResponse<UserProfile> search(String phone, String city, int page, int size) {
        int offset = page * size;
        StringBuilder where = new StringBuilder("(is_internal = 0 OR is_internal IS NULL)");
        var p = new MapSqlParameterSource();
        if (phone != null && !phone.isBlank()) {
            where.append(" AND mobile_number = :phone");
            p.addValue("phone", phone);
        }
        if (city != null && !city.isBlank()) {
            where.append(" AND city = :city");
            p.addValue("city", city);
        }
        String sql = "SELECT mobile_number AS user_id, " + PROFILE_COLS + """
                FROM ct_events
                WHERE %s
                GROUP BY mobile_number
                ORDER BY last_t DESC
                LIMIT :limit OFFSET :offset
                """.formatted(where);
        p.addValue("limit", size).addValue("offset", offset);

        List<UserProfile> rows = jdbc.query(sql, p, (rs, i) -> mapProfile(rs));
        return PageResponse.of(rows, rows.size(), page, size);
    }

    private static UserProfile mapProfile(ResultSet rs) throws SQLException {
        UserProfile u = new UserProfile();
        u.setUserId(rs.getString("user_id"));
        u.setPhoneNumber(rs.getString("user_id")); // mobile_number IS the phone
        u.setName(rs.getString("name"));
        u.setIdentity(rs.getString("identity"));
        u.setRole(rs.getString("role"));
        u.setCity(rs.getString("city"));
        u.setState(rs.getString("state"));
        u.setMake(rs.getString("make"));
        u.setModel(rs.getString("model"));
        u.setDeviceType(rs.getString("platform"));
        u.setOsVersion(rs.getString("os_version"));
        u.setAppVersion(rs.getString("app_version"));
        u.setTotalEvents(rs.getLong("total"));
        Timestamp first = rs.getTimestamp("first_t");
        Timestamp last = rs.getTimestamp("last_t");
        u.setFirstSeen(first == null ? null : first.toString());
        u.setLastSeen(last == null ? null : last.toString());
        return u;
    }
}
