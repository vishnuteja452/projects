# Ticks Tickets

Full-stack event ticketing platform built with **Spring Boot**, **PostgreSQL**, **Keycloak (OIDC/RBAC)**, **ZXing QR Codes**, **Stripe Checkout**, and **React + Vite + TypeScript**.

## Features
- **Attendees**: Browse & search published events, select ticket tiers, purchase tickets (Stripe Checkout when configured, or local demo checkout fallback), and view scannable PNG QR passes.
- **Organizers (`ROLE_ORGANIZER`)**: Create, edit, publish, and delete events and ticket tiers with availability limits.
- **Staff (`ROLE_STAFF`)**: Validate attendee passes at the venue via webcam QR scan or manual ticket ID entry.
- **Security & Auditing**: Stateless OAuth2 Resource Server JWT authentication with Keycloak, automatic user provisioning, and Spring Data JPA auditing.

## Quick Start

### 1. Start PostgreSQL & Keycloak
```powershell
cd backend
docker compose up -d
```

### 2. Run the Spring Boot Backend
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
Optional Stripe test mode (leave unset to use local demo checkout):
```powershell
$env:STRIPE_SECRET_KEY = "sk_test_..."
$env:STRIPE_WEBHOOK_SECRET = "whsec_..."
.\mvnw.cmd spring-boot:run
```

### 3. Run the React Frontend
```powershell
cd frontend
npm.cmd install --legacy-peer-deps
npm.cmd run dev
```
Open `http://localhost:5173`.
