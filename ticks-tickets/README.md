# Ticks Tickets — Full-Stack Event Ticketing & QR Validation Platform

**Ticks Tickets** is a full-stack event ticketing platform built with **Spring Boot 4 (Java 25)**, **PostgreSQL**, **Keycloak (OIDC/RBAC)**, **ZXing QR Codes**, **Stripe Checkout**, and **React 19 + TypeScript**.

### Live Working Demo
![Ticks Tickets Live Demo](docs/demo/ticks-tickets-demo.gif)

---

## 1. Project Introduction

Ticks Tickets enables event organizers to create and publish multi-tier events, attendees to search events, purchase tickets, and access scannable QR passes, and venue staff to validate passes at the door via webcam QR scan or manual lookup.

## 2. Features

- **Public Event Storefront**: Browse and search published events by name or venue, inspect event details, compare ticket tiers, and check real-time availability.
- **Role-Based Access Control (Keycloak OIDC)**:
  - `ROLE_ORGANIZER`: Create, edit, publish, and delete events and ticket tiers.
  - `ROLE_ATTENDEE`: Purchase tickets, view order history, and display PNG QR passes.
  - `ROLE_STAFF`: Validate tickets at venue gates via webcam QR scanner (`QR_SCAN`) or manual ticket ID entry (`MANUAL`).
- **Concurrency-Safe Ticket Issuance**: Pessimistic database locking (`PESSIMISTIC_WRITE`) prevents overselling limited ticket tiers.
- **QR Code Generation & Single-Entry Validation**: Server-generated 300×300 PNG QR codes via ZXing; first validation returns `VALID`, duplicate scans return `INVALID`.
- **Stripe Checkout + Webhook (with Local Demo Fallback)**: Creates Stripe Checkout sessions and fulfills tickets idempotently on `checkout.session.completed`, or automatically uses local demo checkout when `STRIPE_SECRET_KEY` is unset.

## 3. Screenshots

| Storefront Home | Event Details & Tiers | Organizer Portal |
|---|---|---|
| ![Storefront](docs/screenshots/01-storefront.png) | ![Event Details](docs/screenshots/03-event-details.png) | ![Organizer Portal](docs/screenshots/04-organizer-portal.png) |

## 4. Technologies Used

- **Backend**: Java 25, Spring Boot 4.2, Spring Security (OAuth2 Resource Server / JWT), Spring Data JPA, MapStruct, Lombok, ZXing, Stripe Java SDK
- **Database & Identity**: PostgreSQL, Keycloak (Docker Compose)
- **Frontend**: React 19, TypeScript, Vite, Tailwind CSS, `react-oidc-context`, `@yudiel/react-qr-scanner`, `lucide-react`

## 5. Architecture Overview

See [ARCHITECTURE.md](ARCHITECTURE.md) for the system diagram, security filter chain, pessimistic locking strategy, and payment/QR flows.

## 6. Project Structure

```text
ticks-tickets/
├── backend/
│   ├── docker-compose.yml            # PostgreSQL, Adminer (8888), Keycloak (9090)
│   ├── pom.xml
│   └── src/main/java/com/teja/tickets/
│       ├── config/                   # SecurityConfig, JwtAuthenticationConverter, JpaConfiguration, QrCodeConfig
│       ├── controllers/              # PublishedEvent, Event, Ticket, TicketType, Payment, StripeWebhook, Validation
│       ├── domain/                   # Request models, MapStruct DTOs, JPA entities & enums
│       ├── exceptions/               # Domain exceptions & GlobalExceptionHandler
│       ├── filters/                  # UserProvisioningFilter
│       ├── mappers/                  # EventMapper, TicketMapper, TicketValidationMapper
│       ├── repositories/             # Spring Data JPA repositories
│       ├── services/                 # Business services & implementations
│       └── util/                     # JwtUtil
├── frontend/
│   ├── package.json
│   ├── vite.config.ts                # Proxies /api -> http://localhost:8080
│   └── src/
│       ├── components/               # NavBar, PublishedEventCard, SimplePagination, ProtectedRoute, UI
│       ├── domain/                   # TypeScript API & entity types
│       ├── hooks/                    # useRoles (JWT realm_access decoder)
│       ├── lib/                      # API client & safe date formatting utilities
│       └── pages/                    # Storefront, Event Details, Checkout, Organizer & Staff Dashboards
└── docs/
    ├── demo/ticks-tickets-demo.gif
    └── screenshots/
```

## 7. Quick Start

### 1. Start PostgreSQL & Keycloak
```powershell
cd backend
docker compose up -d
```

### 2. Start the Spring Boot Backend (`http://localhost:8080`)
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
Optional Stripe test mode (leave unset to use built-in local demo checkout):
```powershell
$env:STRIPE_SECRET_KEY = "sk_test_..."
$env:STRIPE_WEBHOOK_SECRET = "whsec_..."
.\mvnw.cmd spring-boot:run
```

### 3. Start the React Frontend (`http://localhost:5173`)
```powershell
cd frontend
npm.cmd install --legacy-peer-deps
npm.cmd run dev
```
Open `http://localhost:5173`.
