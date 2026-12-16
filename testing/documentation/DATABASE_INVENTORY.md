# KINETRA – Database Inventory (`kinetra_db`)

Observed 30 tables in MariaDB 10.11.16:
- **Core Auth & Users**: `users`, `auth_tokens`, `user_appearance`
- **Activities & Routes**: `activities`, `activity_gps_points`, `activity_live_sessions`, `saved_routes`, `synced_workout_refs`
- **Social & Community**: `user_community_profiles`, `user_connections`, `user_follows`, `user_blocks`, `activity_comments`, `activity_reactions`, `activity_shares`, `content_reports`
- **Clubs**: `clubs`, `club_members`, `club_membership_requests`, `club_announcements`, `club_invitations`
- **Challenges & Events**: `challenges`, `challenge_participants`, `challenge_activity_records`, `events`, `registrations`
- **Notifications & AI**: `notifications`, `ai_fitness_analyses`

Note: `kinetra_test_db` is created as an isolated clone of the `kinetra_db` schema (plus `009_organizer_platform.sql` tables if needed) for automated database & API tests, never altering `kinetra_db`.
