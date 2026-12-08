# EthioBridge Mobile App — Complete Build & Integration Guide

This guide covers everything needed to build, connect, test, and ship the **EthioBridge Mobile App** using the live shared Spring Boot backend.

---

## 1. Choosing Your Mobile Approach

### Option A — Native Cross-Platform (**Flutter** Recommended)
- Single Dart codebase for **Android & iOS** with crisp Ethiopian Ge'ez (`አማርኛ` / `ትግርኛ`) font rendering, native camera/microphone access for Fayda/Kebele KYC & WebRTC video calls, and native background Firebase Push (`firebase_messaging`).

### Option B — Fast Hybrid Wrapper (**Capacitor on Existing Angular App**)
- Wraps `frontend/dist/ethiobridge-frontend` directly into an Android `.apk`/`.aab` in minutes. Best for rapid demos; Flutter is recommended for full native Play Store polish.

---

## 2. Backend Environments & Base URLs

| Environment | REST Base URL | WebSocket URL |
| :--- | :--- | :--- |
| **Production (Render)** | `https://ethiobridge-backend-rack.onrender.com/api/v1` | `wss://ethiobridge-backend-rack.onrender.com/ws/events` |
| **AI Service (Render)** | `https://ethio-bridge-o152.onrender.com/ai/v1` | — |
| **Android Emulator (Local)** | `http://10.0.2.2:8080/api/v1` | `ws://10.0.2.2:8080/ws/events` |
| **iOS Simulator (Local)** | `http://localhost:8080/api/v1` | `ws://localhost:8080/ws/events` |
| **Physical Phone on Wi-Fi** | `http://<YOUR_PC_LAN_IP>:8080/api/v1` | `ws://<YOUR_PC_LAN_IP>:8080/ws/events` |

> **Render Free-Tier Cold Start Note:** Set HTTP connect/receive timeouts in your mobile HTTP client to **45 seconds** on auth calls and optionally fire a background `GET /api/v1/health` ping as soon as the splash screen opens so the server wakes up before the user taps Sign In.

---

## 3. Flutter Project Setup (Step-by-Step)

### 3.1 Create & Configure Project
```bash
flutter create ethiobridge_mobile
cd ethiobridge_mobile
```

Add core packages in `pubspec.yaml`:
```yaml
dependencies:
  flutter:
    sdk: flutter
  dio: ^5.7.0                   # HTTP client + Bearer & refresh-token interceptors
  flutter_secure_storage: ^9.2.2 # Encrypted storage for access/refresh tokens
  web_socket_channel: ^3.0.1    # Native /ws/events real-time notifications & chat
  firebase_core: ^3.6.0         # Firebase setup
  firebase_messaging: ^15.1.3   # FCM push notifications (Android/iOS)
  webview_flutter: ^4.10.0      # Chapa / Telebirr checkout & PDF preview
  image_picker: ^1.1.2          # Camera/Gallery upload for KYC & deliverables
  file_picker: ^8.1.2           # PDF, ZIP, audio deliverables upload
  flutter_webrtc: ^0.12.0       # Peer-to-peer live video interviews
  url_launcher: ^6.3.1          # External MiroTalk / dialer / PDF viewer fallback
  flutter_map: ^7.0.2           # OpenStreetMap / Leaflet-compatible Ethiopian map
  latlong2: ^0.9.1
```

### 3.2 Recommended Folder Structure
```text
lib/
├── main.dart
├── core/
│   ├── config/env.dart               # Base API & WS URLs
│   ├── network/api_client.dart       # Dio + Auth header + /auth/refresh rotation
│   ├── network/realtime_socket.dart  # /ws/events WebSocket + heartbeat + auto-reconnect
│   ├── storage/token_storage.dart    # flutter_secure_storage wrapper
│   └── i18n/app_translations.dart    # en, am, ti, om localization helper
├── features/
│   ├── auth/                         # Password login, Phone SMS OTP login, Register
│   ├── marketplace/                  # Browse & Search, Recommended Jobs, Saved Alerts
│   ├── listing_detail/               # Details, Apply, Reviews, Map location
│   ├── contracts/                    # Escrow milestones, Fund via Chapa, Deliverables
│   ├── wallet/                       # Payout setup, Withdraw ETB, PDF Receipts
│   ├── messages/                     # Chat threads, 🌐 Translate bubble, Video Call
│   ├── verification/                 # Front/Back Fayda & Kebele KYC + Phone OTP
│   └── profile/                      # Provider/Seeker Profile, Team Seats, Sessions
```

