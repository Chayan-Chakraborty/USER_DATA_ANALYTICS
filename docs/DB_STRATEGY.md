# Database strategy (TiDB / MySQL 8)

## Schema

`ct_events` is the single fact table. See [`backend/src/main/resources/db/migration/V1__schema.sql`](../backend/src/main/resources/db/migration/V1__schema.sql).

| Column            | Type           | Notes                                              |
| ----------------- | -------------- | -------------------------------------------------- |
| event_name        | VARCHAR(255)   | indexed with event_time                            |
| event_time        | DATETIME(3)    | partition key (RANGE by year)                      |
| user_id           | VARCHAR(128)   | indexed with event_time                            |
| phone_number      | VARCHAR(32)    | indexed                                            |
| city              | VARCHAR(128)   | indexed with event_time                            |
| device_type, os_version, app_version | VARCHAR | low-cardinality filter columns                  |
| session_id        | VARCHAR(128)   | indexed                                            |
| event_properties  | JSON           | accessed via `JSON_EXTRACT` for property filters   |

## Indexing rules

- All time-series queries filter on `event_time` first → covered by partition + `idx_event_time`.
- Funnels use `(user_id, event_time)` for the per-user self-join; index `idx_user_time` is critical.
- Top-events / event distribution uses `(event_name, event_time)` → `idx_event_name_time`.
- `idx_phone` exists for direct user lookup (helpdesk drilldowns).

## Pre-aggregation

For dashboards spanning >30 days, query the rollup:

```sql
SELECT activity_date, COUNT(DISTINCT user_id) AS dau, SUM(event_count) AS events
FROM daily_user_activity
WHERE activity_date BETWEEN ? AND ?
GROUP BY activity_date;
```

Refresh nightly (TiDB scheduled job or external cron):

```sql
INSERT INTO daily_user_activity (activity_date, user_id, event_count, city, device_type)
SELECT DATE(event_time), user_id, COUNT(*), MAX(city), MAX(device_type)
FROM ct_events
WHERE event_time >= CURRENT_DATE - INTERVAL 1 DAY
  AND event_time <  CURRENT_DATE
GROUP BY DATE(event_time), user_id
ON DUPLICATE KEY UPDATE event_count = VALUES(event_count);
```

## Sample analytics queries

### DAU
```sql
SELECT DATE(event_time) d, COUNT(DISTINCT user_id) v
FROM ct_events
WHERE event_time BETWEEN :start AND :end
GROUP BY DATE(event_time);
```

### MAU (rolling 30 days)
```sql
SELECT COUNT(DISTINCT user_id)
FROM ct_events
WHERE event_time >= :end - INTERVAL 30 DAY AND event_time < :end;
```

### Top events
```sql
SELECT event_name, COUNT(*) c
FROM ct_events
WHERE event_time BETWEEN :start AND :end
GROUP BY event_name ORDER BY c DESC LIMIT 10;
```

### Funnel (3 steps with 24h window)
```sql
SELECT
  COUNT(t0) u0, COUNT(t1) u1, COUNT(t2) u2,
  AVG(TIMESTAMPDIFF(SECOND, t0, t1)) dt1,
  AVG(TIMESTAMPDIFF(SECOND, t1, t2)) dt2
FROM (
  SELECT
    e0.user_id,
    MIN(e0.event_time) t0,
    MIN(e1.event_time) t1,
    MIN(e2.event_time) t2
  FROM ct_events e0
  LEFT JOIN ct_events e1
    ON e1.user_id = e0.user_id AND e1.event_name = :s1
   AND e1.event_time > e0.event_time
   AND e1.event_time <= e0.event_time + INTERVAL 24 HOUR
  LEFT JOIN ct_events e2
    ON e2.user_id = e0.user_id AND e2.event_name = :s2
   AND e2.event_time > e1.event_time
   AND e2.event_time <= e1.event_time + INTERVAL 24 HOUR
  WHERE e0.event_name = :s0
    AND e0.event_time BETWEEN :start AND :end
  GROUP BY e0.user_id
) f;
```

### 7-day retention
```sql
WITH first_seen AS (
  SELECT user_id, MIN(event_time) first_t
  FROM ct_events
  WHERE event_time BETWEEN :start AND :end
  GROUP BY user_id
)
SELECT
  COUNT(DISTINCT fs.user_id) cohort,
  COUNT(DISTINCT CASE WHEN ev.user_id IS NOT NULL THEN fs.user_id END) retained
FROM first_seen fs
LEFT JOIN ct_events ev
  ON ev.user_id = fs.user_id AND ev.event_time >= fs.first_t + INTERVAL 7 DAY;
```

### Custom property filter (JSON)
```sql
SELECT COUNT(*) FROM ct_events
WHERE event_time BETWEEN :start AND :end
  AND JSON_UNQUOTE(JSON_EXTRACT(event_properties, '$.channel')) IN ('organic','referral');
```

## TiDB-specific tips

- Enable `tidb_partition_prune_mode = 'dynamic'`.
- Use `tidb_distsql_scan_concurrency` tuning for large scans.
- Add `/*+ READ_FROM_STORAGE(TIFLASH[ct_events]) */` hints for analytical queries if TiFlash is provisioned.
- Materialised aggregates → push to a TiFlash replica for HTAP workloads.
