# KINETRA Web Application

## 1. Project Overview
**KINETRA Web** is the browser-based companion to the KINETRA Android athletic telemetry and community platform. Built with React, Vite, TypeScript, and Tailwind CSS, it connects directly to the existing PHP REST backend (`kinetra-backend`) and MySQL database (`kinetra_db`) so athletes can sign in with their existing accounts and manage workouts, saved routes, clubs, challenges, leaderboards, events, notifications, profile settings, and cloud-synced appearance preferences across Android and Web.

---

## 2. Technology Stack
- **Frontend Framework:** React 19 + TypeScript 5.8 + Vite 6
- **Routing:** React Router DOM v7 (`BrowserRouter`, `React.lazy` route-based code splitting)
- **Styling & Design System:** Tailwind CSS v3 + CSS custom-property RGB tokens (`--k-*-rgb`) supporting Light/Dark/System modes, 3 Visual Styles, and 9 Accent Palettes
- **HTTP Client:** Axios v1 (`withCredentials: false`, Bearer + `X-Auth-Token` interceptors, `FormData` support, `401` session-expiry handling)
- **Icons:** Lucide React
- **Shared Backend & Database:** PHP 8+ PDO REST API (`kinetra-backend/api/*.php`) + MySQL (`kinetra_db`)

---

## 3. System Architecture
```text
+--------------------------+        +----------------------------------+
|  KINETRA Android App     |        |  KINETRA React Web App (web-app) |
|  (Kotlin + Retrofit)     |        |  (React + Vite + Axios + TS)     |
+------------+-------------+        +----------------+-----------------+
             |                                       |
             | HTTP/JSON (Bearer + X-Auth-Token)     | Dev: /api proxy -> Apache
             |                                       | Prod: VITE_API_BASE_URL
             +-------------------+-------------------+
                                 v
                +--------------------------------+
                |  PHP REST Backend (Apache/PHP) |
                |  kinetra-backend/api/*.php     |
                |  config/api_helper.php         |
                +----------------+---------------+
                                 | PDO (SHA-256 token lookup, prepared SQL)
                                 v
                +--------------------------------+
                |  MySQL Database (kinetra_db)   |
                |  22 shared tables              |
                +--------------------------------+
```

---

## 4. Folder Structure (`web-app/`)
```text
web-app/
├── public/
│   └── favicon.svg
├── src/
│   ├── components/
│   │   ├── navigation/          # Sidebar, Navbar, MobileBottomBar
│   │   ├── ui/                  # Button, Input, Card, Badge, Table, Dialog, Skeleton, Toast, EmptyState, AlertBanner
│   │   ├── ActivityBarChart.tsx
│   │   ├── BrandLogo.tsx
│   │   ├── OptimizedImage.tsx
│   │   ├── RouteGeometryPreview.tsx
│   │   └── SplashGate.tsx
│   ├── context/                 # AuthContext (session lifecycle, 401 handling)
│   ├── hooks/                   # useAppStore, useDebouncedValue, useDocumentTitle, useToast
│   ├── layouts/                 # MainLayout (AppLayout), AuthLayout
│   ├── pages/                   # Athlete/Organizer dashboards, Auth, Profile, Activities, Routes, Events, Community, DesignSystem
│   ├── routes/                  # routePaths.ts, routeConfig.ts, AppRoutes.tsx (lazy routes + guards)
│   ├── services/                # apiClient.ts, authService.ts, profileService.ts, activityService.ts, routeService.ts, communityService.ts
│   ├── store/                   # AppContext.tsx (appearance tokens, role switcher, sidebar, toasts)
│   ├── theme/                   # designTokens.ts
│   ├── types/                   # api.ts, common.ts
│   └── utils/                   # cn.ts, env.ts, formatters.ts, media.ts, storage.ts
├── .env.development
├── .env.production
├── .env.example
├── package.json
├── tailwind.config.ts
├── tsconfig.json
└── vite.config.ts
```

---

## 5. Android and Web Feature Comparison