---

## 4. Authentication, SMS OTP Login & Token Refresh

Every protected request requires the HTTP header:
```http
Authorization: Bearer <token>
```

### 4.1 Auth Flows
1. **Standard Email/Username + Password Login:**
   - `POST /api/v1/auth/login` with `{ "emailOrUsername": "...", "password": "..." }`
   - Saves `token` (24h TTL), `refreshToken` (7d TTL), `user`, and `roles`.
2. **Passwordless Phone SMS OTP Login (Ethio Telecom `09...` / Safaricom `07...`):**
   - Step 1: `POST /api/v1/auth/send-login-otp` with `{ "phoneNumber": "0911223344" }`
   - Step 2: `POST /api/v1/auth/login-phone-otp` with `{ "phoneNumber": "0911223344", "code": "123456" }`
3. **Registration:**
   - `POST /api/v1/auth/register` with `fullName`, `email`, `password` (min 8 chars, upper+lower+number), `role` (`SEEKER`, `PROVIDER`, or `DUAL`), `phoneNumber`, `locationId`/`customLocation`.
4. **Automatic Token Rotation (`401 Unauthorized` Interceptor):**
   - When an endpoint returns `401`, pause concurrent requests, call `POST /api/v1/auth/refresh` with `{ "refreshToken": "..." }`, store the new `token` + `refreshToken`, and retry the failed request once. If `/auth/refresh` fails, clear storage and navigate to Login.
5. **Security Sessions:**
   - List active sessions: `GET /api/v1/auth/sessions`
   - Sign out other devices: `DELETE /api/v1/auth/sessions?includeCurrent=false`

### 4.2 Example `Dio` Auth Interceptor (Dart)
```dart
class AuthInterceptor extends Interceptor {
  final TokenStorage storage;
  final Dio dio;
  AuthInterceptor(this.storage, this.dio);

  @override
  void onRequest(RequestOptions options, RequestInterceptorHandler handler) async {
    final token = await storage.getAccessToken();
    if (token != null && token.isNotEmpty) {
      options.headers['Authorization'] = 'Bearer $token';
    }
    handler.next(options);
  }

  @override
  void onError(DioException err, ErrorInterceptorHandler handler) async {
    if (err.response?.statusCode == 401 && !err.requestOptions.path.contains('/auth/')) {
      final refresh = await storage.getRefreshToken();
      if (refresh != null) {
        try {
          final res = await dio.post('/auth/refresh', data: {'refreshToken': refresh});
          await storage.saveTokens(res.data['token'], res.data['refreshToken']);
          err.requestOptions.headers['Authorization'] = 'Bearer ${res.data['token']}';
          final cloned = await dio.fetch(err.requestOptions);
          return handler.resolve(cloned);
        } catch (_) {
          await storage.clear();
        }
      }
    }
    handler.next(err);
  }
}
```

---

## 5. Real-Time WebSockets & Push Notifications (FCM HTTP v1)

### 5.1 Connecting to WebSockets (`/ws/events`)
Connect immediately after login:
```text
wss://ethiobridge-backend-rack.onrender.com/ws/events?token=<ACCESS_TOKEN>
```
- Send `"PING"` every **25 seconds**; server responds `{"type":"PONG",...}`.
- Server pushes live JSON frames:
  - `CONNECTED`
  - `NOTIFICATION` (escrow events, verification, interviews, team invites)
  - `CHAT_MESSAGE` (live messages — append cleanly by deduplicating `id`)
  - `CALL_SIGNAL` (`CALL_RINGING`, `CALL_ACCEPTED`, `CALL_DECLINED`, `CALL_ENDED`)
  - `WEBRTC_OFFER`, `WEBRTC_ANSWER`, `WEBRTC_ICE`, `WEBRTC_HANGUP`

