# EthioBridge Mobile API & WebSocket Reference

Base URL (Production): `https://ethiobridge-backend-rack.onrender.com/api/v1`  
WebSocket URL (Production): `wss://ethiobridge-backend-rack.onrender.com/ws/events?token=<ACCESS_TOKEN>`

All authenticated endpoints expect:
```http
Authorization: Bearer <token>
Content-Type: application/json
```

---

## 1. Health & Public Reference Data

| Method | Endpoint | Auth | Notes |
| :--- | :--- | :--- | :--- |
| `GET` | `/health` | Public | Returns `{ database, aiService, status }` — useful for cold-start warmup |
| `GET` | `/skills` | Public | List standardized marketplace skills |
| `POST` | `/skills/custom` | Bearer | Add a custom `"Other"` skill |
| `GET` | `/categories` | Public | List job/service categories |
| `POST` | `/categories/custom` | Bearer | Add a custom `"Other"` category |
| `GET` | `/locations` | Public | Ethiopian cities/regions with lat/lng coordinates |
| `POST` | `/locations/custom` | Bearer | Add custom location (`name`, `region`, `latitude`, `longitude`) |

---

## 2. Authentication, Phone OTP & Sessions (`/auth`)

| Method | Endpoint | Auth | Payload / Response Summary |
| :--- | :--- | :--- | :--- |
| `POST` | `/auth/login` | Public | `{ emailOrUsername, password }` -> `{ token, refreshToken, expiresInSeconds, user, roles }` |
| `POST` | `/auth/register` | Public | `{ fullName, email, password, role: "SEEKER"\|"PROVIDER"\|"DUAL", phoneNumber, ... }` |
| `POST` | `/auth/send-login-otp` | Public | `{ phoneNumber }` (`09...`/`07...`/`+251...`) -> dispatches 5-min SMS OTP |
| `POST` | `/auth/login-phone-otp` | Public | `{ phoneNumber, code }` -> `{ token, refreshToken, user, roles }` |
| `POST` | `/auth/refresh` | Public | `{ refreshToken }` -> rotates tokens & returns fresh `AuthResponseDto` |
| `POST` | `/auth/forgot-password` | Public | `{ identifier }` (or `email`) |
| `POST` | `/auth/reset-password` | Public | `{ token, newPassword }` |
| `POST` | `/auth/send-phone-otp` | Bearer | `{ phoneNumber }` -> OTP for phone verification on profile |
| `POST` | `/auth/verify-phone-otp` | Bearer | `{ phoneNumber, code }` -> `{ verified: true }` |
| `GET` | `/auth/sessions` | Bearer | Lists active sessions (`tokenPrefix`, `current`, `expiresAt`, `roles`) |
| `DELETE` | `/auth/sessions?includeCurrent=false` | Bearer | Revokes other active sessions/devices |
| `POST` | `/auth/logout` | Bearer | Invalidates current session token |
| `DELETE` | `/auth/account` | Bearer | Deactivates & anonymizes user data |
| `GET` | `/auth/me` | Bearer | Current authenticated `UserDto` |
| `GET` | `/auth/lookup?email=...` | Bearer | Find registered user summary by email (for messaging/team invites) |
| `GET` | `/auth/demo-personas` | Public | Returns test personas when enabled |

---

## 3. Current User Profiles & AI Recommendations (`/me`, `/providers`)