| Feature / Screen | Android App | React Web App (`web-app`) | Integration Status |
| --- | --- | --- | --- |
| **Auth (Welcome, Sign In, Sign Up, Logout, Session Check)** | `WelcomeScreen`, `SignInScreen`, `SignUpScreen`, `SessionManager` | `WelcomePage`, `SignInPage`, `SignUpPage`, `AuthContext`, `SplashGate` | Shared PHP APIs (`login.php`, `register.php`, `session_validate.php`, `logout.php`) |
| **Password Recovery** | `PasswordRecoveryScreen` (local preview) | `PasswordRecoveryPage` (local preview) | Frontend preview only (no PHP reset/OTP endpoint) |
| **Athlete Home Dashboard** | `HomeScreen` | `WorkspaceHomePage` (KPIs, SVG chart, recent activities table, events, challenges) | Shared PHP APIs (`activities_get.php`, `events_list.php`, `challenges_list.php`, `routes_sync.php`, `community_profile.php`, `notifications_get.php`) |
| **Organizer Dashboard** | `OrganizerDashboardScreen` (static sample values) | `OrganizerDashboardPage` | Live `events_list.php`, `challenges_list.php`, `clubs_list.php` (no dedicated organizer bib/revenue backend API) |
| **Live Activity Tracking & History** | `LiveTrackingScreen`, `WorkoutHistoryScreen` | `LiveTrackingPage` (browser timer + optional Geolocation + manual sync), `WorkoutHistoryPage` | Shared PHP APIs (`activity_sync.php`, `activities_get.php`, `activity_share.php`) |
| **Connected Devices** | `ConnectedDevicesScreen` (BLE, Health Connect, Huawei SDK) | `ConnectedDevicesPage` (displays synced wearable imports) | Read-only synced records (`activities_get.php`); native BLE/SDK unavailable in browsers |
| **Route Planning & Saved Routes** | `RoutePlanningScreen`, `RouteDetailsScreen` (MapLibre) | `RoutePlanningPage`, `RouteDetailsPage`, `RouteGeometryPreview` (SVG path + turn steps) | Shared PHP APIs (`route_geocode.php`, `route_directions.php`, `routes_sync.php`) |
| **Community Feed, Clubs, Challenges & Leaderboard** | `CommunityScreen`, `ClubDetailsScreen`, `ChallengesScreen` | `CommunityPage`, `ClubDetailsPage`, `ChallengesPage`, `ChallengeDetailsPage` | Shared PHP APIs (`community_feed.php`, `activity_react.php`, `activity_comments.php`, `clubs_list.php`, `club_create.php`, `club_update.php`, `club_details.php`, `club_membership.php`, `challenges_list.php`, `challenge_create.php`, `challenge_details.php`, `challenge_join.php`, `leaderboard_get.php`, `community_social.php`) |
| **Events & Race Log** | `DiscoverScreen`, `RaceDayScreen`, `RaceLogScreen`, `RaceEntryScreen`, `ConfirmedScreen` | `EventsPage`, `RaceDayPage`, `RaceLogPage`, `RaceEntryPreviewPage`, `RaceConfirmedPreviewPage` | `events_list.php` & `activities_get.php` live; race entry checkout is frontend preview only |
| **Profile, Notifications & Appearance** | `ProfileScreen`, `EditProfileScreen`, `NotificationsScreen`, `SettingsScreen` | `ProfilePage`, `EditProfilePage`, `NotificationsPage`, `SettingsPage` | Shared PHP APIs (`profile_get.php`, `profile_update.php`, `community_profile.php`, `notifications_get.php`, `notifications_mark_read.php`, `appearance_get.php`, `appearance_update.php`) |
| **Goals, Achievements, AI Intelligence** | `MyGoalsScreen`, `AchievementsScreen`, `AiIntelligenceScreen` | `MyGoalsPage`, `AchievementsPage`, `AiIntelligencePage` | Computed client-side from real `activities_get.php` data (no dedicated goals/badge/AI backend endpoints) |

---

## 6. API Integration Documentation
All 32 endpoints in `kinetra-backend/api/` are wrapped via `src/services/apiClient.ts` and domain services in `src/services/`:
- **Auth Headers:** Both `Authorization: Bearer <token>` and `X-Auth-Token: <token>` are attached automatically (skipped on `login.php` and `register.php`).
- **CORS Compatibility:** `api_helper.php` sends `Access-Control-Allow-Origin: *` and exits `200` on `OPTIONS` preflight; `apiClient` sets `withCredentials: false`.
- **Session Expiry:** Client-side `isSessionExpired(expiresAt)` check + global `401` interceptor clears `localStorage` session keys and redirects to `/welcome` with an expiry notice.
- **Service Modules:**
  - `authService.ts`: `login.php`, `register.php`, `session_validate.php`, `logout.php`
  - `profileService.ts`: `profile_get.php`, `profile_update.php`, `notifications_get.php`, `notifications_mark_read.php`, `appearance_get.php`, `appearance_update.php`
  - `activityService.ts`: `activity_sync.php`, `activities_get.php`
  - `routeService.ts`: `route_directions.php`, `route_geocode.php`, `routes_sync.php`
  - `communityService.ts`: `clubs_list.php`, `club_create.php`, `club_update.php`, `club_details.php`, `club_membership.php`, `community_feed.php`, `activity_share.php`, `activity_react.php`, `activity_comments.php`, `leaderboard_get.php`, `challenges_list.php`, `challenge_create.php`, `challenge_details.php`, `challenge_join.php`, `community_profile.php`, `community_social.php`, `events_list.php`

---

## 7. Database Integration Overview
Reads and writes operate solely through the existing PHP backend against `kinetra_db` (22 tables verified via read-only inspection):
- `users`, `auth_tokens`, `user_appearance`
- `activities`, `synced_workout_refs`, `saved_routes`
- `events`, `registrations`, `notifications`
- `clubs`, `club_members`, `club_membership_requests`
- `challenges`, `challenge_participants`, `challenge_activity_records`
- `activity_shares`, `activity_reactions`, `activity_comments`
- `user_community_profiles`, `user_follows`, `user_blocks`, `content_reports`

