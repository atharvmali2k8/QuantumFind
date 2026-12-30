# QuantumFind

**An AI-assisted, privacy-first Lost & Found platform built for campuses and designed to scale globally.**

![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Stage](https://img.shields.io/badge/Release-v2.0--beta%20%2F%20OB--2.0-0F766E?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)

> **Latest Pre-Release APK:** [Download QuantumFind v2.0 Beta (OB-2.0)](https://github.com/atharvmali2k8/QuantumFind/releases/tag/v2.0-beta) (Android 7.0+ / API 24–37)

Losing a phone, wallet, ID card, or notebook is stressful, and traditional noticeboards or noisy group chats rarely get items back quickly. **QuantumFind** replaces scattered lost-and-found messages with voice- and AI-guided intake, smart alert scoping, live satellite/street campus mapping, cloud sync, and blind ownership verification so people can recover their belongings faster with less anxiety and fewer false claims.

---

## The SWVSM Campus Vision

QuantumFind starts at the **Shree Warana Vibhag Shikshan Mandal (SWVSM)** educational campus in Warananagar, Kolhapur, with the goal of onboarding students, teaching and non-teaching staff, office staff, workers, HODs, Deans, Principals, the CEO, and the Chairman into a single verified recovery network.

Built as a solo first-year B.Tech CSE project at **TKIET Warananagar**, the development target is a pilot-ready beta by the end of **Semester 4**—starting with a focused 30-day controlled pilot in a single department or hostel block before expanding across the full campus. Long term, the architecture is designed for any educational institute, hospital, office complex, or public venue worldwide.

---

## Core Features

### Implemented in v2.0 (OB 2.0)

* **AI & Voice-Guided Intake (`AiIntakeService.kt`, `AiIntakeCard.kt`):**
    * Describe a lost item in plain, hurried text or tap **Speak to Fill** (Android `SpeechRecognizer` with `RECORD_AUDIO` runtime permission and live partial transcript).
    * Powered by **Firebase AI Logic** (Gemini with `temperature = 0.1f`, strict JSON schema output, and **App Check** attestation) with grounded extraction rules so it never invents unstated sizes, brands, or shapes.
    * Falls back cleanly to a grounded offline quick-fill parser and displays an `OFFLINE QUICK-FILL` indicator whenever live Gemini AI is unavailable.
* **Live Interactive SWVSM Campus Map (`SwvsmCampusMap.kt`):**
    * API-key-free **Leaflet.js 1.9.4** map hosted inside a Jetpack Compose `AndroidView` (`WebView`), centered on SWVSM / TKIET Warananagar (`16.8540, 74.1970`).
    * Toggles smoothly between **Esri World Imagery** (Satellite) and **Esri World Street Map** (Street), with **Expand / Collapse** (`240dp` / `420dp`), **Recenter**, and live active report markers with translucent zone-radius circles.
    * Includes proper `AndroidView` `onRelease` lifecycle handling and an on-map `#debug` diagnostic banner that auto-hides once tiles render.
* **Detailed Item Identification (`ReportLostScreen.kt`, `Models.kt`):**
    * **14 item categories** in a 2-column icon grid: Phones & Tablets, Laptops & Chargers, Earbuds & Audio, Wallets & Cash, ID Cards & Documents, Keys & Keychains, Water Bottles & Tiffins, Bags & Backpacks, Calculators & Lab Gear, Books & Notebooks, Watches & Eyewear, Clothing & Footwear, Helmets & Cycles, and Other.
    * **Searchable 125-color dropdown** with visual color dots and custom text input (for patterns like *"Black with red stripes"*).
    * **14 exact SWVSM campus zones** — Mechanical, Chemical, Civil, Electrical and Electronics, CSE Wing A, CSE Wing B, MCA, MBA, Pharmacy, Biotechnology, Ideas Lab, College Canteen, TKIET Library, and YC Library — paired with an **Exact Spot / Room / Landmark** (`exactSubLocation`) input displayed across Feed, Alerts, and Claims.
* **Smart Alert Scoping & Urgency:**
    * *Known Area:* Select a campus zone, exact spot, and search radius to target nearby alerts.
    * *Unknown Location:* Escalates to a **Campus-Wide Alert (SWVSM)**.
    * Automatic **High Priority** vs. **Standard** urgency classification to reduce notification fatigue.
* **Blind Claim-Verification (`BlindClaimModal.kt`):** Reporters save a private **Hidden Verification Detail** in the owner-only Supabase `item_secrets` table (never exposed on `lost_items` or the public feed). Finders submit identifying answers through a verification modal for owner review.
* **Profile, Auth & Cloud Sync (`ProfileScreen.kt`, `QuantumFindRepository.kt`, `SupabaseProvider.kt`):**
    * Dedicated **4th "Profile" tab** with Email/Password and Magic Link sign-in via **Supabase Auth**.
    * Profile photo picker (`ImageCompressionUtil.kt`) that downscales and compresses avatars on-device to **under 100 KB JPEG** before uploading to the Supabase `avatars` bucket at `{userId}/avatar.jpg`.
    * Editable user details: Full Name, Date of Birth (with auto-calculated read-only Age), Email, Phone, **6 campus roles** (Student, Teaching Staff, Non-Teaching Staff, Office Staff, Worker, Admin), and **16 SWVSM educational institutions**.
    * Live sync with **Supabase** (`profiles`, `lost_items`, owner-only `item_secrets`, and auth-scoped `resolved_logs`) backed by a local **Room v4** SQLite cache (`quantumfind_swvsm.db`) for offline continuity.
* **Auto-Purge Resolution Workflow (`ResolveItemDialog.kt`):**
    * **Mark as Found & Handed Over** invokes the Supabase RPC `resolve_and_purge_item(p_item_id, p_finder_id, p_finder_name)`.
    * Archives only a lightweight audit entry (item name, category, zone, owner, and finder) into `resolved_logs` (shown in **Recovery History** on the Profile tab), deletes the heavy active row from `lost_items`, and deletes any associated photo from the `item-photos` Storage bucket to protect storage at campus scale.
* **Edge-To-Edge Polished Beta Alpha UI:**
    * Clean status bar / display cutout / navigation bar insets (`MainActivity.kt`, `NeoBrutalistComponents.kt`) with `adjustResize` keyboard handling.
    * Calm navy/teal/white design system with zero pre-loaded demo/sample data, clean empty-state cards on Feed and Alerts, and a dynamic header badge (`<FirstName> • SWVSM` or `SWVSM Open Beta`).

### Design & Security Principles
* **Zero Raw ID Storage (Production Design):** Global deployment targets verified-only alerting using official identity resources (Aadhaar, PAN, Driving License, or Passport). Rather than storing raw ID numbers or document photos in QuantumFind's database, the production design uses official verification gateways (such as DigiLocker or authorized KYC APIs) so the backend stores only a verification flag and hashed token.
* **Two-Tier Campus Verification:** Planned beta rollout separates institutional verification (free Tier 1 via campus IDs/rosters for SWVSM) from sandboxed government-ID KYC (Tier 2) to demonstrate global scalability safely.

---

## Tech Stack

| Layer | Technology | Role in QuantumFind |
| :--- | :--- | :--- |
| **Language & UI** | Kotlin `2.4.21`, Jetpack Compose (BOM `2026.06.01`), Material 3 | Native Android UI across Feed, Report Lost, Alerts, and Profile |
| **Target SDK** | Android API `24` – `37` (`versionCode = 3`, `versionName = "2.0"`) | Broad Android compatibility with modern edge-to-edge behavior |
| **AI & Voice** | Firebase AI Logic + App Check, Android `SpeechRecognizer` | Grounded Gemini extraction (`temperature = 0.1f`) and voice-to-form input |
| **Cloud Backend** | Supabase Kotlin SDK `3.9.0` (`postgrest-kt`, `auth-kt`, `storage-kt`), Ktor Android `3.6.3` | Auth, live PostgreSQL sync, avatar/photo storage, and auto-purge RPC |
| **Local Cache** | Room `2.7.0` (SQLite, schema v4) | Offline persistence and local caching (`quantumfind_swvsm.db`) |
| **Interactive Map** | Leaflet.js `1.9.4` in `WebView` + Esri World Imagery & World Street Map | API-key-free satellite & street campus radar with live markers and radius overlays |
| **Typography & Theme** | Space Grotesk, Inter, JetBrains Mono | Calm navy/teal/white visual system (`ui/theme/`, `NeoBrutalistComponents.kt`) |
| **Build & Serialization** | Gradle (Kotlin DSL), AGP `9.5.3`, KSP `2.3.14`, `kotlinx-serialization-json` `1.13.0` | Dependency management, Room/Moshi codegen, and Supabase JSON DTOs |

### Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge Scaffold, 4-tab nav bar, modals
├── ai/
│   ├── AiIntakeService.kt           # Grounded Gemini parsing + offline quick-fill fallback
│   └── AppCheckHelper.kt            # Firebase App Check initialization
├── data/
│   ├── Entities.kt                  # Room entities (lost_items, alerts, profiles, resolved_logs)
│   ├── QuantumFindDao.kt            # Room DAO queries
│   ├── QuantumFindDatabase.kt       # Room v4 database with migrations (2→3, 3→4)
│   ├── QuantumFindRepository.kt     # Cloud sync, avatar upload, auto-purge & local cache
│   └── supabase/
│       ├── SupabaseDtos.kt          # Serializable DTOs (Profile, LostItem, ItemSecret, ResolvedLog)
│       └── SupabaseProvider.kt      # Lazy Supabase client wired to BuildConfig
├── model/
│   └── Models.kt                    # 14 categories, 125 colors, 14 zones, 6 roles, 16 institutions
├── ui/
│   ├── QuantumFindViewModel.kt      # App state, forms, auth, sync, and snackbar events
│   ├── components/
│   │   ├── AiIntakeCard.kt          # Text + Speak-to-Fill voice intake card
│   │   ├── BlindClaimModal.kt       # Hidden-detail verification sheet
│   │   ├── NeoBrutalistComponents.kt # Shared header, shadows, category grid, chips
│   │   ├── ResolveItemDialog.kt     # Handover & auto-purge confirmation dialog
│   │   └── SwvsmCampusMap.kt        # Leaflet.js WebView satellite/street campus map
│   ├── screens/
│   │   ├── FeedScreen.kt            # Live campus map, search/filters, active reports
│   │   ├── ReportLostScreen.kt      # Guided lost-item filing form
│   │   ├── AlertsScreen.kt          # Priority, claim, and campus-wide alerts
│   │   └── ProfileScreen.kt         # Auth, avatar picker, SWVSM profile, recovery history
│   └── theme/                       # Color.kt, Type.kt, Theme.kt
└── util/
    └── ImageCompressionUtil.kt      # Under-100 KB JPEG compression & DOB/age helpers
```

---

## Running Locally

### Prerequisites
* Latest stable **Android Studio**
* An Android device (API 24+) with **USB debugging** enabled, or an Android Emulator
* *(Optional)* A **Firebase** project for live Gemini intake via Firebase AI Logic
* *(Optional)* A **Supabase** project with `profiles`, `lost_items`, `item_secrets`, and `resolved_logs` tables, `avatars` & `item-photos` Storage buckets, and the `resolve_and_purge_item` RPC function for cloud sync

### Setup Steps
1. Clone or download this repository and open the root `QuantumFind` folder in **Android Studio**.
2. Wait for Gradle to sync dependencies.
3. *(Optional for cloud sync & auth)* Add your Supabase credentials to the gitignored `local.properties` file in the project root:
   ```properties
   SUPABASE_URL=https://your-project-ref.supabase.co
   SUPABASE_ANON_KEY=your-anon-key
   ```
   These are injected into `BuildConfig` at build time and never hardcoded in source files.
4. *(Optional for live AI intake)* Download your own `google-services.json` from the Firebase Console and place it inside `app/` (configured with Firebase AI Logic + App Check).
5. In `app/build.gradle.kts`, keep `signingConfig = signingConfigs.getByName("debugConfig")` commented out under `buildTypes.debug` unless you have a local `debug.keystore` at the project root.
6. Select your phone or emulator in the toolbar and click **Run**.

---

## Roadmap (OB 2.0 → End of Semester 4)

- [x] Native Android UI across 4 tabs (Feed, Report Lost, Alerts, Profile)
- [x] Edge-to-edge inset polish, empty states, and dynamic header badge (no hardcoded demo data)
- [x] 14 item categories, searchable 125-color picker with custom input, 14 SWVSM zones, and `exactSubLocation`
- [x] Grounded Gemini AI Guided Intake + Voice-to-Form (`SpeechRecognizer`) with offline fallback indicator
- [x] Interactive Leaflet.js satellite & street campus map (Esri World Imagery + Esri World Street Map) with live report markers and radius overlays
- [x] Profile screen with `<100 KB` JPEG avatar compression, DOB/age calculation, 6 roles, and 16 SWVSM institutions
- [x] Supabase Auth, PostgREST & Storage integration synced with Room v4 offline cache
- [x] Auto-purge resolution workflow (`resolve_and_purge_item` RPC + Storage photo cleanup + Recovery History)
- [ ] **Push Notifications:** Wire **Firebase Cloud Messaging (FCM)** for priority-tiered zone and campus-wide broadcasts
- [ ] **Strict PostGIS Geofencing & RLS Hardening:** Add exact PostGIS radius queries, SWVSM campus polygon boundaries, and verify RLS policies across `profiles`, `lost_items`, `item_secrets`, and `resolved_logs`
- [ ] **Multimodal Matching:** Add `pgvector` semantic text/photo matching between lost and found reports to notify both parties automatically
- [ ] **Verification & Pilot:** Roll out Tier 1 SWVSM campus verification, sandbox Tier 2 DigiLocker/KYC flow, and run a 30-day controlled pilot

---

## Security Note

* `local.properties`, `.env`, `debug.keystore`, and `app/google-services.json` are excluded via `.gitignore`. **Never** commit Supabase keys, service-role secrets, signing keystores, Firebase configs, or real user identity records to pull requests or forks.
* Private verification answers (`hidden_detail`) are stored separately in the owner-only `item_secrets` Supabase table instead of `lost_items`. For production deployments, ensure Row Level Security (RLS) restricts `item_secrets` strictly to `auth.uid() = owner_id`, scopes `avatars` uploads to `{userId}/avatar.jpg`, and sets explicit grants on `resolved_logs` for authenticated users only.

---

## Contributing

QuantumFind is built in public as an open-source student project. Bug reports, UI/UX refinements, accessibility improvements, and architecture suggestions are welcome—open an Issue or submit a Pull Request with a brief note explaining what you changed.

---

## License

Released under the **MIT License**. See [LICENSE](LICENSE) for full terms.

## Maintainer

**Atharv Mali** — B.Tech CSE, TKIET Warananagar (SWVSM)
