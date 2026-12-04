# EthioBridge Mobile (Native Android with Kotlin)

Native Android mobile application for **EthioBridge (ኢትዮ-ብሪጅ)** — an AI-powered unified employment, freelancing, and local-service marketplace for Ethiopia. Built using **Kotlin 1.9.23**, **Jetpack Compose (Material 3)**, **Retrofit 2**, and **Coroutines / StateFlow**, directly connected to the Spring Boot 3.3 REST API and FastAPI AI service.

---

## 1. WebProject Analysis & Architecture Alignment

### A. Core Backend & AI Stack
* **Spring Boot REST API:** `http://10.0.2.2:8080/api/v1/` (from Android Emulator)
* **FastAPI AI Matching Engine:** `http://10.0.2.2:8000/ai/v1/` (Sublinear TF-IDF + Sentence-BERT multilingual matching)
* **MySQL Database Integration:** `jdbc:mysql://10.0.2.2:3306/ethiobridge` (`root` / `MyPassword123`)
* **Local Mobile SQL Engine:** Native SQLite relational database mirroring the MySQL schema for instant offline browsing
* **Token Persistence:** Encrypted SharedPreferences with fallback to private SharedPreferences

### B. The 3 Marketplace Pillars (Kotlin Implementation)
1. **Formal Employment (`ListingType.JOB`):** Full-time careers, software development roles, and corporate vacancies.
2. **Freelance Projects (`ListingType.FREELANCE_PROJECT`):** Milestone-based digital gigs with Telebirr/Chapa escrow.
3. **Local Services (`ListingType.LOCAL_SERVICE_REQUEST`):** Neighborhood trades (electricians, plumbers, repair technicians) filtered by location.

### C. Curated Dahlia Color System (`ui.theme.Color.kt`)
* `AlabasterBackground` (`#F2F1EF`) — Clean Alabaster / Canvas
* `WarmTaupe` (`#B1A6A4`) — Borders & Dividers
* `SlateSteelBlue` (`#697184`) — Secondary Structural Typography
* `MistyRose` (`#D8CFD0`) — Card Accents & Soft Surfaces
* `DeepCharcoal` (`#413F3D`) — High-Contrast Dark Text
* `JewelCyan` (`#1CB8CD`) — Vibrant Jewel Cyan / Primary & AI Highlights
* `PillarEmploymentColor` (`#1CB8CD`) — Formal Jobs Accent
* `PillarFreelanceColor` (`#8B5CF6`) — Freelance Gigs Accent
* `PillarLocalTradesColor` (`#F59E0B`) — Local Trades Accent

---

## 2. Kotlin Android Project Architecture