---

## 8. AI, SLM and RAG Integration Details
Codebase inspection of both `kinetra/app/src` and `kinetra-backend` confirmed **no Small Language Model (SLM), LLM runtime, RAG pipeline, embeddings, or knowledge base exists** in the backend or Android app. Android's `AiIntelligenceScreen` / `AiIntelligenceViewModel` holds static display values. Accordingly, `web-app` does not fabricate AI/RAG endpoints; `AiIntelligencePage` (`/ai-coach`) computes training summary metrics directly from `activities_get.php` and clearly notes that no backend AI endpoint exists.

---

## 9. Installation and Execution Instructions
Prerequisites: Node.js 20+ (tested on v26.14.0), npm 10+, and XAMPP Apache + MySQL serving `kinetra-backend` with `kinetra_db`.

```bash
cd C:\Users\sabs7\AndroidStudioProjects\kinetra\web-app
npm install
npm run dev
```

Open `http://localhost:5173/` in your browser.

---

## 10. Environment Variable Configuration
Configure environment files using `.env.example` as reference:
- `VITE_API_BASE_URL`
  - **Development (`.env.development`):** `/api` (proxied by Vite `server.proxy` to `VITE_DEV_API_PROXY_TARGET`)
  - **Production (`.env.production`):** `/kinetra-backend/api` (same-origin Apache deployment) or full HTTPS API URL (e.g. `https://api.example.com/kinetra-backend/api`)
- `VITE_APP_NAME`: Application title (`KINETRA Web`)
- `VITE_DEV_API_PROXY_TARGET` (dev-only in `vite.config.ts`, excluded from `dist/`): Defaults to `http://localhost/kinetra-backend/api`

---

## 11. Production Deployment Instructions
1. Set `VITE_API_BASE_URL` in `.env.production` (or CI environment) to your production PHP API path/origin.
2. Build the production bundle:
   ```bash
   npm run typecheck
   npm run build
   ```
3. Deploy the generated `dist/` directory to Apache/Nginx. Ensure your web server serves `index.html` fallback for SPA client-side routes (e.g., Apache `FallbackResource /index.html` or `.htaccess` rewrite) when hosted alongside `/kinetra-backend/api`.

---

## 12. Testing and Verification Report
All checks below were executed against `C:\Users\sabs7\AndroidStudioProjects\kinetra\web-app` and the live Apache/PHP/MySQL stack (synthetic test accounts were cleaned up immediately after each run):
- **TypeScript (`npm run typecheck`):** Passed (`tsc --noEmit`, exit code `0`).
- **Production Build (`npm run build`):** Passed with zero warnings after route-based code splitting (`dist/index.html`, `32.90 kB` CSS, `273.81 kB` main chunk, `52.35 kB` react-vendor, `89.37 kB` network-icons, lazy page chunks `0.86–14.84 kB`).
- **CORS & Vite Proxy Connectivity:** Verified `OPTIONS` preflight (`200`, `Access-Control-Allow-Origin: *`) and `/api/session_validate.php` + `/api/events_list.php` (`401` JSON without token).
- **End-to-End Auth & CRUD Verification:** Verified `register.php` (`201`), `session_validate.php` (`200`), `appearance_get.php` (`200`), `logout.php` (`200`), revoked token rejection (`401`), invalid login (`401`), valid login (`200`), `profile_update.php` (`200`), `activity_sync.php` (`201`), `routes_sync.php` (`save` `201`, `rename` `200`, `delete` `200`), `community_feed.php` (`200`), `leaderboard_get.php` (`200`), and `clubs_list.php` (`200`).
- **Cross-Platform Sync Verification:** Verified Web-created activity, route, and club records appeared via Android backend endpoints, and Android-updated profile, renamed route, and appearance settings appeared on Web refresh.
- **Dev Server Route Smoke Check:** Verified all 27 routes and key source modules returned HTTP `200` on `http://localhost:5173/` with zero Vite error overlays.

*Unverified in automated CLI checks:* Interactive visual/UI clicks inside an Android Emulator or Playwright browser session were not executed; route directions (`route_directions.php`) depend on a valid server-side `ORS_API_KEY`.

---

## 13. Known Limitations
1. **Binary File Uploads:** `profile_update.php`, `club_create.php`, and `club_update.php` accept string URLs (`profile_photo`, `image_url`); no `$_FILES` upload endpoint exists in `kinetra-backend/api/`.
2. **Backend-Pending Features:** Password recovery / OTP reset, race registration checkout (`event_register.php`), custom goal persistence, achievement badge tables, organizer participant/bib/revenue APIs, and SLM/RAG AI endpoints do not exist in the PHP backend.
3. **Browser Hardware Constraints:** Android BLE heart-rate pairing, Health Connect, and Huawei Health SDK sync cannot run inside standard web browsers.
