# TutorSync — Online Tutoring Platform

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.3-brightgreen?logo=springboot)
![React](https://img.shields.io/badge/React-18-61DAFB?logo=react)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL%20%2F%20Supabase-16-336791?logo=postgresql)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker)
![GitHub Actions](https://img.shields.io/badge/CI-GitHub%20Actions-2088FF?logo=githubactions)

**TutorSync** is a production-style full-stack online tutoring platform built with **Java 21, Spring Boot 3.x Microservices, Spring Cloud Gateway, Netflix Eureka, OpenFeign, Apache Kafka, WebSocket/WebRTC, PostgreSQL (Supabase-ready), Flyway, AWS S3, Docker, and React + Vite + Tailwind CSS**.

---

## Key Features

- **Role-Based Platform (`STUDENT`, `TUTOR`, `ADMIN`)**: Protected routes, Spring Security method authorization, and JWT validation at the API Gateway.
- **Supabase & Local PostgreSQL Support**: Schema-per-service ownership (`auth_schema`, `user_schema`, `booking_schema`, `session_schema`, `assignment_schema`, `payment_schema`) managed via Flyway migrations.
- **Tutor Discovery & Reviews**: Filter approved tutors by subject, keyword, max hourly rate, and rating.
- **Conflict-Free Booking Engine**: Pessimistic/optimistic locking (`@Version`) prevents double-booking under concurrent requests, enforces tutor availability windows, and computes pricing with `BigDecimal`.
- **Live WebRTC Classrooms & Recordings**: STOMP WebSocket signaling & live chat, session lifecycle (`SCHEDULED` → `LIVE` → `ENDED`), and AWS S3 pre-signed URLs (with local filesystem fallback).
- **Assignments & Grading**: Deadline-enforced student submissions and tutor evaluation with feedback.
- **Idempotent Payments**: Idempotency-key deduplication, 10% platform fee / 90% tutor earnings split, and a swap-ready `PaymentGateway` interface.

---

## Architecture

```text
React + Vite SPA (:5173)
        │  HTTPS + Bearer JWT / WSS
        ▼
API Gateway (:8080) ◄──► Eureka Server (:8761)
        │
        ├── auth-service (:8081)       ──► auth_schema
        ├── user-service (:8082)       ──► user_schema
        ├── booking-service (:8083)    ──► booking_schema   ◄──► Apache Kafka
        ├── session-service (:8084)    ──► session_schema   ──► AWS S3 / Local
        ├── assignment-service (:8085) ──► assignment_schema
        └── payment-service (:8086)    ──► payment_schema   ◄──► Apache Kafka
```

---

## Quick Start (Docker Compose)

1. Copy environment variables:
   ```bash
   cp .env.example .env
   ```
   *(To use **Supabase**, update `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET` in `.env`, and run `database/migrations/00_init_schemas.sql` once in the Supabase SQL Editor.)*

2. Start the entire stack:
   ```bash
   docker compose up -d --build
   ```

3. Access the applications:
   - **Frontend**: `http://localhost:5173`
   - **API Gateway**: `http://localhost:8080`
   - **Eureka Dashboard**: `http://localhost:8761`
   - **Swagger UI** (per service): `http://localhost:8081/swagger-ui.html` … `8086/swagger-ui.html`

---

## Running Tests

### Backend (JUnit 5, Mockito, MockMvc)
```bash
mvn -f backend/pom.xml test
```

### Frontend (Vite Production Build)
```bash
cd frontend && npm ci && npm run build
```

---

## Repository Structure

```text
TutorSync/
├── backend/
│   ├── pom.xml
│   ├── common-lib/
│   ├── eureka-server/
│   ├── api-gateway/
│   ├── auth-service/
│   ├── user-service/
│   ├── booking-service/
│   ├── session-service/
│   ├── assignment-service/
│   └── payment-service/
├── frontend/
├── database/migrations/00_init_schemas.sql
├── infrastructure/aws/DEPLOYMENT_GUIDE.md
├── .github/workflows/ci.yml
├── docker-compose.yml
├── .env.example
└── README.md
```

---

## AWS Deployment
See [infrastructure/aws/DEPLOYMENT_GUIDE.md](infrastructure/aws/DEPLOYMENT_GUIDE.md) for AWS S3, Supabase/RDS, EC2 Docker Compose, and HTTPS reverse proxy setup.
