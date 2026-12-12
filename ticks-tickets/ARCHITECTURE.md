# Ticks Tickets Architecture

Ticks Tickets uses a layered Spring Boot backend paired with a React + TypeScript single-page frontend, Keycloak for OpenID Connect authentication/RBAC, and PostgreSQL for persistence.

## System Overview

```
+-------------------------------------------------------------------+
|                     React 19 + Vite Frontend                      |
|  Storefront, Event Details, Checkout, Tickets, QR Pass, Scanner   |
+-------------------------------------------------------------------+
            |  OIDC (PKCE)                         |  /api/v1/* (JWT)
            v                                      v
+------------------------+            +-----------------------------+
|        Keycloak        |            |   Spring Boot 4.2 Backend   |
|  Realm:                |            |  SecurityFilterChain        |
|  event-ticket-platform |            |  JwtAuthenticationConverter |
|  Roles: ORGANIZER,     |            |  UserProvisioningFilter     |
|  ATTENDEE, STAFF       |            +-----------------------------+
+------------------------+                         |
                                                   v
                              +-------------------------------------+
                              |     Controllers & MapStruct DTOs    |
                              |  PublishedEventController (Public)  |
                              |  EventController (ROLE_ORGANIZER)   |
                              |  TicketController / PaymentCtrl     |
                              |  TicketValidationController (STAFF) |
                              +-------------------------------------+
                                                   |
                                                   v
                              +-------------------------------------+
                              |      Service & Integration Layer    |
                              |  EventService, TicketTypeService,   |
                              |  QrCodeService (ZXing PNG),         |
                              |  StripePaymentService (or Demo)     |
                              +-------------------------------------+
                                                   |
                                                   v
                              +-------------------------------------+
                              |       Spring Data JPA / Postgres    |
                              |  User, Event, TicketType, Ticket,   |
                              |  QrCode, TicketValidation           |
                              +-------------------------------------+
```

## Key Architectural Decisions

1. **Keycloak RBAC + Stateless JWT Resource Server**: Authentication happens via OIDC Authorization Code Flow with PKCE in Keycloak (`localhost:9090`). Spring Security validates incoming Bearer JWTs and extracts `ROLE_*` authorities from `realm_access.roles` via `JwtAuthenticationConverter`.
2. **Automatic User Provisioning**: `UserProvisioningFilter` executes after `BearerTokenAuthenticationFilter`, ensuring any newly authenticated Keycloak user (`sub` UUID) is provisioned in PostgreSQL (`users` table) on their first API request.
3. **Pessimistic Locking for Ticket Inventory**: `TicketTypeRepository.findByIdWithLock` acquires a `PESSIMISTIC_WRITE` lock before counting sold tickets and issuing a new ticket, preventing overselling under concurrent checkout requests.
4. **ZXing QR Generation & Gate Validation**: Every issued ticket receives a `UUID`-backed `QrCode` entity whose 300×300 PNG image is stored Base64-encoded and served via `GET /api/v1/tickets/{ticketId}/qr-codes`. `TicketValidationServiceImpl` marks the first validation attempt `VALID` and subsequent attempts `INVALID`.
5. **Stripe Checkout + Idempotent Webhook (with Demo Fallback)**: `StripePaymentServiceImpl` creates Stripe Checkout `Session`s using server-side `TicketType.price` values and fulfills tickets via `POST /api/v1/webhooks/stripe` (verified with `Stripe-Signature` and deduplicated by `stripe_session_id`). When `STRIPE_SECRET_KEY` is unset, it falls back cleanly to a local demo checkout session so the full ticketing and QR flow runs offline/without a Stripe account.
