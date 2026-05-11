# Architecture

## High-level diagram

```
                ┌──────────────────────────────────────┐
                │  React + TS SPA (Vite)               │
                │  Dashboard · FlowMap · Funnel · User │
                └──────────────┬───────────────────────┘
                               │ JWT + Axios
                               ▼
            ┌────────────────────────────────────────┐
            │  Spring Boot 3 — Modular Monolith      │
            │  (split-points marked with ✂)          │
            │ ┌────────────┐ ┌────────────┐          │
            │ │ analytics  │ │ funnel     │ ✂        │
            │ ├────────────┤ ├────────────┤          │
            │ │ user       │ │ flowmap    │ ✂        │
            │ ├────────────┤ ├────────────┤          │
            │ │ filter     │ │ export     │          │
            │ ├────────────┤ ├────────────┤          │
            │ │ recommend  │ │ security   │          │
            │ └────────────┘ └────────────┘          │
            └─────────┬───────────────┬────────────┬─┘
                      │               │            │
              JDBC+JPA│        Redis  │    HTTP    ▼
                      ▼               ▼     Python ML svc
                   ┌──────┐       ┌──────┐  (FastAPI)
                   │ TiDB │       │Redis │
                   └──────┘       └──────┘
```

## Module boundaries (microservices-ready)

Each top-level package is a self-contained module with its own DTOs,
controller, service, repository. Internal modules **never** import each
other's `service` / `repository` packages — only the stable DTO types.
This makes it trivial to extract any module into its own Spring Boot
service later (gRPC or REST). Suggested split order:

1. **funnel-service** (heaviest CPU/SQL load → benefits most from independent scaling).
2. **flowmap-service** (read-only, cacheable).
3. **user-service** (drilldowns, separate read pool).
4. **analytics-service** (remains the orchestrator + dashboard).

## Performance principles

- **Date range mandatory** on every analytics endpoint → partition pruning on `event_time`.
- **Redis cache** for: `/filters/options` (30 min), `/analytics/overview` (2 min), `/funnels/compute` (5 min), `/events/flow` (6 h).
- **Parallelization**: `AnalyticsService.overview` fans out 6 SQL queries via `CompletableFuture`.
- **Connection pool**: HikariCP, 20 max connections; tune per node count.
- **Query plan**: every WHERE clause uses indexed columns (`event_time`, `user_id`, `event_name`, `phone_number`, `city`).
- **Pre-aggregation**: nightly job populates `daily_user_activity` for instant DAU/MAU on long ranges.
- **Pagination** is enforced on all list endpoints; default `size=20–50`, max `size=500` (validated server-side).

## Security

- Stateless JWT (HS256) — 12 h expiry by default.
- `@PreAuthorize` on write endpoints (save/delete funnels, reload flow, exports).
- CORS allow-list configured via `app.cors.allowed-origins`.
- Parameterised SQL everywhere; only column names from a static whitelist are interpolated.
- Property keys in `EventFilter.propertyFilters` validated against `[A-Za-z0-9_]+`.

## Observability

- Spring Actuator at `/actuator/{health,metrics,prometheus}`.
- Structured slow-query logs; recommended: enable `p6spy` or TiDB statement summary in prod.
- Recommendation engine logs cohort sizes for QA.
