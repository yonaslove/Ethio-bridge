# EthioBridge Mobile (Native Android with Kotlin)

Native Android mobile application for **EthioBridge (ኢትዮ-ብሪጅ)** — Ethiopia's AI-powered unified employment, freelancing, and local-service marketplace. Built with **Kotlin**, **Jetpack Compose (Material 3)**, **Retrofit 2**, and **Coroutines / StateFlow**, sharing the same **Spring Boot 3.3**, **PostgreSQL 16**, **Keycloak 25**, and **FastAPI AI** backend as the web application, with full offline SQLite + demo-mode fallback.

---

## 1. Key Features

### A. Authentication & Social Sign-In
* **Email / Username Login & Registration:** Role-based onboarding (`SEEKER`, `PROVIDER`, `DUAL`) with client-side validation and structured backend HTTP error parsing (`Validation Error (400)`, `Authentication Error (401)`, `Duplicate Account (409)`, etc.).
* **Social Sign-In:** **Continue with Google** (native Android `AccountManager` Google account chooser) and **Continue with Facebook**, plus **Password visibility toggle**, **Remember me**, and **Forgot Password?** (`/api/v1/auth/forgot-password`).
* **Pre-Seeded Test Personas:** One-tap quick login for `seeker1`, `provider1`, `provider2`, `dualuser`, and `admin`.

### B. Multilingual Support (4 Languages)
Real-time language switcher (`LanguageToggleButton` + `LocaleManager`) supporting:
1. **English** (`values/strings.xml`)
2. **አማርኛ / Amharic** (`values-am/strings.xml`)
3. **Afaan Oromoo** (`values-om/strings.xml`)
4. **ትግርኛ / Tigrigna** (`values-ti/strings.xml`)

### C. 3 Marketplace Pillars & Explainable AI
1. **Formal Employment (`ListingType.JOB`)** — Full-time & contract corporate/tech roles.
2. **Freelance Projects (`ListingType.FREELANCE_PROJECT`)** — Milestone contracts with Telebirr, CBE Birr & Chapa escrow.
3. **Local Services (`ListingType.LOCAL_SERVICE_REQUEST`)** — Verified neighborhood trades (electricians, plumbers, solar technicians).
4. **AI Matching & Explainability** — Personalized *"For You (AI)"* feed and side-by-side factor attribution (`CandidatesScreen`).

### D. Profile Upload, Skills & Fayda Verification
* **Profile Photo Upload:** Pick an image from the phone gallery and upload via `POST /api/v1/files/upload` (`category=AVATAR`).
* **Profile Editing:** Update headline, bio, and portfolio URL via `PUT /api/v1/me/provider-profile`.
* **Skills & Fayda ID Verification:** Manage skill proficiency (`BEGINNER` to `EXPERT`) and submit Fayda National ID verification (`POST /api/v1/verification/submit`).

### E. Admin Governance Console & Navigation Drawer
* **Top-Left Menu Drawer (`≡`):** Quick access to **System Administration**, **Marketplace Discovery**, and **Account & Trust**.
* **Admin Governance Console (`AdminScreen`):** Accessible to `ADMIN` users with 7 management tabs:
  * **Financial & Monetization** (Total revenue, 10% escrow commissions, Connects sales, featured fees, Pro subscriptions)
  * **User Accounts** (Activate / Suspend users)
  * **ID Verifications** (Approve / Reject Fayda ID queue)
  * **Trust & Reports** (Resolve / Dismiss moderation reports)
  * **Escrow Disputes** (Mediate & resolve contract disputes)
  * **Taxonomy** (Platform skills & categories)
  * **Audit Stream** (Administrative action logs)

---

## 2. Backend, Database & Offline Architecture

* **Shared WebProject Backend:** Connects to the live deployed `Ethio-bridge` Spring Boot API (`https://ethiobridge-backend-rack.onrender.com/api/v1/`) and AI Service (`https://ethio-bridge-o152.onrender.com/ai/v1/`) backed by **PostgreSQL 16**, **Keycloak 25**, and **FastAPI AI**.
* **Works Anywhere:** Both the **Android Emulator** and **any physical Android phone** connect directly to the live Render backend over HTTPS (no local PC server or same-Wi-Fi setup required).
* **Offline-First Resilience:**
  * Local SQLite cache (`EthioBridgeSqlDatabase.kt` / `ethiobridge_mobile.db`) stores listings, contracts, milestones, and applications.
  * `AuthRepository` and `ListingRepository` automatically fall back to demo data if the backend server is unreachable.