| Method | Endpoint | Auth | Notes |
| :--- | :--- | :--- | :--- |
| `GET` | `/me` | Bearer | Current user details |
| `PUT` | `/me/password` | Bearer | `{ oldPassword, newPassword }` |
| `GET` / `PUT` | `/me/provider-profile` | Bearer | Read/update freelancer headline, bio, hourlyRate, location, availability |
| `PUT` | `/me/provider-profile/skills` | Bearer | Update provider skills & proficiency levels |
| `GET` / `PUT` | `/me/seeker-profile` | Bearer | Read/update employer/client company headline, bio, location |
| `GET` | `/me/applications` | Bearer | Applications submitted by current provider |
| `GET` | `/me/recommended-listings?method=ai&k=10` | Bearer | AI-matched opportunities for logged-in provider |
| `GET` | `/providers` | Public | Browse providers (`q`, `skillId`, `locationId`, `availability`, `categoryFocus`, `page`, `size`, `sort`) |
| `GET` | `/providers/{id}` | Public | Provider profile details |
| `GET` | `/providers/{id}/reviews` | Public | Reviews for provider profile |
| `GET` | `/providers/{id}/rating-summary` | Public | `{ totalReviews, averageRating, distribution }` |
| `GET` | `/providers/user/{userId}/reviews` | Bearer | Two-way reviews received by any user ID (Seeker or Provider) |
| `GET` | `/providers/user/{userId}/rating-summary` | Bearer | Two-way rating summary for any user ID |

---

## 4. Marketplace Listings, Applications & Saved Alerts (`/listings`, `/applications`, `/saved-*`)

| Method | Endpoint | Auth | Notes |
| :--- | :--- | :--- | :--- |
| `GET` | `/listings` | Public | Search/filter marketplace listings (`q`, `category`, `locationId`, `page`, `size`) |
| `GET` | `/listings/{id}` | Public | Single listing detail |
| `GET` | `/listings/my` | Bearer | Listings owned by current seeker |
| `POST` | `/listings` | Bearer (`SEEKER`/`ADMIN`) | Create listing |
| `PUT` | `/listings/{id}` | Bearer | Edit listing details |
| `POST` | `/listings/{id}/publish` or `/reopen` | Bearer | Publish draft or reopen closed listing |
| `POST` | `/listings/{id}/close` | Bearer | Close active listing |
| `DELETE` | `/listings/{id}` | Bearer | Delete listing |
| `GET` | `/listings/{id}/candidates?method=ai&k=5` | Bearer | Explainable AI candidate ranking for listing |
| `POST` | `/listings/{id}/candidates/feedback` | Bearer | `{ providerProfileId, action, score, rank }` |
| `POST` | `/listings/{id}/applications` | Bearer (`PROVIDER`/`ADMIN`) | Submit proposal/application |
| `GET` | `/listings/{id}/applications` | Bearer | Employer view of applicants |
| `PATCH` | `/applications/{id}/status` | Bearer | Update application status (`SHORTLISTED`, `ACCEPTED`, `REJECTED`) |
| `DELETE` | `/applications/{id}` | Bearer | Withdraw application |
| `POST` / `GET` | `/listings/{id}/reviews` | Bearer / Public | Post review (requires completed contract/booking) or read listing reviews |
| `GET` / `POST` / `DELETE` | `/saved-listings` (`/{listingId}`) | Bearer | Bookmark/unbookmark listings |
| `GET` / `POST` / `DELETE` | `/saved-searches` (`/{id}`) | Bearer | Saved opportunity alerts |

---

## 5. Contracts, Escrow Milestones, Bookings & Two-Way Reviews (`/contracts`, `/bookings`)

| Method | Endpoint | Auth | Payload / Notes |
| :--- | :--- | :--- | :--- |
| `GET` | `/contracts` | Bearer | All contracts (with milestones including `autoReleaseAt`) |
| `POST` | `/contracts` | Bearer | `{ listingId, applicationId, providerUserId, title, terms, totalAmount, milestones }` |
| `POST` | `/contracts/milestones/{milestoneId}/fund` | Bearer | `{ paymentMethod, transactionRef }` |
| `POST` | `/contracts/milestones/{milestoneId}/deliver` | Bearer | `{ deliveryNotes }` -> starts 7-day auto-release countdown |
| `POST` | `/contracts/milestones/{milestoneId}/revision` | Bearer | `{ revisionReason }` |
| `POST` | `/contracts/milestones/{milestoneId}/release` | Bearer | Releases 90% net to provider + 10% fee; unlocks deliverable downloads |
| `POST` | `/contracts/{contractId}/dispute` | Bearer | `{ reason, details, evidenceFileUrls }` |
| `POST` | `/contracts/{contractId}/milestones/{milestoneId}/refund` | Bearer | Escrow refund workflow |
| `POST` | `/contracts/{contractId}/review` | Bearer | `{ rating: 1..5, comment }` — two-way Seeker ↔ Provider review after `COMPLETED` |
| `POST` / `GET` | `/bookings` | Bearer | Local on-demand service bookings |
| `PATCH` | `/bookings/{id}/status` | Bearer | Update local booking state |

