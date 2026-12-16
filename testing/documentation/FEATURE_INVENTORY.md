# KINETRA – Feature Inventory

| Module | Web | Android | Backend APIs |
|---|---|---|---|
| Authentication (Local, Google Sign-In, Hybrid Set Password) | Yes | Yes | `login.php`, `register.php`, `google_auth.php`, `set_password.php`, `session_validate.php`, `logout.php` |
| Profile, Appearance & Notifications | Yes | Yes | `profile_get.php`, `profile_update.php`, `appearance_get.php`, `appearance_update.php`, `notifications_get.php`, `notifications_mark_read.php`, `notification_preferences.php` |
| Activity Tracking & History | Yes | Yes (GPS + BLE + Hydration + Voice) | `activity_sync.php`, `activities_get.php`, `activity_live_batch.php`, `activity_live_status.php` |
| Route Planning & Directions | Yes | Yes (MapLibre) | `routes_sync.php`, `route_directions.php`, `route_geocode.php` |
| Social Community, Connections & Clubs | Yes | Yes | `clubs_list.php`, `club_create.php`, `club_details.php`, `club_membership.php`, `club_update.php`, `community_social.php`, `community_feed.php`, `community_profile.php`, `activity_comments.php`, `activity_react.php`, `activity_share.php` |
| Challenges & Leaderboard | Yes | Yes | `challenges_list.php`, `challenge_create.php`, `challenge_details.php`, `challenge_join.php`, `leaderboard_get.php` |
| Events & Registrations | Yes | Yes | `events_list.php`, `event_register.php`, `event_publish.php` |
| Organizer & Admin Platform | Yes | Partial | `organizer_profile.php`, `organizer_email_verify.php`, `organizer_documents.php`, `organizer_events.php`, `organizer_participants.php`, `organizer_bibs.php`, `organizer_checkin.php`, `organizer_analytics.php`, `admin_organizer_queue.php` |
| AI Fitness Intelligence (Walking Real + Running/Cycling Demo) | Yes | Yes | `ai_fitness_analysis.php`, `ai_running_demo.php`, `ai_cycling_demo.php`, Python `/v1/analyze`, `/v1/demo/running`, `/v1/demo/cycling` |
