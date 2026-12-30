# FlightFlow v2 Deployment Notes

Layout: **Netlify** (`frontend/flight-frontend`) + **Render Docker** (`flightapp`) + **Neon PostgreSQL**.

## Neon (PostgreSQL)
1. Use PostgreSQL 16+ with `vector` (`pgvector`) and `pg_trgm` extensions enabled (supported natively on Neon).
2. Copy the JDBC URL (`jdbc:postgresql://...?sslmode=require`), username, and password to Render.

## Render (Spring Boot 4 API)
- Root directory: `flightapp`
- Runtime: Docker (`Dockerfile`)
- Required env vars:
  - `SPRING_DATASOURCE_URL`
  - `SPRING_DATASOURCE_USERNAME`
  - `SPRING_DATASOURCE_PASSWORD`
  - `JWT_SECRET` (32+ bytes base64-encoded random secret)
  - `VITE_ALLOWED_ORIGINS` (e.g. `https://your-app.netlify.app,http://localhost:5173`)
  - `ADMIN_SEED_EMAIL` and `ADMIN_SEED_PASSWORD`
- Optional env vars (graceful fallback when omitted):
  - `DEMO_MODE_ENABLED=false` (default; set `true` only if intentionally enabling one-click Demo Traveler / Demo Admin sandbox accounts)
  - `GOOGLE_CLIENT_ID=<your-google-oauth-web-client-id>` (free Sign in with Google ID-token verification)
  - `LLM_PROVIDER=gemini` (or `openai` / `none`) + `LLM_API_KEY` + `LLM_MODEL`
  - `PAYMENT_PROVIDER=sandbox` (or `razorpay` + `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`)

Flyway runs `V1`–`V9` automatically on first boot (`baseline-version=0`) and validates Hibernate entities (`ddl-auto=validate`). If pointed at an existing v1 Neon DB, `V8` safely copies matching `special_deal` rows into `flight_deals` (`FF-LEG-*`), skips unknown cities, logs counts to `audit_logs`, and preserves the old `special_deal` and `booking` tables intact as backup.

## Netlify (React 19 + Vite Frontend)
- Base directory: `frontend/flight-frontend`
- Build command: `npm run build`
- Publish directory: `dist`
- Env vars:
  - `VITE_API_BASE_URL=https://YOUR-RENDER-SERVICE.onrender.com`
  - `VITE_WS_URL=https://YOUR-RENDER-SERVICE.onrender.com/ws`
  - `VITE_DEMO_MODE=false` (default; set `true` only if intentionally showing one-click demo buttons)
  - `VITE_GOOGLE_CLIENT_ID=<same-google-oauth-web-client-id>` (optional; button hides cleanly when unset)
