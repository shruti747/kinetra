# KINETRA – Architecture Analysis

## 1. System Topology
```text
[Android App (Kotlin/Compose)] ──HTTPS/HTTP Bearer──┐
                                                    ├──> [PHP REST API (kinetra-backend/api/*.php)] ──PDO──> [MariaDB (kinetra_db)]
[React Web App (Vite/Axios)]   ──HTTP Bearer────────┘                    │
                                                                         └──HTTP + X-Internal-Service-Token──> [Python FastAPI AI (127.0.0.1:8001)]
```

## 2. Authentication & Session Flow
1. User authenticates via `login.php`, `register.php`, or `google_auth.php` (Google ID token verification).
2. PHP generates a 64-char opaque Bearer token, stores its SHA-256 hash in `auth_tokens`, and returns the raw token + user profile.
3. Both Android (`RetrofitClient`) and React (`apiClient`) attach `Authorization: Bearer <token>` and `X-Auth-Token: <token>` on every protected call.
4. `requireApiAuth($pdo)` validates token hash & expiration against `auth_tokens` + `users`.

## 3. Data Flow Highlights
- **GPS & Live Tracking**: Android `TrackingForegroundService` + `TrackingEngine` record filtered GPS points, batch-sync to `activity_live_batch.php` / `activity_sync.php`, and React polls `activity_live_status.php` every 10s.
- **Health Connect & Watch-First**: Android `HealthConnectManager` reads `StepsRecord` / `HeartRateRecord` post-workout; `SensorSourceCoordinator` prioritizes live Fastrack BLE HR with automatic Phone GPS/Step fallback.
- **AI Fitness Intelligence**: React/Android call PHP `ai_fitness_analysis.php` (real user data cached in `ai_fitness_analyses`), `ai_running_demo.php`, or `ai_cycling_demo.php`, which call local Python FastAPI (`127.0.0.1:8001`).
- **Organizer Platform**: `organizer_profile.php`, `organizer_events.php`, `organizer_participants.php`, `organizer_bibs.php`, `organizer_checkin.php`, `organizer_analytics.php`, and `admin_organizer_queue.php` enforce server-side role & ownership checks.
