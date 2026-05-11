# API contracts

Base URL: `http://localhost:8080/api`. Auth: `Authorization: Bearer <jwt>`.

## Auth

### POST `/auth/login`
```json
{ "username": "admin", "password": "admin123" }
```
Response:
```json
{ "token": "eyJhbGciOi…", "username": "admin", "roles": ["ADMIN","ANALYST"] }
```

## Filters

### GET `/filters/options` (cached 30 min)
```json
{
  "cities": ["Mumbai","Bangalore"],
  "eventNames": ["app_launched","viewed_product"],
  "deviceTypes": ["Android","iOS"],
  "osVersions": ["13.0"], "appVersions": ["4.2.0"]
}
```

## Analytics

### POST `/analytics/overview`
Body — `EventFilter`:
```json
{
  "startDate": "2025-01-01",
  "endDate":   "2025-01-31",
  "cities": ["Mumbai"],
  "eventNames": null,
  "phoneNumber": null,
  "deviceTypes": null,
  "osVersions": null,
  "appVersions": null,
  "propertyFilters": { "channel": ["organic"] }
}
```
Response:
```json
{
  "dau": 12340, "mau": 215000, "totalEvents": 8450312, "uniqueUsers": 215000,
  "retention7d": 0.412,
  "dauSeries":   [{ "date":"2025-01-01","value": 11200 }],
  "eventsSeries":[{ "date":"2025-01-01","value": 273100 }],
  "topEvents":   [{ "eventName":"app_launched","count": 1200000 }]
}
```

## Flow Map

### GET `/events/flow`
Returns `{ tree, nodes, edges }` parsed from `CleverTap_Event_Hierarchy.xlsx`.

### POST `/events/flow/reload` — **ADMIN only**

## Funnels

### POST `/funnels/compute`
```json
{
  "steps": ["app_launched","viewed_product","added_to_cart","purchase"],
  "windowHours": 24,
  "filter": { "startDate":"2025-01-01","endDate":"2025-01-31" }
}
```
Response:
```json
{
  "steps": [
    { "index":0,"eventName":"app_launched","users":50000,
      "conversionFromPrev":1.0,"conversionFromStart":1.0,"dropOffRate":0.0,"avgMinutesFromPrev":null },
    { "index":1,"eventName":"viewed_product","users":30000,
      "conversionFromPrev":0.6,"conversionFromStart":0.6,"dropOffRate":0.4,"avgMinutesFromPrev":3.5 }
  ],
  "startUsers": 50000, "endUsers": 4500, "overallConversion": 0.09
}
```

### POST `/funnels/compare`
```json
{ "a": {…FunnelRequest…}, "b": {…FunnelRequest…} }
```

### GET `/funnels` — list saved funnels for current user
### POST `/funnels` — save (ADMIN/ANALYST)
### DELETE `/funnels/{id}` — ADMIN

## Recommendations

### POST `/recommendations/funnel`
Body: `FunnelRequest`. Returns funnel + `insights: string[]`.

## Users

### GET `/users?phone=&city=&page=0&size=20` → `PageResponse<UserProfile>`
### GET `/users/{id}` → `UserProfile`
### GET `/users/{id}/timeline?page=0&size=50` → `PageResponse<UserEvent>`

## Export (ADMIN/ANALYST)

### POST `/export/overview.csv` — body: `EventFilter`
### POST `/export/funnel.csv` — body: `FunnelRequest`

Returns `text/csv` with `Content-Disposition: attachment`.
