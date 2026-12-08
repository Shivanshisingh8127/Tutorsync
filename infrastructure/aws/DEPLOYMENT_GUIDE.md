# TutorSync AWS Deployment Guide

## 1. Database Setup (Supabase PostgreSQL or AWS RDS)
1. **Supabase**: Run `database/migrations/00_init_schemas.sql` once in the Supabase SQL Editor to create the 6 service schemas (`auth_schema`, `user_schema`, `booking_schema`, `session_schema`, `assignment_schema`, `payment_schema`).
2. Copy your Supabase PostgreSQL JDBC URL into `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` in `.env` (never commit `.env`).
3. Copy your Supabase **JWT Secret** (Project Settings → API → JWT Settings) into `JWT_SECRET`.

## 2. AWS S3 Setup (Session Recordings)
1. Create a private S3 bucket (e.g., `tutorsync-recordings-prod`).
2. Block all public access on the bucket (recordings are served via time-limited pre-signed URLs).
3. Attach an IAM Role to your EC2 instance with `s3:PutObject` and `s3:GetObject` on `arn:aws:s3:::tutorsync-recordings-prod/*`.
4. Set `STORAGE_MODE=s3` and `AWS_S3_BUCKET=tutorsync-recordings-prod` in `.env`.

## 3. AWS EC2 Deployment & HTTPS
1. Launch an Ubuntu 24.04 EC2 instance (`t3.large` recommended for all 8 Spring Boot services + Kafka).
2. Install Docker & Docker Compose v2.
3. Clone the repository, copy `.env.example` to `.env`, and run:
   ```bash
   docker compose up -d --build
   ```
4. Configure host Nginx as an HTTPS reverse proxy using Let's Encrypt (`certbot --nginx -d api.yourdomain.com -d yourdomain.com`) forwarding `/` to `localhost:5173` and `/api/` + `/ws/` to `localhost:8080`.
