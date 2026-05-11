# Event Analytics Platform

A production-grade, Mixpanel/Amplitude-style analytics platform for CleverTap event data.

| Layer       | Tech                                                    |
| ----------- | ------------------------------------------------------- |
| Frontend    | React 18 + TypeScript + Vite + Tailwind + React Flow    |
| Backend     | Java 17 + Spring Boot 3 (modular monolith → microservices) |
| Database    | TiDB (MySQL 8 wire-compatible)                          |
| Cache       | Redis                                                   |
| ML / Reco   | Python 3.11 + FastAPI (optional, phase 2)               |
| Auth        | Spring Security + JWT (Admin / Analyst roles)           |
| Build       | Maven, npm, Docker Compose                              |

## Repo layout

```
user_data_analytics/
├── backend/        Spring Boot modular monolith (analytics, funnel, user, flowmap)
├── frontend/       React + TS SPA (Dashboard, FlowMap, Funnel, User Details)
├── ml-service/     Python FastAPI recommendation engine (optional)
├── docs/           Architecture, API contracts, DB strategy, sample queries
├── docker-compose.yml
└── README.md
```

## Quick start (local)

```bash
# 1. Start TiDB + Redis (TiDB exposes MySQL on :4000)
docker compose up -d tidb redis

# 2. Backend
cd backend
./mvnw spring-boot:run

# 3. Frontend
cd ../frontend
npm install
npm run dev   # http://localhost:5173

# 4. (Optional) ML service
cd ../ml-service
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8001
```

Backend runs on `:8080`, Swagger at `/swagger-ui.html`, actuator at `/actuator`.

## Default credentials (dev only)

| User    | Password | Role    |
| ------- | -------- | ------- |
| admin   | admin123 | ADMIN   |
| analyst | pass123  | ANALYST |

## Documentation

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — system & module design
- [docs/API.md](docs/API.md) — REST contracts
- [docs/DB_STRATEGY.md](docs/DB_STRATEGY.md) — schema, indexing, sample queries
- [docs/RUN_LOCAL.md](docs/RUN_LOCAL.md) — detailed setup

## Production considerations

- Read replicas for TiDB; pre-aggregation tables refreshed via scheduled jobs.
- Redis caches `/analytics/overview`, `/filters/options`, funnel results.
- Async heavy queries via `@Async` + `CompletableFuture` (extensible to Kafka).
- All endpoints paginated; date-range required to prevent full scans.
- JWT-secured APIs, role-based authorization on funnel save & export.
