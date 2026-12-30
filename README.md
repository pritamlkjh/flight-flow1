# FlightFlow v2 — Flight Booking, Recommendations & AI Trip Planner

Full-stack travel platform built inside a single cohesive stack: **Spring Boot 4 (Java 17) + PostgreSQL (`pgvector` + `pg_trgm`) + React 19 / TypeScript / Tailwind CSS**.

## Highlights

- **Security & Production Backend:** Spring Security + stateless JWT access/refresh rotation, BCrypt passwords, RBAC (`USER` / `ADMIN`), restricted CORS, Bucket4j rate limiting, `BigDecimal` money, UTC `Instant` timestamps, DTOs + Bean Validation, centralized `@RestControllerAdvice`, **Flyway** (`V1`–`V7`), and immutable **Audit Logs**.
- **Pro Flight Search & Discovery:** Typo-tolerant IATA airport autocomplete (`pg_trgm` — e.g. `"calcutta"` → `CCU`), URL-synced filters, **Flexible Dates Fare Heatmap**, **Explore-by-Budget Leaflet Map** with curved route arcs, **Connecting Route Graph Search** (1-stop stitched self-transfer warning), side-by-side comparison drawer, and **True-Deal Price-Quality Score** with route price history sparklines.
- **Concurrency-Safe Booking & Real-Time Seats:** Interactive aircraft cabin seat map with **STOMP WebSocket** live seat holds (10-min TTL), `@Version` optimistic locking, Adult/Child/Infant validation, special fares (Student/Senior/Armed Forces), add-ons, promo & card-BIN offers, **Wallet Split Payments**, **Fare-Change Guard**, `Idempotency-Key`, cancellation refund timeline (`+5%` bonus wallet option), delay insurance payout simulator, **PDF e-ticket with ZXing QR**, and `.ics` calendar export.
- **Personalized Travel Recommendation System:** Hybrid scorer combining user preferences/vibes, implicit activity (`VIEW`/`WISHLIST`/`BOOK`), peak-season context, true discount vs. route median, seat urgency, and **`pgvector` cosine similarity**, with explainable *"Why This Deal?"* badges and smart alternatives.
- **Flight-Aware Travel Itinerary Maker:** Generates day-by-day plans anchored to flight landing/takeoff buffers, **drag-and-drop reordering across days**, **day-clustered Leaflet map**, live budget & per-person split tracker, packing checklist, transit tips, **shareable friend-voting link**, PDF booklet, and `.ics` export.
- **Built-In AI (Zero Extra Microservice):** Natural-language flight search + cited **Fare-Rule RAG Copilot** powered by `pgvector` (optionally upgraded with Gemini/OpenAI via env vars, with deterministic local fallback and Postgres caching).
- **Admin Control Center:** Tabbed RBAC dashboard with **Recharts** revenue analytics, full **Edit Deal UI**, lifecycle state machine (`DRAFT`→`LIVE`→`PAUSED`→`EXPIRED`→`ARCHIVED`), fat-finger price anomaly guardrail, dynamic pricing toggle, flight status disruption simulator, promo codes, feature flags, audit log diffs, and support tickets.
- **PWA & Optional Demo Sandbox:** Installable manifest + service worker caching boarding passes and saved itineraries offline, `Ctrl+K` command palette, Sonner toasts, and optional one-click Demo Traveler / Demo Admin logins (disabled by default).

## Architecture

```mermaid
flowchart LR
    UI["React 19 + TS + Tailwind + Leaflet + PWA (Netlify)"] -->|REST /api/v1 + JWT| API["Spring Boot 4 API (Render Docker)"]
    UI <-->|STOMP WebSocket| API
    API --> DB["PostgreSQL 16 + pgvector + pg_trgm (Neon)"]
    API -->|Optional, cached + fallback| LLM["Gemini / OpenAI API"]
```

## Quick Start (Local)

```bash
# 1. Start PostgreSQL 16 with pgvector
docker compose up -d db

# 2. Run Spring Boot API (applies Flyway V1–V7 and seeds demo data)
cd flightapp
./mvnw -s settings.xml spring-boot:run

# 3. Run React Frontend
cd frontend/flight-frontend
npm install
npm run dev
```

Open `http://localhost:5173/auth` and sign in with your registered email/password or the seeded admin credentials (`ADMIN_SEED_EMAIL` / `ADMIN_SEED_PASSWORD`). Set `DEMO_MODE_ENABLED=true` and `VITE_DEMO_MODE=true` only if you want one-click demo buttons.

API docs: `http://localhost:8080/swagger-ui.html`  
Health & flags: `http://localhost:8080/api/v1/status`

## Environment Variables
See `.env.example` for required and optional variables (`JWT_SECRET`, `SPRING_DATASOURCE_*`, `VITE_ALLOWED_ORIGINS`, `LLM_PROVIDER`, `LLM_API_KEY`, `PAYMENT_PROVIDER`, `DEMO_MODE_ENABLED`).

## Testing

```bash
# Backend integration tests (requires pgvector Postgres on localhost:5432)
cd flightapp && mvn -s settings.xml -B test

# Frontend typecheck & production build
cd frontend/flight-frontend && npm run build
```
