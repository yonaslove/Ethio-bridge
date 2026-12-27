# EthioBridge — Ethiopia's AI-Assisted Unified Marketplace & Escrow Platform

**Live Frontend:** https://ethiobridge.onrender.com  
**Live Backend API:** https://ethiobridge-backend-rack.onrender.com  
**Swagger API Docs:** https://ethiobridge-backend-rack.onrender.com/api/v1/swagger-ui.html  

## Architecture

```mermaid
flowchart LR
  U[Browser / Mobile] --> FE[Angular Frontend]
  FE -->|REST / JWT / STOMP| BE[Spring Boot 3.3.4 Backend]
  BE -->|JPA / Flyway| DB[(PostgreSQL - Neon)]
  BE -->|HTTPS| AI[Python FastAPI Resume AI]
  BE -->|HTTPS| MAIL[Email Webhook / Resend / Brevo]
  BE -->|HTTPS| CHAPA[Chapa / Telebirr / CBE Birr]
```

## Core Features
- **Milestone-Based Escrow:** `PENDING → FUNDED → DELIVERED → IN_REVISION → RELEASED → COMPLETED` with automatic 10% platform fee calculation and ETB receipts.
- **Ethiopian Payments:** Chapa checkout supporting Telebirr, CBE Birr, and cards.
- **AI-Assisted Hiring:** FastAPI NLP CV parsing, deterministic candidate/job matching (`MatchingService`), and **Draft Proposal with AI**.
- **Real-Time Communication:** STOMP WebSockets chat, voice notes, and WebRTC video interviews.
- **Trust & Governance:** Fayda ID verification, dispute resolution with evidence upload, `SUPER_ADMIN` / `ADMIN` RBAC, and Audit CSV export.
- **Localization & Accessibility:** English, አማርኛ, ትግርኛ, Afaan Oromoo + Dark/Light mode + offline retry banner.
