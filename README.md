# Dalchini — Production Restaurant Ordering Platform

A full-stack restaurant ordering platform built with React + Spring Boot + MySQL.

## Tech Stack

| Layer | Technology |
|---|---|
| Frontend | React 18, TypeScript, Vite, Tailwind CSS, TanStack Query |
| Backend | Java 21, Spring Boot 3.3, Spring Security 6, JPA/Hibernate |
| Database | MySQL 8 |
| Payments | Razorpay |
| Images | Cloudinary |
| Auth | JWT (JJWT 0.12.6) |

## Project Structure

```
dalchini/
├── backend/          # Spring Boot application
├── frontend/         # React SPA
├── docker-compose.yml
├── .env.example
└── README.md
```

## Prerequisites

- Java 21 (JDK)
- Node.js 20+ and npm
- MySQL 8 (or Docker)
- Maven 3.9+

## Quick Start

### 1. Clone and configure

```bash
git clone <repo-url>
cd dalchini
cp .env.example .env
# Edit .env with your local values
```

### 2. Start MySQL (via Docker)

```bash
docker compose up -d mysql
```

### 3. Start Backend

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### 4. Start Frontend

```bash
cd frontend
npm install
npm run dev
```

### 5. Access

- Frontend: http://localhost:5173
- Backend API: http://localhost:8080/api
- Swagger UI: http://localhost:8080/swagger-ui.html

## Environment Variables

See `.env.example` for all required configuration.

## Production Deployment (Docker)

1. Copy `.env.example` to `.env` and populate all production credentials (`MYSQL_ROOT_PASSWORD`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`, `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`).
2. Build and launch the full stack (MySQL + Spring Boot `prod` profile + Nginx/React SPA):

```bash
docker compose -f docker-compose.prod.yml up -d --build
```

3. Verify service health:

```bash
docker compose -f docker-compose.prod.yml ps
```

> Place a TLS-terminating reverse proxy (e.g., Caddy, Nginx with Certbot, or a cloud load balancer) in front of port `80` in production so `app.cookie.secure=true` and HSTS operate over HTTPS.

## User Roles

| Role | Access |
|---|---|
| CUSTOMER | Browse menu, order food, track orders |
| OWNER | Manage restaurant, menu, orders |
| DELIVERY_PARTNER | Accept and deliver orders |
| ADMIN | Platform-wide management |

## Development

- Backend tests: `cd backend && mvn test`
- Frontend tests: `cd frontend && npm test`
- Frontend build: `cd frontend && npm run build`

## License

Private — All rights reserved.