```
mobileApp/
├── build.gradle.kts                        # Root project build configuration
├── settings.gradle.kts                     # Module inclusion (:app) & repo configuration
├── gradle.properties                       # JVM memory and AndroidX flags
├── README.md                               # Project documentation
│
└── app/
    ├── build.gradle.kts                    # App module dependencies (Jetpack Compose, Retrofit, Security-Crypto)
    ├── proguard-rules.pro                  # Serialization & model obfuscation rules
    └── src/
        └── main/
            ├── AndroidManifest.xml         # Internet permission & MainActivity definition
            ├── kotlin/et/ethiobridge/app/
            │   ├── EthioBridgeApp.kt       # Application class singleton
            │   │
            │   ├── data/
            │   │   ├── api/
            │   │   │   ├── ApiService.kt        # Retrofit endpoints (Listings, AI, Auth, Escrow, Messages, Skills)
            │   │   │   ├── AuthInterceptor.kt   # Dynamic Bearer JWT header injection
            │   │   │   └── RetrofitClient.kt    # OkHttpClient + Gson singleton
            │   │   │
            │   │   ├── local/
            │   │   │   ├── EthioBridgeSqlDatabase.kt # Mobile SQL relational database (SQLite/MySQL schema)
            │   │   │   └── MySqlConfig.kt       # MySQL settings & offline SQL manager
            │   │   │
            │   │   ├── model/
            │   │   │   ├── User.kt              # User, AuthResponse, LoginRequest, RegisterRequest, ProviderProfile
            │   │   │   ├── Listing.kt           # Listing, ListingType, PagedResponse
            │   │   │   ├── CandidateMatch.kt    # Factor, Explanation, CandidateMatchResult, MatchRunResponse
            │   │   │   ├── Application.kt       # Application, ApplyRequest
            │   │   │   └── Contract.kt          # Contract, Milestone (Escrow lifecycle)
            │   │   │
            │   │   └── repository/
            │   │       ├── AuthRepository.kt    # JWT session, secure token storage & test personas
            │   │       └── ListingRepository.kt # Listings, candidate matches & recommendations
            │   │
            │   ├── ui/
            │   │   ├── MainActivity.kt          # Auth guard, Bottom Navigation & NavHost
            │   │   │
            │   │   ├── theme/
            │   │   │   ├── Color.kt             # Dahlia Palette definitions
            │   │   │   ├── Type.kt              # Typography hierarchy
            │   │   │   └── Theme.kt             # Material 3 EthioBridgeTheme
            │   │   │
            │   │   ├── components/
            │   │   │   ├── BottomNavBar.kt      # Material 3 bottom navigation bar
            │   │   │   ├── FactorBreakdownBar.kt # AI Explainability factor attribution cards
            │   │   │   └── ListingCard.kt       # 3-Pillar listing cards with status tags
            │   │   │
            │   │   ├── navigation/
            │   │   │   ├── Screen.kt            # Sealed routes definition
            │   │   │   └── NavGraph.kt          # Complete 12-route navigation graph wiring
            │   │   │
            │   │   └── screens/
            │   │       ├── auth/
            │   │       │   ├── LoginScreen.kt        # Pre-seeded test personas quick login
            │   │       │   ├── RegisterScreen.kt     # Full registration with role selector
            │   │       │   └── AuthViewModel.kt      # StateFlow auth management
            │   │       ├── home/
            │   │       │   ├── HomeScreen.kt         # Feed, pillar filter chips, AI 'For You' tab
            │   │       │   └── HomeViewModel.kt      # Feed + AI recommendation states
            │   │       ├── browse/
            │   │       │   ├── BrowseScreen.kt       # Search query, 3-pillar filter, remote toggle
            │   │       │   └── BrowseViewModel.kt
            │   │       ├── listings/
            │   │       │   ├── ListingDetailScreen.kt # Details, budget, proposal application dialog
            │   │       │   ├── ListingDetailViewModel.kt
            │   │       │   ├── CreateListingScreen.kt # Multi-pillar wizard with skills tagging
            │   │       │   └── CreateListingViewModel.kt
            │   │       ├── candidates/
            │   │       │   ├── CandidatesScreen.kt    # AI vs Keyword side-by-side & explanations
            │   │       │   └── CandidatesViewModel.kt # AI ranking with factor breakdown
            │   │       ├── applications/
            │   │       │   ├── ApplicationsScreen.kt  # Proposal tracker & withdraw action
            │   │       │   └── ApplicationsViewModel.kt
            │   │       ├── contracts/
            │   │       │   ├── ContractsScreen.kt     # Escrow milestones & Telebirr/Chapa checkout
            │   │       │   └── ContractsViewModel.kt  # Fund, deliver, release & dispute actions
            │   │       ├── messages/
            │   │       │   ├── MessagesScreen.kt      # Conversation list & interactive chat view
            │   │       │   └── MessagesViewModel.kt   # Thread StateFlow & message sending
            │   │       ├── profile/
            │   │       │   ├── ProfileScreen.kt       # User profile, connects balance, trust score
            │   │       │   └── SkillsManagementScreen.kt # Proficiency tagging (Beginner to Expert)
            │   │       └── verification/
            │   │           └── FaydaVerificationScreen.kt # National ID (Fayda FAN) submission
            │   │
            │   └── util/
            │       └── Formatters.kt            # ETB currency & Ethiopian phone validation
            │
            └── res/
                ├── values/
                │   ├── strings.xml              # English localization
                │   ├── colors.xml               # Dahlia color definitions
                │   └── themes.xml               # NoActionBar system theme
                └── values-am/
                    └── strings.xml              # Amharic (አማርኛ) localization
```

---

## 3. Pre-Seeded Test Personas

The Kotlin repository includes the exact test personas from the web project for fast role validation:

| Persona ID | Full Name | Primary Role | Testing Scenario |
| :--- | :--- | :--- | :--- |
| `seeker1` | Sara Bekele | `SEEKER` | Client hiring developers, viewing AI candidate factor attribution |
| `provider1` | Dawit Tadesse | `PROVIDER` | Senior Backend Engineer (Java / Spring Boot) |
| `provider2` | Bethlehem Haile | `PROVIDER` | Full-Stack Provider (Angular / TypeScript) |
| `dualuser` | Abebe Kebede | `DUAL` | Client & Licensed Electrician in Addis Ababa |
| `admin` | Administrator | `ADMIN` | National verification moderation & skill taxonomy |

---

## 4. How to Open and Run in Android Studio

1. Open **Android Studio** (Hedgehog, Iguana, Jellyfish, or newer).
2. Select **Open** and choose the folder: `d:\interensehipProject\mobileApp`.
3. Android Studio will automatically configure the project and download the Gradle wrapper.
4. Ensure JDK 17 is selected in **Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK**.
5. Start your Android Emulator (e.g. Pixel 8 API 34).
6. Click **Run 'app'** (`Shift + F10`).
