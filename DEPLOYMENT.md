# LoanWise Deployment Notes

## Run the full stack locally

Requires Docker Desktop. Copy `.env.example` to `.env`, set a unique database password, and generate a random JWT key (Node.js is already required for frontend development):

```powershell
Copy-Item .env.example .env
node -e "console.log(require('crypto').randomBytes(32).toString('base64'))"
```

Paste the generated Base64 value into `JWT_SECRET_BASE64` in `.env`, then start the services:

```sh
docker compose up --build
```

Open the app at `http://localhost:8080`. Local verification and password-reset emails are captured by Mailpit at `http://localhost:8025`. PostgreSQL data is kept in the `postgres_data` volume. Stop the services with `docker compose down`; use `docker compose down -v` only when intentionally deleting local data.

Frontend-only development uses `cd frontend`, then `npm ci` and `npm run dev` while the Compose backend is running. Vite proxies `/api` to `http://localhost:8081`; Compose also serves the built app at `http://localhost:8080`.

## Free hosted demo (Render + Neon)

The repository includes a Render Blueprint in `render.yaml` for the free static frontend and Java API. The linked Neon project is in AWS `us-east-2`; the Render API is therefore configured for the Ohio region. For the database, use Neon Postgres: Neon currently offers a persistent free tier, while Render's free Postgres databases expire after 30 days. Free Render services sleep when idle, so the first visit after a pause may take around a minute. This setup is for a demo, not production capacity or availability.

Important: deploy using Render's **New > Blueprint** flow and `render.yaml`, not as a standalone Docker web service from the repository root. The frontend and Java API live in separate `frontend/` and `backend/` directories. `frontend/Dockerfile` and its Nginx `backend` hostname are for local Docker Compose; Render's separate services do not share that Compose DNS name.
If you previously created a standalone Docker service for the frontend, it can remain stopped while you create the Blueprint's separate static site; remove the failed service after confirming the new site works.

1. In the linked Neon project, use `.env.local` values `DATABASE_URL` (pooled) and `DATABASE_URL_UNPOOLED` (direct). Do not copy `.env.local` into GitHub or share either URL; they contain credentials.
2. Sign in to Render with the GitHub account that can access this repository. Create a Blueprint from `kabrarajat92/loan-emi-calculator` and select `render.yaml`.
3. In the API service's private environment settings, build JDBC URLs from Neon's host/database details: `DATABASE_URL=jdbc:postgresql://<pooled-host>/<database-name>?sslmode=require` and `FLYWAY_URL=jdbc:postgresql://<direct-host>/<database-name>?sslmode=require`. The pooled host is the `DATABASE_URL` host (includes `-pooler`); the direct host is the `DATABASE_URL_UNPOOLED` host (no `-pooler`). Set `DATABASE_USERNAME` and `DATABASE_PASSWORD` separately from the Neon connection details; do not put credentials inside either JDBC URL.
4. Configure Brevo's HTTPS transactional email API for the hosted demo. Render Free blocks outbound SMTP on ports 25, 465, and 587, so the API uses HTTPS on port 443 instead. In Brevo, create an API key and verify the sender address. Set `BREVO_API_KEY` to the API key (not the SMTP key), `MAIL_FROM` to the verified sender address, and `MAIL_SENDER_NAME` to the sender display name. The Blueprint selects `MAIL_TRANSPORT=brevo` and disables the unused SMTP health check. Keep the API key in Render's secret environment settings, never in the repository.
5. Deploy the Blueprint. Flyway applies the database migration at API startup using the direct connection; normal application queries use the pooled connection. Check the API's `/actuator/health` endpoint and test the public frontend URL.

The default Render service names in `render.yaml` define the expected URLs: `https://loanwise-site-kabrarajat92.onrender.com` and `https://loanwise-api-kabrarajat92.onrender.com`. If Render assigns different URLs, update `CORS_ALLOWED_ORIGINS`, `FRONTEND_URL`, and `VITE_API_URL` to match, then redeploy.

## Backend API

- `POST /api/emi/calculate` — validate and calculate an EMI estimate.
- `POST /api/auth/register`, `/login`, `/refresh`, `/logout`
- `POST /api/auth/verify-email`, `/resend-verification`
- `POST /api/auth/password-reset`, `/password-reset/confirm`
- `POST /api/calculations` — recalculate and save for the authenticated user.
- `GET /api/calculations?page=0&size=5` — get that user's paginated history.
- `DELETE /api/calculations/{id}` — delete only a calculation owned by the authenticated user.
- `GET /actuator/health` — health status for platform probes.

Passwords are BCrypt-hashed; access JWTs are short-lived and refresh tokens are random, rotated, and stored only as hashes. Refresh credentials use an HttpOnly, SameSite=Strict cookie. Configure TLS and `COOKIE_SECURE=true` in production.

## Production and capacity

The design targets 100,000 registered accounts with modest concurrency, not 100,000 simultaneous requests. The frontend is static and can be served from a CDN; the API is stateless and can be horizontally scaled behind a load balancer. Use managed PostgreSQL with backups, tune each instance's `DB_POOL_SIZE` against the database connection budget, configure a transactional email provider, set a strong `JWT_SECRET_BASE64`, and set exact trusted `CORS_ALLOWED_ORIGINS` and `FRONTEND_URL` values. Place TLS termination, distributed edge rate limits, monitoring, and alerting at the hosting platform or gateway.

The Compose file is for local development, not a production deployment recipe. No real cloud resources or SMTP credentials are included. Capacity must be load-tested against the chosen infrastructure before promising a specific throughput or availability target.

## Configuration

Backend settings use environment variables: `DATABASE_URL` (pooled JDBC URL), `FLYWAY_URL` (direct JDBC URL; defaults to `DATABASE_URL`), `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `JWT_SECRET_BASE64`, `CORS_ALLOWED_ORIGINS`, `FRONTEND_URL`, `COOKIE_SECURE`, `MAIL_TRANSPORT`, `BREVO_API_KEY`, `MAIL_FROM`, `MAIL_SENDER_NAME`, `MAIL_HEALTH_ENABLED`, SMTP settings for local or SMTP-enabled hosting, and `DB_POOL_SIZE`. Never commit `.env` or use development credentials in production.
