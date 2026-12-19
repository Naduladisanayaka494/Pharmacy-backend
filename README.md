# Enterprise Pharmacy Management System — Backend

A production-ready Spring Boot 3.3.8 (Java 21) RESTful backend for retail and chain pharmacies in Sri Lanka, enforcing NMRA clinical compliance, FEFO inventory allocation, JWT Role-Based Access Control (RBAC), and ACID-compliant POS billing transactions.

## Key Modules & Features

- **Authentication & RBAC:** Stateless JWT authentication with 4 staff roles (`ADMIN`, `STORE_MANAGER`, `PHARMACIST`, `CASHIER`) and method-level `@PreAuthorize` enforcement.
- **Product Catalog (Base Drug Directory):** Drug classification (`OVER_THE_COUNTER`, `PRESCRIPTION_ONLY`, `NARCOTICS`), dosage forms, unified brand/generic search, and soft deletion.
- **Medicine Batch & FEFO Inventory:** Batch tracking with `BigDecimal` pricing, financial validation (`retailPrice >= unitCost`), expiry hard-blocking, FEFO (First Expired, First Out) dispensing queries, near-expiry alerts, and low-stock monitoring.
- **Prescription Verification:** Secure multipart image/PDF upload (MIME whitelisting, 5MB limit, UUID filename masking), SLMC doctor tracking, FIFO pharmacist review queue, and `PENDING -> APPROVED / REJECTED -> DISPENSED` state machine.
- **POS Sales & Billing Engine:** Atomic `@Transactional` checkout, multi-batch FEFO stock auto-allocation, `PESSIMISTIC_WRITE` database row locking to prevent negative stock, strict POM prescription enforcement, historical price freezing, and thermal receipt DTO generation.
- **Analytics & Automated Alerts:** Daily revenue/cost/gross-profit telemetry, executive dashboard KPIs, fast-moving drug rankings, and a daily Spring `@Scheduled` cron job for near-expiry alerts.

## Tech Stack

- **Backend:** Java 21, Spring Boot 3.3.8, Spring Security 6 (JWT), Spring Data JPA (Hibernate), Spring Boot Actuator
- **Database:** MySQL 8.0 (Production/Docker), H2 In-Memory (CI/CD & Test Profile)
- **API Docs:** Springdoc OpenAPI 3 / Swagger UI
- **Testing & CI/CD:** JUnit 5, Mockito, Spring Security Test (102 automated tests), GitHub Actions
- **Containerization:** Multi-stage Docker build + Docker Compose

## Quick Start (Docker Compose)

Run the entire backend + MySQL stack with a single command:

```bash
docker compose up --build -d
```

Check container health:

```bash
docker compose ps
```

### Key Local Endpoints

- **Swagger UI (Interactive API Docs):** `http://localhost:8080/swagger-ui/index.html`
- **Health Check:** `http://localhost:8080/actuator/health`
- **Default Admin Login:** `POST /api/v1/auth/login` (`username: admin`, `password: admin123`)

## Running Automated Tests

Run the full test suite (102 unit, repository, security, and RBAC integration tests) using the H2 in-memory `test` profile:

```bash
mvn clean test -Dspring.profiles.active=test
```

## Stopping Containers

```bash
docker compose down
```