---

## 6. Payments, Wallet, Withdrawals & Receipts (`/payments`, `/monetization`)

| Method | Endpoint | Auth | Notes |
| :--- | :--- | :--- | :--- |
| `GET` | `/payments/methods` | Public | All 14 Ethiopian payment rails with min/max ETB limits |
| `POST` | `/payments/chapa/initialize` | Bearer | `{ amount, purpose, paymentMethod, contractId, milestoneId }` -> `{ checkoutUrl, txRef }` |
| `GET` | `/payments/chapa/verify/{txRef}` | Bearer | Strict server-side payment verification |
| `POST` | `/payments/chapa/sandbox-confirm/{txRef}` | Bearer | Confirm sandbox checkout during test mode |
| `POST` | `/payments/chapa/sandbox-cancel/{txRef}` | Bearer | Cancel sandbox checkout |
| `GET` | `/payments/me` | Bearer | Payment transaction history |
| `GET` | `/payments/escrow/payouts/me` | Bearer | Settled provider milestone payouts |
| `GET` / `PUT` | `/payments/payout-settings` | Bearer | `{ payoutMethod, payoutAccount, payoutAccountName, bankName }` |
| `GET` | `/payments/wallet/summary` | Bearer | `{ totalNetEarnings, totalWithdrawn, availableBalance, currency, withdrawalsCount }` |
| `GET` | `/payments/withdrawals` | Bearer | List provider withdrawal requests |
| `POST` | `/payments/withdraw` | Bearer | `{ amount }` (min 10.00 ETB) -> executes Chapa transfer / sandbox payout |
| `GET` | `/payments/receipt/{ref}/pdf` | Bearer | Binary PDF 1.4 receipt (supports Ge'ez Unicode + Ethiopian Calendar `E.C.` dates) |
| `POST` | `/monetization/connects/topup` | Bearer | Top up Connects balance |
| `POST` | `/monetization/listings/{id}/feature` | Bearer | Initialize 14-day listing promotion (`promote/verify/{txRef}` to activate) |
| `POST` | `/monetization/pro/subscribe` | Bearer | EthioBridge Pro subscription |

---

## 7. Messaging, Translation, Notifications & Video Calls (`/messages`, `/notifications`, `/interviews`)

| Method | Endpoint | Auth | Payload / Notes |
| :--- | :--- | :--- | :--- |
| `GET` | `/messages/threads` | Bearer | List user conversation threads |
| `POST` | `/messages/threads` | Bearer | `{ recipientEmail \| recipientUserId, listingId, subject }` |
| `GET` | `/messages/threads/{id}` | Bearer | Messages in thread (marks read) |
| `POST` | `/messages/threads/{id}` | Bearer | `{ content }` -> sends & pushes live over `/ws/events` |
| `POST` | `/messages/threads/{id}/offer` | Bearer | Send structured escrow offer card inside chat |
| `GET` | `/messages/unread-count` | Bearer | `{ unreadCount }` |
| `POST` | `/messages/threads/{id}/call-signal` | Bearer | `{ signalType, roomUrl }` -> pushes incoming call ring |
| `POST` | `/messages/translate` | Bearer | `{ text, targetLang: "en"\|"am"\|"ti"\|"om" }` -> `{ translatedText, provider }` |
| `GET` | `/notifications` | Bearer | Notification inbox |
| `GET` | `/notifications/unread-count` | Bearer | `{ unreadCount }` |
| `PUT` | `/notifications/{id}/read` & `/mark-all-read` | Bearer | Mark notifications read |
| `POST` | `/notifications/register-device` | Bearer | `{ token, platform: "ANDROID"\|"IOS"\|"WEB", deviceName }` |
| `DELETE` | `/notifications/unregister-device?token=...` | Bearer | Remove push token on logout |
| `GET` | `/interviews/ice-config` | Bearer | Returns `{ iceServers, turnEnabled, signalingPath: "/ws/events" }` |
| `POST` / `GET` | `/interviews` | Bearer | Schedule or list video interviews |
| `PATCH` | `/interviews/{id}/status` | Bearer | Update interview status |

---

## 8. File Uploads, KYC, Team Seats & Compliance

| Method | Endpoint | Auth | Notes |
| :--- | :--- | :--- | :--- |
| `POST` | `/files/upload` | Bearer | Multipart `file` + `category` (`KYC` max 10 MB; `DELIVERABLE`/`GENERAL` max 100 MB) |
| `GET` | `/files/{filename}` | Bearer | Download file (`?download=true` for attachment) |
| `GET` | `/files/signed/{filename}?expires=...&sig=...` | Public | HMAC-verified signed file URL |
| `GET` | `/files/inspect/{filename}?entry=...` | Bearer | Escrow-safe deliverable preview (text, archive tree, binary info) |
| `POST` | `/cv/parse-file` & `/cv/parse-text` | Bearer | NLP CV extraction & multi-criteria candidate validation |
| `GET` | `/verification/status` | Bearer | Current Fayda/Kebele KYC verification status |
| `POST` | `/verification/send-otp` & `/verify-otp` | Bearer | Phone OTP verification for KYC |
| `POST` | `/verification/submit` | Bearer | Submit `idType`, `idNumber`, `phoneNumber`, `documentUrl`, `documentBackUrl`, `selfieUrl` |
| `GET` | `/team` | Bearer | Team members invited by logged-in employer |
| `GET` | `/team/memberships` | Bearer | Invitations received from other employer workspaces |
| `POST` | `/team/invite` | Bearer | `{ email, name, role: "ADMIN"\|"HIRING_MANAGER"\|"INTERVIEWER"\|"FINANCE_APPROVER" }` |
| `POST` | `/team/invitations/{id}/accept` | Bearer | Accept team seat invitation |
| `DELETE` | `/team/{id}` | Bearer | Revoke team member access |
| `POST` | `/reports` | Bearer | Submit trust & safety report |
| `GET` / `POST` | `/compliance/export`, `/compliance/consent` | Bearer | Personal data export & privacy consent |

---

## 9. WebSocket Protocol (`/ws/events`)

### Outbound Client Frames
- **Heartbeat:** `"PING"` (every 25 seconds)
- **WebRTC Signaling Relay:**
  ```json
  {
    "type": "WEBRTC_OFFER",
    "targetUserId": "uuid-of-peer",
    "payload": {
      "sdp": { "type": "offer", "sdp": "..." }
    }
  }
  ```
  Supported relay `type` values: `WEBRTC_OFFER`, `WEBRTC_ANSWER`, `WEBRTC_ICE`, `WEBRTC_JOIN`, `WEBRTC_HANGUP`, `CALL_SIGNAL`. The server injects `"fromUserId"` from the authenticated WebSocket session before forwarding to `targetUserId`.

### Inbound Server Envelopes
```json
{
  "type": "NOTIFICATION | CHAT_MESSAGE | CALL_SIGNAL | WEBRTC_OFFER | WEBRTC_ANSWER | WEBRTC_ICE | WEBRTC_HANGUP | CONNECTED | PONG",
  "timestamp": "2026-12-08T12:30:00Z",
  "payload": { ... }
}
```
