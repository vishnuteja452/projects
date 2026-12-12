<div align="center">

# 🚀 Vishnu Teja — Full-Stack Project Portfolio

[![GitHub](https://img.shields.io/badge/GitHub-vishnuteja452-181717?style=for-the-badge&logo=github)](https://github.com/vishnuteja452)
[![Node.js](https://img.shields.io/badge/Node.js-339933?style=for-the-badge&logo=nodedotjs&logoColor=white)](https://nodejs.org/)
[![MongoDB](https://img.shields.io/badge/MongoDB-47A248?style=for-the-badge&logo=mongodb&logoColor=white)](https://www.mongodb.com/)
[![React](https://img.shields.io/badge/React-61DAFB?style=for-the-badge&logo=react&logoColor=black)](https://react.dev/)
[![Express](https://img.shields.io/badge/Express-000000?style=for-the-badge&logo=express&logoColor=white)](https://expressjs.com/)
[![Java](https://img.shields.io/badge/Java_17+-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)](https://www.postgresql.org/)

**A curated collection of full-stack web and Core Java systems applications showcasing backend architecture, peer-to-peer networking, authentication systems, and modern UI development.**

---

</div>

## 📂 Projects

| # | Project | Description | Tech Stack |
|---|---------|-------------|------------|
| 1 | [**VidTube**](./vidtube) | Full-stack video hosting platform | React · Node.js · Express · MongoDB · Cloudinary · JWT |
| 2 | [**Basecamp PM System**](./basecamp_pm_system) | Project management dashboard | Node.js · Express 5 · MongoDB · JWT · Nodemailer |
| 3 | [**General Electric Elevators**](./general_electric_elevators) | Corporate enterprise portal | Node.js · Express · MongoDB · JWT · Vanilla JS |
| 4 | [**Postra**](./postra) | Threaded discussion forum | Node.js · Express · MongoDB · Passport.js · Google OAuth |
| 5 | [**DropLink**](./droplink) | Peer-to-peer LAN file & folder sharing desktop app | Java 17 · Swing · TCP/UDP Sockets · SHA-256 · Maven · JUnit 5 |
| 6 | [**Ticks Tickets**](./ticks-tickets) | Full-stack event ticketing & QR validation platform | Spring Boot 4 · Java 25 · PostgreSQL · Keycloak · React 19 · Stripe |

---

## 🎬 VidTube

> A feature-rich video hosting platform inspired by YouTube, with a sleek dark-mode UI and full creator studio.

<table>
<tr>
<td width="50%">

### ✨ Key Features
- 🔐 JWT-based authentication with secure HttpOnly cookies
- 📹 Real video uploading with Cloudinary integration
- 🎨 Premium dark-mode UI built with React
- 📺 Embedded YouTube player for video playback
- 📊 Creator Studio with channel analytics dashboard
- 🔔 Subscribe to channels & personalized subscription feed
- 💬 Comment system on videos
- 📜 Watch history tracking

</td>
<td width="50%">

### 🛠 Tech Stack
| Layer | Technology |
|-------|-----------|
| Frontend | React 19 · Vite · React Router |
| Backend | Node.js · Express 5 |
| Database | MongoDB · Mongoose |
| Auth | JWT · bcrypt · cookie-parser |
| Storage | Cloudinary · Multer |
| API | RESTful with aggregation pipelines |

</td>
</tr>
</table>

<details>
<summary><b>📁 Project Structure</b></summary>

```
vidtube/
├── frontend/               # React SPA
│   ├── src/
│   │   ├── pages/          # Home, Watch, Channel, Studio, Auth
│   │   ├── context/        # AuthContext (global state)
│   │   └── data/           # Video seed data
│   └── public/
├── src/                    # Express Backend
│   ├── controllers/        # User, Video, Comment, Like, Subscription, Playlist, Tweet
│   ├── models/             # Mongoose schemas
│   ├── routes/             # API route definitions
│   ├── middlewares/        # Auth, error handling, file upload
│   └── utils/              # API helpers, Cloudinary config
└── package.json
```

</details>

---

## 📋 Basecamp PM System

> A production-ready project management dashboard with role-based access control, task tracking, and email notifications.

<table>
<tr>
<td width="50%">

### ✨ Key Features
- 🔐 Full authentication with password recovery via email
- 📁 CRUD operations for projects, tasks, and subtasks
- 👥 Role-based access control (Admin · Project Admin · Member)
- ✉️ Email invitations for team members via Nodemailer
- 📊 Inline status updates and due date tracking
- 🎨 Premium glassmorphism dark-mode design

</td>
<td width="50%">

### 🛠 Tech Stack
| Layer | Technology |
|-------|-----------|
| Frontend | Vanilla JS · CSS3 (SPA) |
| Backend | Node.js · Express 5 |
| Database | MongoDB · Mongoose 9 |
| Auth | JWT · bcrypt |
| Email | Nodemailer · Mailgen |
| Validation | express-validator |

</td>
</tr>
</table>

---

## 🏢 General Electric Elevators

> A corporate enterprise portal for an elevator company, featuring employee management, project tracking, and ticket systems.

<table>
<tr>
<td width="50%">

### ✨ Key Features
- 🔐 Secure authentication with admin-only routes
- 🎫 Ticket management system for service requests
- 📁 Project and attendance tracking
- 👥 User role management with middleware guards
- 🎨 Responsive corporate UI

</td>
<td width="50%">

### 🛠 Tech Stack
| Layer | Technology |
|-------|-----------|
| Frontend | Vanilla JS · CSS3 |
| Backend | Node.js · Express |
| Database | MongoDB · Mongoose |
| Auth | JWT · bcrypt |

</td>
</tr>
</table>

---

## 💬 Postra

> **P**articipation **O**riented **S**tructured **T**hreaded **R**esponse **A**pplication — a full-featured discussion forum with threaded conversations and social authentication.

<table>
<tr>
<td width="50%">

### ✨ Key Features
- 🔐 Dual authentication: local + Google OAuth 2.0
- 💬 Threaded conversation system with nested comments
- 🏷️ Tag-based post categorization
- 👤 Guest browsing mode
- 🤖 AI-powered content assistance via Gemini API
- 🎨 Modern, responsive forum UI

</td>
<td width="50%">

### 🛠 Tech Stack
| Layer | Technology |
|-------|-----------|
| Frontend | Vanilla JS · CSS3 |
| Backend | Node.js · Express |
| Database | MongoDB · Mongoose |
| Auth | Passport.js · Google OAuth 2.0 · JWT |
| AI | Google Gemini API |

</td>
</tr>
</table>

---

## 🔗 DropLink

> A genuine peer-to-peer local network (LAN/Wi-Fi) file & folder sharing desktop application built in Core Java & Swing — featuring custom TCP framing, UDP peer discovery, SHA-256 integrity verification, and zero cloud dependencies.

![DropLink Live Transfer Demo](./droplink/docs/demo/droplink-demo.gif)

<table>
<tr>
<td width="50%">

### ✨ Key Features
- 🌐 Direct peer-to-peer TCP chunked streaming (no cloud upload)
- 📡 UDP broadcast LAN peer discovery + manual IP:port fallback
- 📁 Multi-file & recursive folder sharing preserving relative paths
- 🛡️ Explicit incoming transfer approval dialog & path-traversal protection
- 🔐 Streaming SHA-256 checksum verification with atomic `.part` commits
- 📊 Live transfer cards (speed, ETA, byte progress, cancellation)
- 📜 Persistent JSON transfer history with search & filters
- ✅ 27 automated JUnit 5 unit & integration tests

</td>
<td width="50%">

### 🛠 Tech Stack
| Layer | Technology |
|-------|-----------|
| Language | Core Java 17+ |
| Desktop UI | Java Swing · AWT / Java2D (Light & Dark themes) |
| Networking | `Socket` · `ServerSocket` · `DatagramSocket` · `ExecutorService` |
| Security | SHA-256 (`MessageDigest`) · `SecureRandom` · Path Sanitization |
| Persistence | Local JSON (Jackson `ObjectMapper`) |
| Build & Test | Apache Maven · JUnit 5 |

</td>
</tr>
</table>

<details>
<summary><b>📖 Documentation & Architecture</b></summary>

- [**README & Setup Guide**](./droplink/README.md)
- [**System Architecture**](./droplink/ARCHITECTURE.md)
- [**TCP/UDP Binary Protocol Spec**](./droplink/NETWORK_PROTOCOL.md)
- [**Testing Guide (27 JUnit 5 Tests)**](./droplink/TESTING.md)

</details>

---

## 🎫 Ticks Tickets

> A full-stack event ticketing and QR gate-validation platform powered by Spring Boot, Keycloak RBAC, PostgreSQL, ZXing QR generation, Stripe Checkout, and React + TypeScript.

![Ticks Tickets Live Demo](./ticks-tickets/docs/demo/ticks-tickets-demo.gif)

<table>
<tr>
<td width="50%">

### ✨ Key Features
- 🔐 OAuth2/OIDC authentication & RBAC via Keycloak (`ROLE_ORGANIZER`, `ROLE_ATTENDEE`, `ROLE_STAFF`)
- 🎫 Event & ticket tier management with pessimistic inventory locking
- 📱 Server-generated 300×300 PNG QR passes via ZXing
- 📷 Live camera QR scanner & manual ticket ID gate validation
- 💳 Stripe Checkout + idempotent webhook fulfillment (with local demo checkout fallback)

</td>
<td width="50%">

### 🛠 Tech Stack
| Layer | Technology |
|-------|-----------|
| Backend | Java 25 · Spring Boot 4.2 · Spring Security · JPA |
| Database | PostgreSQL · Hibernate |
| Auth | Keycloak OIDC · JWT Resource Server |
| Payments & QR | Stripe Java SDK · ZXing |
| Frontend | React 19 · TypeScript · Vite · Tailwind CSS |

</td>
</tr>
</table>

<details>
<summary><b>📖 Setup & Architecture</b></summary>

- [**Ticks Tickets README & Setup Guide**](./ticks-tickets/README.md)
- [**System Architecture**](./ticks-tickets/ARCHITECTURE.md)

</details>

---

<div align="center">

## 🧰 Core Skills Demonstrated

| Skill | Details |
|-------|---------|
| **Backend Architecture** | RESTful API design, MVC pattern, middleware pipelines, error handling |
| **Authentication & Security** | JWT tokens, bcrypt hashing, OAuth 2.0, HttpOnly cookies, RBAC |
| **Database Design** | MongoDB schema design, Mongoose ODM, aggregation pipelines, pagination |
| **Frontend Development** | React 19, Vite, SPA routing, global state management, responsive design |
| **Cloud Integration** | Cloudinary media storage, Nodemailer SMTP, third-party API integration |
| **DevOps & Tooling** | Git version control, environment configuration, development workflows |

---

### 📫 Get In Touch

Built with ❤️ by **Vishnu Teja**

[![GitHub](https://img.shields.io/badge/GitHub-vishnuteja452-181717?style=flat-square&logo=github)](https://github.com/vishnuteja452)

</div>