* **Token Storage:** `EncryptedSharedPreferences` with fallback to private `SharedPreferences`.

---

## 3. Project Structure

```text
mobileApp/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties                             # Uses JBR 21 (org.gradle.java.home)
├── gradle/wrapper/gradle-wrapper.properties      # Gradle 8.6
├── README.md
└── app/
    ├── build.gradle.kts                          # Compose, Retrofit, Security-Crypto, BASE_URL
    └── src/main/
        ├── AndroidManifest.xml
        ├── kotlin/et/ethiobridge/app/
        │   ├── EthioBridgeApp.kt
        │   ├── data/
        │   │   ├── api/                          # ApiService, AuthInterceptor, RetrofitClient
        │   │   ├── local/                        # EthioBridgeSqlDatabase, MySqlConfig
        │   │   ├── model/                        # User, Listing, CandidateMatch, Application, Contract
        │   │   └── repository/                   # AuthRepository, ListingRepository
        │   ├── ui/
        │   │   ├── MainActivity.kt               # Splash, TopAppBar, Drawer, Auth Guard, BottomNav
        │   │   ├── theme/                        # Dahlia Color Palette, Typography, Theme
        │   │   ├── components/                   # EthioBridgeLogo, LanguageToggleButton, BottomNavBar, ListingCard, FactorBreakdownBar
        │   │   ├── navigation/                   # Screen, NavGraph
        │   │   └── screens/
        │   │       ├── admin/                    # AdminScreen, AdminViewModel
        │   │       ├── applications/             # ApplicationsScreen, ApplicationsViewModel
        │   │       ├── auth/                     # LoginScreen, RegisterScreen, AuthViewModel
        │   │       ├── browse/                   # BrowseScreen, BrowseViewModel
        │   │       ├── candidates/               # CandidatesScreen, CandidatesViewModel
        │   │       ├── contracts/                # ContractsScreen, ContractsViewModel
        │   │       ├── home/                     # HomeScreen, HomeViewModel
        │   │       ├── listings/                 # ListingDetail*, CreateListing*
        │   │       ├── messages/                 # MessagesScreen, MessagesViewModel
        │   │       ├── profile/                  # ProfileScreen (photo + profile upload), SkillsManagementScreen
        │   │       └── verification/             # FaydaVerificationScreen
        │   └── util/
        │       ├── Formatters.kt                 # ETB currency & Ethiopian phone formatting
        │       └── LocaleManager.kt              # 4-language runtime switcher (en, am, om, ti)
        └── res/
            ├── values/strings.xml                # English
            ├── values-am/strings.xml             # Amharic (አማርኛ)
            ├── values-om/strings.xml             # Afaan Oromoo
            └── values-ti/strings.xml             # Tigrigna (ትግርኛ)
```

---

## 4. Pre-Seeded Test Personas

| Persona ID | Full Name | Role | Scenario |
| :--- | :--- | :--- | :--- |
| `seeker1` | Sara Bekele | `SEEKER` | Hiring talent, AI candidate explanations |
| `provider1` | Dawit Tadesse | `PROVIDER` | Senior Backend Engineer (Java / Spring Boot) |
| `provider2` | Bethlehem Haile | `PROVIDER` | Full-Stack Provider (Angular / TypeScript) |
| `dualuser` | Abebe Kebede | `DUAL` | Client & Licensed Electrician |
| `admin` | System Administrator | `ADMIN` | Governance Console, ID approvals, disputes & revenue |

---

## 5. How to Build, Run & Share

### Run in Android Studio
1. Open `d:\interensehipProject\mobileApp` in **Android Studio**.
2. Ensure **Gradle JDK** is set to **JBR 21** (`File → Settings → Build, Execution, Deployment → Build Tools → Gradle`).
3. Click **File → Sync Project with Gradle Files**.
4. Select an **Emulator** or a **USB-connected Android phone** (with USB Debugging enabled) and click **▶ Play** (`Shift + F10`).

### Build & Share APK for Any Phone
1. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
2. Locate the generated APK at:
   `app/build/outputs/apk/debug/app-debug.apk`
3. Send `app-debug.apk` via Telegram, WhatsApp, or Email and install it on any Android device (Android 8.0 / API 26+).
