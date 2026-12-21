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

Frontend-only development uses `npm ci` and `npm run dev` while the Compose backend is running. Vite proxies `/api` to `http://localhost:8081`; Compose also serves the built app at `http://localhost:8080`.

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

The design targets 100,000 registered accounts with modest concurrency, not 100,000 simultaneous requests. The frontend is static and can be served from a CDN; the API is stateless and can be horizontally scaled behind a load balancer. Use managed PostgreSQL with backups, tune each instance's `DB_POOL_SIZE` against the database connection budget, configure SMTP, set a strong `JWT_SECRET_BASE64`, and set exact trusted `CORS_ALLOWED_ORIGINS` and `FRONTEND_URL` values. Place TLS termination, distributed edge rate limits, monitoring, and alerting at the hosting platform or gateway.

The Compose file is for local development, not a production deployment recipe. No real cloud resources or SMTP credentials are included. Capacity must be load-tested against the chosen infrastructure before promising a specific throughput or availability target.

## Configuration

Backend settings use environment variables: `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `JWT_SECRET_BASE64`, `CORS_ALLOWED_ORIGINS`, `FRONTEND_URL`, `COOKIE_SECURE`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_AUTH`, `SMTP_STARTTLS`, and `DB_POOL_SIZE`. Never commit `.env` or use development credentials in production.