### 5.2 Registering Mobile Device for Background Push (FCM)
1. Configure Android (`google-services.json`) & iOS (`GoogleService-Info.plist`) in Firebase Console.
2. On Render backend, configure `APP_FCM_PROJECT_ID` and `APP_FCM_SERVICE_ACCOUNT_JSON` (Service Account JSON string for **FCM HTTP v1**).
3. On mobile app startup after login:
   ```dart
   final fcmToken = await FirebaseMessaging.instance.getToken();
   await api.post('/notifications/register-device', data: {
     'token': fcmToken,
     'platform': Platform.isAndroid ? 'ANDROID' : 'IOS',
     'deviceName': deviceModelName,
   });
   ```
4. On logout, call `DELETE /api/v1/notifications/unregister-device?token=<fcmToken>` before `POST /api/v1/auth/logout`.

---

## 6. Payments, Escrow Deliverables, Wallet Withdrawals & PDF Receipts

### 6.1 Ethiopian Payment Checkout Flow (Telebirr, CBEBirr, AwashBirr, M-Pesa, Cards, Chapa)
1. Fetch active rails & ETB limits: `GET /api/v1/payments/methods`
2. Initialize payment:
   - `POST /api/v1/payments/chapa/initialize` with `amount`, `purpose` (`ESCROW_MILESTONE`, `CONNECTS_TOPUP`, `PRO_SUBSCRIPTION`, `LISTING_PROMOTION`), `paymentMethod`, and `contractId` / `milestoneId`.
3. Backend returns `checkoutUrl` and `txRef`:
   - Open `checkoutUrl` inside an in-app **WebView** (intercepting your return/callback URL, OR if `checkoutUrl` contains `/sandbox-checkout/` during sandbox testing, render your native confirm screen calling `POST /api/v1/payments/chapa/sandbox-confirm/{txRef}`).
4. Verify completion before updating UI:
   - Call `GET /api/v1/payments/chapa/verify/{txRef}`
   - For escrow milestones, call `POST /api/v1/contracts/milestones/{milestoneId}/fund` with `{ "paymentMethod": "...", "transactionRef": txRef }`.

### 6.2 Escrow-Protected Deliverables
- **Uploading work (`PROVIDER`):**
  1. `POST /api/v1/files/upload` (`multipart/form-data`: `file` + `category=DELIVERABLE`, max **100 MB**).
  2. Call `POST /api/v1/contracts/milestones/{milestoneId}/deliver` with notes + uploaded URL/filename.
  3. Starts the **7-day auto-release window** (`autoReleaseAt` field on milestone).
- **Inspecting before paying (`SEEKER`):**
  - Call `GET /api/v1/files/inspect/{filename}` for safe preview metadata (text preview, archive tree, binary info) **without unlocking raw download** until `POST /api/v1/contracts/milestones/{milestoneId}/release` settles the milestone (10% fee, 90% net to provider).

### 6.3 Provider Wallet, Withdrawals & Ge'ez PDF Receipts
- Fetch balance summary: `GET /api/v1/payments/wallet/summary` -> `{ totalNetEarnings, totalWithdrawn, availableBalance, currency: "ETB" }`
- Save Telebirr / CBE Birr / Bank account: `PUT /api/v1/payments/payout-settings`
- Withdraw ETB (minimum **10.00 ETB**): `POST /api/v1/payments/withdraw` with `{ "amount": 500 }`
- Download Unicode Amharic/Tigrigna + Ethiopian Calendar (`E.C.`) PDF receipt: `GET /api/v1/payments/receipt/{ref}/pdf` (pass Bearer header and save/open binary `application/pdf` bytes).

---

## 7. File Uploads, KYC Camera Capture & Security Rules

- **Endpoint:** `POST /api/v1/files/upload` (`multipart/form-data`: `file`, `category`)
- **Size Limits:**
  - `category=KYC`: max **10 MB** (only `JPG`, `PNG`, `WEBP`, `PDF`, `DOCX` — validated by binary magic bytes on the backend!).
  - `category=DELIVERABLE`, `ATTACHMENT`, `GENERAL`: max **100 MB** (HTML/JS & disguised `<script>`/`<svg onload>` uploads and >5,000-entry ZIP bombs are rejected automatically).
