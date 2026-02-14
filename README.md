# Store Catalog — Multi-Store + Restock Assistant

Full-stack app: **Java (Spring Boot)** backend, **Angular** frontend, **PostgreSQL**. Multi-store product catalog with categories, inventory, and a **Smart Restock Assistant** that compares your prices to **real market data** (PricesAPI) and flags restock-soon / underpriced / overpriced.

## What evaluators need to run the project

- **Required:** Docker (and Docker Compose). Nothing else. No API keys, no app passwords.
- **Optional — Restock market prices:** Get a free key at [pricesapi.io](https://pricesapi.io/), add `PRICESAPI_API_KEY=your-key` to a `.env` file in the project root. Without it, the Restock Report still runs; market price shows as NO_DATA.
- **Optional — Low-stock emails:** Gmail (or any SMTP). Use an [App Password](https://myaccount.google.com/apppasswords) and set `EMAIL_NOTIFICATIONS_ENABLED=true`, `GMAIL_USER`, `GMAIL_APP_PASSWORD` in `.env`. Only needed to test the email notification flow.

## Quick start (Docker)

```bash
git clone <your-repo-url>
cd Start
docker compose up --build -d
```

Migrations and seed data run automatically when the backend starts (Flyway). No extra steps.

**Open http://localhost:4200** → log in as `admin` / `password` (or create an account), then use **Products**, **Categories**, **Stores**, and **Restock Report**.

## What’s included

| Layer | Tech |
|-------|------|
| Frontend | Angular 18, auth (JWT), **sign-up**, products/categories/stores CRUD, Restock Report |
| Backend | Spring Boot 3, JPA, Flyway, PostgreSQL, JWT auth, **caching (Caffeine)**, **resilience (Retry + Circuit Breaker)**, optional **Vault** |
| DB | PostgreSQL 16 |
| Restock | **PricesAPI** (free key at pricesapi.io) for market price comparison; flags: restock soon, underpriced, overpriced |

## Run without Docker

1. **Postgres:** `docker compose up -d postgres` or local Postgres (create DB `appdb`).
2. **Backend:** `cd backend && ./mvnw spring-boot:run`. Copy `.env.example` to `.env` and set Postgres vars.
3. **Frontend:** `cd frontend && npm install && npm start`. App at http://localhost:4200, API at http://localhost:8080.

**Tests:** Backend (JUnit 5): `cd backend && mvn test`. Frontend (Karma/Jasmine): `cd frontend && npm test`.

## Environment

- **Docker:** Defaults in `docker-compose.yml` are enough. Copy `.env.example` to `.env` only if you want to set an API key or email.
- **Run without Docker:** Copy `.env.example` to `.env` and set Postgres connection (see file). Optional: `JWT_SECRET` (min 256-bit), `PRICESAPI_API_KEY` (see above), or Vault (`--spring.profiles.active=vault` + `VAULT_URI`, `VAULT_TOKEN`).

## API test (health)

- **GET** `/api/health` — no auth. Returns `{ "status": "UP", "backend": "ok", "database": "connected" }`.
- All other `/api/*` endpoints require **Authorization: Bearer <token>** (from **POST** `/api/auth/login`).

## Testing low-stock emails

**What triggers low-stock emails**

- A **scheduled job** runs daily at **8:00** (config: `app.notifications.low-stock-cron`, default `0 0 8 * * *`).
- It builds the restock report, keeps only rows where **stock is below the restock threshold** (`restockSoon == true`), groups by store, and sends one email per store to recipients (OWNERs + users with that store’s access) who have an **email** set in Settings.

**To test emails**

1. **Enable mail** in `.env`: `EMAIL_NOTIFICATIONS_ENABLED=true`, `GMAIL_USER`, `GMAIL_APP_PASSWORD` ([App Password](https://myaccount.google.com/apppasswords)). Or use a local fake SMTP ([MailHog](https://github.com/mailhog/MailHog), [Mailpit](https://github.com/axllent/mailpit)) and set the matching host/port/user/pass in `application.yml`.
2. **Set your user email** in the app: **Settings → Profile → Email**, then Save.
3. **Have at least one product with low stock**: stock &lt; restock threshold (or 0) so it appears as “Restock soon” in the Restock Report.
4. **Trigger the job once** (no need to wait for 8am):  
   **POST** `/api/restock/send-low-stock-notifications` with a logged-in **OWNER** or **MANAGER** (e.g. from the header “Refresh market prices” area, or via curl with `Authorization: Bearer <token>`).  
   If any items are below threshold, in-app notifications are created and emails are sent to recipients with email set.

**Optional:** Set `app.notifications.low-stock-cron` to run every minute for testing, e.g. `0 * * * * *` (then revert for production).

**Normal flow (dummy sales):** As **OWNER**, open the profile menu (avatar/username in the top bar) and click **Update stock**. This calls `POST /api/restock/simulate-sales`, which randomly reduces stock on up to 5 products (recorded as SALE). After some items go below their restock threshold, trigger **Send low-stock notifications** (or wait for the 8am cron) to send emails.

## Notes to Evaluator

- **Tradeoffs:** Single JWT secret for demo; seeded admin plus **sign-up** for new users. Restock uses **PricesAPI** with **1h cache**, **retry + circuit breaker**. Optional **HashiCorp Vault** for secrets (free, self-hosted).
- **Limitations:** No RBAC; CORS allows localhost. Without `PRICESAPI_API_KEY`, restock report shows NO_DATA for market price; with the key, PricesAPI market data is used.
- **Next:** Auth refresh, per-store users, more category mappings, optional additional price sources.
- **API:** **POST** `/api/auth/register` — body `{ "username": "...", "password": "..." }` (min 2 chars, 6 chars); returns same shape as login (token + username).
