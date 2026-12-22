# LoanWise EMI Calculator

A responsive React loan EMI calculator with amount, annual rate, and tenure validation. It displays monthly EMI, total interest, and total repayment, including for 0% interest. A separate Java/Spring Boot API supports optional accounts and saved calculation history.

## Run locally

```sh
cd frontend
npm ci
npm run dev
```

The calculator works without signing in. To use account registration and saved history, start the Docker Compose services as described in [DEPLOYMENT.md](./DEPLOYMENT.md).

## Verify

```sh
cd frontend
npm test
npm run build
```

Backend tests: from `backend/`, run `mvn test` with Java 21 and Maven installed.

**Stack:** React, Vite, Java 21, Spring Boot, PostgreSQL.
