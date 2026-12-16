# KINETRA – API Inventory

## PHP Backend (`kinetra-backend/api/`)
- **Auth**: `login.php` (POST), `register.php` (POST), `google_auth.php` (POST), `set_password.php` (POST), `session_validate.php` (GET), `logout.php` (POST)
- **Profile & Settings**: `profile_get.php` (GET), `profile_update.php` (POST), `appearance_get.php` (GET), `appearance_update.php` (POST), `notifications_get.php` (GET), `notifications_mark_read.php` (POST), `notification_preferences.php` (GET/POST)
- **Activities & Routes**: `activities_get.php` (GET), `activity_sync.php` (POST), `activity_live_batch.php` (POST), `activity_live_status.php` (GET), `routes_sync.php` (GET/POST/DELETE), `route_directions.php` (POST), `route_geocode.php` (GET)
- **Community & Social**: `community_feed.php` (GET), `community_profile.php` (GET), `community_social.php` (GET/POST), `activity_comments.php` (GET/POST), `activity_react.php` (POST), `activity_share.php` (POST), `clubs_list.php` (GET), `club_create.php` (POST), `club_details.php` (GET), `club_membership.php` (POST), `club_update.php` (POST)
- **Challenges & Events**: `challenges_list.php` (GET), `challenge_create.php` (POST), `challenge_details.php` (GET), `challenge_join.php` (POST), `leaderboard_get.php` (GET), `events_list.php` (GET), `event_register.php` (POST), `event_publish.php` (POST)
- **Organizer & Admin**: `organizer_profile.php` (GET/POST), `organizer_email_verify.php` (POST), `organizer_documents.php` (GET/POST), `organizer_events.php` (GET/POST), `organizer_participants.php` (GET/POST), `organizer_bibs.php` (GET/POST), `organizer_checkin.php` (GET/POST), `organizer_analytics.php` (GET), `admin_organizer_queue.php` (GET/POST)
- **AI Fitness**: `ai_fitness_analysis.php` (GET/POST), `ai_running_demo.php` (GET), `ai_cycling_demo.php` (GET)

## Local Python FastAPI (`ai-service/app/main.py`)
- `GET /health` (public liveness)
- `GET /v1/models/status` (internal token)
- `POST /v1/analyze` (internal token)
- `GET /v1/analysis/weekly`, `GET /v1/analysis/monthly`, `GET /v1/insights`, `GET /v1/recommendations` (internal token)
- `GET /v1/demo/cycling`, `GET /v1/demo/running` (internal token)
