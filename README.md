# Store Catalog — Multi-Store + Restock Assistant

Full-stack app: **Java (Spring Boot)** backend, **Angular** frontend, **PostgreSQL**. Multi-store product catalog with categories, inventory, and a **Smart Restock Assistant** that compares your prices to **real market data** (PricesAPI) and flags restock-soon / underpriced / overpriced.

This README lets an evaluator go from a fresh machine to a running app as quickly as possible. It includes:

1. **`.env.example`** — [.env.example](.env.example) has working defaults for all required env vars (Postgres: host, port, db, user, password). No secret values required for core functionality; optional keys (PricesAPI, email) documented in the file.
2. **Setup instructions** covering:
   - **Starting dependencies (including Postgres):** Docker: `docker compose up --build -d` starts Postgres, backend, and frontend. Without Docker: `docker compose up -d postgres` or local Postgres (create DB `appdb`).
   - **Running migrations (and optional seed data):** Flyway runs automatically when the backend starts; no separate migrate or seed command.
   - **Starting the app:** Docker: clone repo, then `docker compose up --build -d` — app at http://localhost:4200, API at http://localhost:8080. Without Docker: start Postgres, then `cd backend && ./mvnw spring-boot:run`, then `cd frontend && npm install && npm start`.
   - **Running tests:** Backend: `cd backend && mvn test`. Frontend: `cd frontend && npm test`.
3. **A happy path** — Seed data runs on first backend start. Open http://localhost:4200 → log in as **admin** / **password** → use Products, Categories, Stores, and Restock Report immediately. Sign up available for new users.
4. **"Notes to Evaluator"** — Tradeoffs: single JWT for demo, seeded admin + sign-up, PricesAPI with 1h cache and retry/circuit breaker, optional Vault. Limitations: no RBAC, CORS localhost, restock market price shows NO_DATA without API key. Next: auth refresh, per-store users, more category mappings, additional price sources.

---

## Quick start

```bash
git clone https://github.com/nabilashah409/enbasis-assesment.git
cd enbasis-assesment
cp .env.example .env   # optional for Docker
docker compose up --build -d
```

Open **http://localhost:4200** and log in as **admin** / **password**.

**Without Docker:** Start Postgres (`docker compose up -d postgres` or local), then `cd backend && ./mvnw spring-boot:run`, then `cd frontend && npm install && npm start`. Copy `.env.example` to `.env` and set Postgres vars.

**Tests:** `cd backend && mvn test` · `cd frontend && npm test`

---

## Optional: API key and email

- **Restock market prices:** Free key at [pricesapi.io](https://pricesapi.io/) → add `PRICESAPI_API_KEY=your-key` to `.env`. Without it, market price shows NO_DATA.
- **Low-stock emails:** [App Password](https://myaccount.google.com/apppasswords) → set `EMAIL_NOTIFICATIONS_ENABLED=true`, `GMAIL_USER`, `GMAIL_APP_PASSWORD` in `.env`.

---

## What’s included

| Layer | Tech |
|-------|------|
| Frontend | Angular 18, auth (JWT), sign-up, products/categories/stores CRUD, Restock Report |
| Backend | Spring Boot 3, JPA, Flyway, PostgreSQL, JWT auth, caching (Caffeine), resilience (Retry + Circuit Breaker), optional Vault |
| DB | PostgreSQL 16 |
| Restock | PricesAPI (free key at pricesapi.io); flags: restock soon, underpriced, overpriced |

**API:** **GET** `/api/health` — no auth. All other `/api/*` require **Authorization: Bearer &lt;token&gt;** (from **POST** `/api/auth/login`).

---

## Testing low-stock emails

- **Scheduled job** runs daily at 8:00 (`app.notifications.low-stock-cron`). Sends one email per store to OWNERs and users with store access who have an email set in **Settings → Profile**.
- **To test:** Enable mail in `.env`, set your email in the app, have at least one product below restock threshold, then **POST** `/api/restock/send-low-stock-notifications` as OWNER/MANAGER (or use **Update stock** in the profile menu to simulate sales, then trigger **Send low-stock notifications**).

---

## Notes to Evaluator

- **Tradeoffs:** Single JWT for demo; seeded admin + sign-up; PricesAPI with 1h cache, retry + circuit breaker; optional HashiCorp Vault.
- **Limitations:** No RBAC; CORS allows localhost; restock market price is NO_DATA without `PRICESAPI_API_KEY`.
- **What I’d build next:** Auth refresh, per-store users, more category mappings, additional price sources.
- **Register API:** **POST** `/api/auth/register` — body `{ "username": "...", "password": "..." }` (min 2 chars, 6 chars); returns same shape as login.
