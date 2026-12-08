-- =============================================================================
-- TutorSync Database Schema Initialization
-- Compatible with both Supabase PostgreSQL and local PostgreSQL 16.
-- Run this once on Supabase SQL Editor (or automatically via Docker init).
-- Each microservice owns its dedicated schema and manages its own tables via Flyway.
-- =============================================================================

CREATE SCHEMA IF NOT EXISTS auth_schema;
CREATE SCHEMA IF NOT EXISTS user_schema;
CREATE SCHEMA IF NOT EXISTS booking_schema;
CREATE SCHEMA IF NOT EXISTS session_schema;
CREATE SCHEMA IF NOT EXISTS assignment_schema;
CREATE SCHEMA IF NOT EXISTS payment_schema;
