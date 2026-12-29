# QuantumFind

**An AI-assisted, privacy-first Lost & Found platform built for campuses and designed to scale globally.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Stage](https://img.shields.io/badge/Release-v1.5%20%2F%20OB--0-0F766E?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)

Losing a phone, wallet, ID card, or notebook is stressful, and traditional noticeboards or noisy group chats rarely get items back quickly. **QuantumFind** replaces scattered lost-and-found messages with structured intake, smart alert scoping, and blind ownership verification so people can recover their belongings faster with less anxiety and fewer false claims.

---

## The SWVSM Campus Vision

QuantumFind starts at the **Shree Warana Vibhag Shikshan Mandal (SWVSM)** educational campus in Warananagar, Kolhapur, with the goal of onboarding students, faculty, teaching and non-teaching staff, workers, HODs, Deans, Principals, the CEO, and the Chairman into a single verified recovery network.

Built as a solo first-year B.Tech CSE project at **TKIET Warananagar**, the development target is a pilot-ready beta by the end of **Semester 4**—starting with a focused 30-day controlled pilot in a single department or hostel block before expanding across the full campus. Long term, the architecture is designed for any educational institute, hospital, office complex, or public venue worldwide.

---

## Core Features

### Implemented / Active in OB-0 (v1.5)
* **AI Guided Intake (`AiIntakeService.kt`, `AiIntakeCard.kt`):** Users who just lost an item can describe it in plain, hurried language (for example, *"Lost my black leather wallet with a torn corner near the canteen"*). Powered by **Firebase AI Logic** with **App Check** attestation, the intake assistant extracts structured fields and fills out the report form automatically.
* **Smart Alert Scoping:**
    * *Known Area:* Users select a campus zone and an estimated radius to notify only people near where the item was last seen.
    * *Unknown Location:* If the user cannot recall where the item went missing, the report escalates to a campus-wide alert.
* **Urgency Classification:** Distinguishes **High Priority** items (phones, wallets, IDs, keys) from **Standard** items (bottles, notebooks, lab gear) to help prevent notification fatigue.
* **Blind Claim-Verification (`BlindClaimModal.kt`):** Reporters save a private **Hidden Verification Detail** that is never displayed on the public feed. Anyone claiming to have found an item submits identifying details through a verification modal for owner review.
* **Clean Local Alpha Persistence:** Uses Android's **Room** database (`QuantumFindDatabase.kt`) to store reports locally while keeping the build self-contained for early UI and workflow testing.
* **Campus-Ready Taxonomy & Zones:** Designed around detailed item identification—14 identifiable categories (Phones & Tablets, Laptops & Chargers, Earbuds & Audio, Wallets & Cash, ID Cards & Documents, Keys & Keychains, Water Bottles & Tiffins, Bags & Backpacks, Calculators & Lab Gear, Books & Notebooks, Watches & Eyewear, Clothing & Footwear, Helmets & Cycles, Other), searchable custom color entry, and **14 SWVSM campus zones**:
    * Mechanical • Chemical • Civil • Electrical and Electronics
    * CSE Wing A • CSE Wing B • MCA • MBA
    * Pharmacy • Biotechnology • Ideas Lab
    * College Canteen • TKIET Library • YC Library

### Design & Security Principles
* **Zero Raw ID Storage:** Global deployment targets verified-only alerting using official identity resources (Aadhaar, PAN, Driving License, or Passport). Rather than storing raw ID numbers or document photos in QuantumFind's database, the production design uses official verification gateways (such as DigiLocker or authorized KYC APIs) so the backend stores only a verification flag and hashed token.
* **Two-Tier Campus Verification:** Planned beta rollout separates institutional verification (free Tier 1 via campus IDs/rosters for SWVSM) from sandboxed government-ID KYC (Tier 2) to demonstrate global scalability safely.

---

## Tech Stack

| Layer | Technology | Role in QuantumFind |
| :--- | :--- | :--- |
| **Language & UI** | Kotlin, Jetpack Compose | Native Android interface across Feed, Report Lost, and Alerts |
| **AI Integration** | Firebase AI Logic + App Check | Server-backed Gemini intake parsing without client-side API keys |
| **Local Storage** | Room (SQLite) | On-device persistence for the OB-0 Alpha build |
| **Map Layer** | OpenStreetMap (`osmdroid`) | API-key-free interactive campus radar map (targeted for Alpha rollout) |
| **Typography & Theme** | Inter, Space Grotesk, JetBrains Mono | Custom calm navy/teal/white visual system (`NeoBrutalistComponents.kt`) |
| **Build System** | Gradle (Kotlin DSL) + KSP | Dependency management and annotation processing |

### Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt
├── ai/
│   ├── AiIntakeService.kt          # Natural-language report parsing via Firebase AI Logic
│   └── AppCheckHelper.kt           # Firebase App Check initialization
├── data/
│   ├── Entities.kt                 # Room database entities
│   ├── QuantumFindDao.kt           # Database queries
│   ├── QuantumFindDatabase.kt      # Local Room database setup
│   ├── QuantumFindRepository.kt    # Single source of truth for reports
│   └── SeedData.kt                 # Local data helper (empty for clean Alpha builds)
├── model/
│   └── Models.kt                   # Item, category, urgency, and campus zone models
└── ui/
    ├── QuantumFindViewModel.kt     # UI state and business logic
    ├── components/
    │   ├── AiIntakeCard.kt         # Guided intake prompt card
    │   ├── BlindClaimModal.kt      # Hidden-detail verification sheet
    │   └── NeoBrutalistComponents.kt
    ├── screens/
    │   ├── FeedScreen.kt           # Searchable campus feed and radar
    │   ├── ReportLostScreen.kt     # Guided lost-item filing form
    │   └── AlertsScreen.kt         # Priority and campus-wide alerts
    └── theme/                      # Colors, typography, and theme setup
```

---

## Running Locally

### Prerequisites
* Latest stable **Android Studio**
* An Android device with **USB debugging** enabled (or an Android Emulator)
* A Firebase project configured for Android if you want live Gemini intake requests via Firebase AI Logic

### Setup Steps
1. Clone or download this repository and open the root `QuantumFind` folder in **Android Studio**.
2. Wait for Gradle to sync dependencies.
3. *(Optional for live AI intake)* Download your own `google-services.json` from the Firebase Console and place it inside the `app/` directory. This file is intentionally excluded by `.gitignore` so project credentials stay private.
4. Open `app/build.gradle.kts` and remove (or comment out) the line below if it is present in your local checkout:
   ```kotlin
   signingConfig = signingConfigs.getByName("debugConfig")
   ```
5. Select your phone or emulator in the toolbar and click **Run**.

---

## Roadmap (OB-0 → End of Semester 4)

- [x] Native Android Alpha UI (Feed, Report Lost, Alerts)
- [x] AI Guided Intake card and Blind Claim-Verification modal
- [x] Clean OB-0 / v1.5 repository open-sourced on GitHub
- [ ] Complete Alpha polish (status bar insets, empty states, 14 categories, searchable 100+ color picker, 14 SWVSM zones, live `osmdroid` campus map)
- [ ] **Cloud Sync & Geofencing:** Migrate `QuantumFindRepository.kt` to **Supabase (PostgreSQL + PostGIS)** for real-time multi-device sync, exact radius queries, and SWVSM campus polygon boundaries
- [ ] **Push Notifications:** Wire **Firebase Cloud Messaging (FCM)** for priority-tiered zone and campus-wide broadcasts
- [ ] **Multimodal Matching:** Add `pgvector` semantic text/photo matching between lost and found reports to notify both parties automatically
- [ ] **Verification & Pilot:** Roll out Tier 1 SWVSM campus verification, sandbox Tier 2 DigiLocker/KYC flow, and run a 30-day controlled pilot

---

## Security Note

Sensitive local configuration files (`.env`, `local.properties`, `debug.keystore`, and `app/google-services.json`) are excluded from version control. Please **do not** commit API keys, Firebase service configs, or real user identity records to pull requests or forks.

If you plan to deploy a fork in production, move `hidden_detail` access strictly behind authenticated server-side Row Level Security (RLS) policies so only the report's owner can read verification answers.

---

## Contributing

QuantumFind is built in public as an open-source student project. Bug reports, UI/UX refinements, accessibility improvements, and architecture suggestions are welcome—open an Issue or submit a Pull Request with a brief note explaining what you changed.

---

## License

Released under the **MIT License**. See the `LICENSE` file in this repository for full terms.

## Maintainer

**Atharv Mali** — B.Tech CSE, TKIET Warananagar (SWVSM)
