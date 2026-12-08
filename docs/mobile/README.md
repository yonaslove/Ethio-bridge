# EthioBridge Mobile App Documentation

Welcome to the mobile developer hub for **EthioBridge**.  
Your mobile application (Flutter, React Native, Kotlin/Swift, or Capacitor) shares **one single PostgreSQL database and business-logic layer** with the EthioBridge web platform by communicating exclusively through the Spring Boot REST and WebSocket APIs.

---

## Architecture: How Web and Mobile Share One Database

> **Golden Rule:** Never connect a mobile app directly to PostgreSQL over JDBC/TCP. Exposing database credentials in an APK/IPA allows anyone to decompile the app and read or drop your database.

Instead, both clients talk to the **same Spring Boot backend**, which enforces authentication, rate limits, Chapa payment verification, escrow locks, and database transactions:

```text
  [ Angular Web App ] ──┐
                        ├──► HTTPS REST (/api/v1/*) + WSS (/ws/events) ──► [ Spring Boot Backend ] ──► [ PostgreSQL DB ]
  [ Mobile App      ] ──┘                                                         │
                                                                                  ├──► Python FastAPI AI Service
                                                                                  ├──► Chapa Payments & Transfers
                                                                                  └──► FCM HTTP v1 Push Alerts
```

When a user registers, applies to a listing, funds a milestone, or withdraws to Telebirr on the mobile app, it immediately appears on the web app (and vice versa) because **both read and write the exact same PostgreSQL tables** (`app_user`, `listing`, `contract`, `contract_milestone`, `message`, `notification`, `wallet_withdrawals`, `device_tokens`, etc.).

---

## Documentation Files

1. **[MOBILE_BUILD_GUIDE.md](./MOBILE_BUILD_GUIDE.md)** — Full step-by-step guide to building the mobile app:
   - Production, Render, and local emulator environment URLs
   - Flutter project setup, folder structure, HTTP client + token refresh interceptor
   - Password & Phone SMS OTP authentication + session management
   - Firebase Cloud Messaging (FCM HTTP v1) push registration
   - Chapa ETB Checkout (14 rails), Escrow Deliverables, Wallet Withdrawals & PDF Receipts
   - WebRTC Video Interview signaling (`STUN/TURN` + `/ws/events`)
   - 4-Language support (`en`, `am`, `ti`, `om`) + Chat translation
   - Alternative Capacitor Android build directly from the Angular frontend
   - Release signing & Google Play checklist
2. **[MOBILE_API_REFERENCE.md](./MOBILE_API_REFERENCE.md)** — Exact verified REST endpoints, request/response fields, and `/ws/events` WebSocket message schemas from the Spring Boot backend.
