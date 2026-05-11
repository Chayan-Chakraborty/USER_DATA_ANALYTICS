# Run locally

## Prereqs
- Java 17, Maven 3.9+
- Node 20+
- Docker (for TiDB + Redis)
- (Optional) Python 3.11 for ML service

## 1. Start TiDB & Redis

```bash
docker compose up -d tidb redis
```

TiDB exposes MySQL on port `4000` (root, no password). Connect:

```bash
mysql -h 127.0.0.1 -P 4000 -u root
```

## 2. Create database & schema

```sql
CREATE DATABASE IF NOT EXISTS data_warehouse;
USE data_warehouse;
SOURCE backend/src/main/resources/db/migration/V1__schema.sql;
```

(If `ct_events` already exists with data, skip the `CREATE TABLE` statements
and just run the `CREATE INDEX` and `CREATE TABLE saved_funnels` ones.)

## 3. Drop the CleverTap Excel file

Place `CleverTap_Event_Hierarchy.xlsx` at:

```
backend/src/main/resources/CleverTap_Event_Hierarchy.xlsx
```

Without it, `/events/flow` returns an empty graph (the rest of the app still works).

## 4. Backend

```bash
cd backend
./mvnw spring-boot:run
# → http://localhost:8080/api
# → http://localhost:8080/api/swagger-ui.html
```

Override env vars:

```bash
SPRING_DATASOURCE_URL=jdbc:mysql://localhost:4000/data_warehouse?useSSL=false \
SPRING_DATASOURCE_USERNAME=root \
JWT_SECRET=$(openssl rand -hex 32) \
./mvnw spring-boot:run
```

## 5. Frontend

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
# → http://localhost:5173
```

## 6. (Optional) ML service

```bash
cd ml-service
python -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8001
```

## 7. Or: full stack via Docker

```bash
docker compose up --build
```

## Login

| User    | Password | Role            |
| ------- | -------- | --------------- |
| admin   | admin123 | ADMIN, ANALYST  |
| analyst | pass123  | ANALYST         |