- **KYC Verification Flow:**
  1. Capture **Front ID** + **Back ID** (`FAYDA` or `KEBELE`) + optional selfie with phone camera.
  2. Upload each file with `category=KYC` -> get `fileUrl`.
  3. Submit `POST /api/v1/verification/submit` with `idType`, `idNumber`, `phoneNumber`, `documentUrl`, `documentBackUrl`, `selfieUrl`, `documentName`, `documentFileName`.
- **Rate Limits to Handle Gracefully (`HTTP 429`):**
  - `/auth/login`: 25/min, `/auth/forgot-password` & `/send-phone-otp`: 8/min, `/files/upload`: 40/min. Read `Retry-After` header and show a friendly wait message.

---

## 8. Video Interviews (Native WebRTC + MiroTalk Fallback)

1. Request Android/iOS runtime permissions (`CAMERA`, `RECORD_AUDIO`).
2. Fetch STUN/TURN servers: `GET /api/v1/interviews/ice-config`
3. Create `RTCPeerConnection` using returned `iceServers`.
4. Exchange SDP & ICE candidates directly over `/ws/events` using `targetUserId`:
   ```json
   {
     "type": "WEBRTC_OFFER",
     "targetUserId": "<partner-uuid>",
     "payload": { "sdp": { "type": "offer", "sdp": "..." } }
   }
   ```
   Wait for `WEBRTC_ANSWER` and exchange `WEBRTC_ICE` candidates. Always offer an option to open `meetingLink` externally as fallback if a peer is on an old client.

---

## 9. Multilingual UI (`en`, `am`, `ti`, `om`) & Chat Translation

- Mirror the web app's four languages using an `AppLang` enum:
  - `en` (English)
  - `am` (አማርኛ)
  - `ti` (ትግርኛ)
  - `om` (Afaan Oromoo)
- Make sure your mobile theme bundles a clean **Ethiopic font** (`NotoSansEthiopic`) so Amharic and Tigrigna render identically across older Android devices.
- For user-typed chat messages in another language, add a **"Translate"** action on each message bubble calling `POST /api/v1/messages/translate` with `{ "text": message.content, "targetLang": currentAppLang }`.

---

## 10. Alternative Quick Android Build via Capacitor (Using Existing Angular Code)

If you want to generate an installable Android APK directly from the existing Angular UI:
```bash
cd frontend
npm run build -- --configuration production
npm install @capacitor/core @capacitor/cli @capacitor/android
npx cap init EthioBridge com.ethiobridge.app --web-dir=dist/ethiobridge-frontend/browser
npx cap add android
npx cap sync android
npx cap open android
```
> Inside `android/app/src/main/AndroidManifest.xml`, ensure permissions are declared for `INTERNET`, `CAMERA`, `RECORD_AUDIO`, `MODIFY_AUDIO_SETTINGS`, `ACCESS_FINE_LOCATION`, and `POST_NOTIFICATIONS`.

---

## 11. Build & Release Checklist (Flutter / Android)

- [ ] Point `prod` config to `https://ethiobridge-backend-rack.onrender.com/api/v1` and `wss://.../ws/events`
- [ ] Add Android permissions (`INTERNET`, `CAMERA`, `RECORD_AUDIO`, `ACCESS_FINE_LOCATION`, `POST_NOTIFICATIONS`) in `AndroidManifest.xml`
- [ ] Add `NSCameraUsageDescription`, `NSMicrophoneUsageDescription`, `NSPhotoLibraryUsageDescription` in iOS `Info.plist`
- [ ] Configure Firebase `google-services.json` and test background notification tap routing
- [ ] Generate Android release keystore (`keytool -genkey ...`) and build App Bundle:
  ```bash
  flutter build appbundle --release
  # or APK for direct testing:
  flutter build apk --release
  ```
- [ ] Smoke-test full end-to-end flows against shared DB (Login via Password & Phone OTP, Browse & Apply, Chat + 🌐 Translate, Chapa Sandbox Escrow Checkout, Deliverable Preview vs Lock, Wallet Withdrawal + PDF Receipt).
