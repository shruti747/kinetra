package com.kinetra.app.community.model

import com.kinetra.app.data.BaseResponse

enum class ClubCategory(val apiValue: String, val iconKey: String) {
    ALL("All", "all"),
    RUNNING("Running", "run"),
    WALKING("Walking", "walk"),
    CYCLING("Cycling", "bike"),
    SWIMMING("Swimming", "swim"),
    GENERAL_FITNESS("General Fitness", "fitness"),
    MULTI_SPORT("Multi-Sport", "multisport"),
    COLLEGE_SPORTS("College Sports", "college");

    companion object {
        val creatableCategories: List<ClubCategory> = entries.filter { it != ALL }

        fun fromApi(value: String?): ClubCategory {
            return entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: RUNNING
        }
    }
}

enum class ShareVisibility(val apiValue: String, val label: String, val description: String) {
    PRIVATE("private", "Only Me", "Stored privately in your logbook"),
    FRIENDS("friends", "Followers & Friends", "Visible to athletes who follow you"),
    CLUB("club", "Selected Club", "Visible only to members of a chosen club"),
    PUBLIC("public", "Public Community", "Visible in the KINETRA Community feed");

    companion object {
        fun fromApi(value: String?): ShareVisibility =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: PRIVATE
    }
}

// ==========================================
// CLUBS DTOs
// ==========================================

data class ClubDto(
    val id: Int,
    val name: String,
    val description: String,
    val category: String,
    val image_url: String? = null,
    val icon_key: String = "run",
    val visibility: String = "public",
    val invite_code: String? = null,
    val college_name: String? = null,
    val location: String? = null,
    val state: String? = null,
    val city: String? = null,
    val creator_id: Int = 0,
    val creator_name: String = "",
    val member_count: Int = 1,
    val membership_status: String = "none", // none | pending | member | moderator | admin
    val created_at: String = ""
) {
    val isMember: Boolean
        get() = membership_status in listOf("member", "moderator", "admin")
    val isAdmin: Boolean
        get() = membership_status == "admin"
    val isModeratorOrAdmin: Boolean
        get() = membership_status in listOf("moderator", "admin")
    val isPending: Boolean
        get() = membership_status == "pending"
    val isPrivate: Boolean
        get() = visibility.equals("private", ignoreCase = true)
}

data class ClubMemberDto(
    val user_id: Int,
    val name: String,
    val profile_photo: String? = null,
    val location: String? = null,
    val role: String = "member",
    val college_name: String? = null,
    val college_verification_status: String = "none",
    val joined_at: String = ""
)

data class ClubRequestDto(
    val request_id: Int,
    val user_id: Int,
    val user_name: String,
    val profile_photo: String? = null,
    val location: String? = null,
    val college_name: String? = null,
    val college_verification_status: String = "none",
    val message: String? = null,
    val created_at: String = ""
)

data class ClubsListResponse(
    val success: Boolean,
    val page: Int = 1,
    val clubs: List<ClubDto> = emptyList(),
    val message: String? = null
)

data class ClubChallengeSummaryDto(
    val id: Int,
    val title: String,
    val description: String,
    val sport_category: String,
    val goal_metric: String,
    val target_value: Double,
    val end_date: String,
    val participant_count: Int,
    val is_joined: Boolean,
    val my_progress: Double
)

data class ClubAnnouncementDto(
    val id: Int,
    val title: String,
    val message: String,
    val author_id: Int = 0,
    val author_name: String = "",
    val created_at: String = ""
)

data class ClubActivitySummaryDto(
    val total_workouts: Int = 0,
    val total_distance_km: Double = 0.0,
    val total_minutes: Int = 0,
    val active_members: Int = 0
)

data class ClubInvitableConnectionDto(
    val user_id: Int,
    val name: String,
    val profile_photo: String? = null,
    val preferred_sports: String? = null
)

data class ClubPendingInviteDto(
    val invitation_id: Int,
    val inviter_name: String,
    val created_at: String = ""
)

data class ClubDetailsResponse(
    val success: Boolean,
    val club: ClubDto? = null,
    val members: List<ClubMemberDto> = emptyList(),
    val pending_requests: List<ClubRequestDto> = emptyList(),
    val challenges: List<ClubChallengeSummaryDto> = emptyList(),
    val announcements: List<ClubAnnouncementDto> = emptyList(),
    val activity_summary: ClubActivitySummaryDto? = null,
    val invitable_connections: List<ClubInvitableConnectionDto> = emptyList(),
    val my_pending_invite: ClubPendingInviteDto? = null,
    val message: String? = null
)

data class ClubCreateRequest(
    val name: String,
    val description: String,
    val category: String,
    val visibility: String,
    val icon_key: String,
    val image_url: String = "",
    val college_name: String = "",
    val location: String = "",
    val state: String = "",
    val city: String = ""
)

data class ClubCreateResponse(
    val success: Boolean,
    val message: String? = null,
    val club: ClubDto? = null
)

data class ClubUpdateRequest(
    val club_id: Int,
    val action: String = "edit", // edit | archive
    val name: String? = null,
    val description: String? = null,
    val category: String? = null,
    val visibility: String? = null,
    val icon_key: String? = null,
    val college_name: String? = null,
    val location: String? = null
)

data class ClubMembershipRequest(
    val club_id: Int,
    val action: String, // join | request | leave | approve_request | reject_request | promote_moderator | demote_member | remove_member | invite_connection | accept_invite | decline_invite | post_announcement
    val invite_code: String? = null,
    val message: String? = null,
    val title: String? = null,
    val request_id: Int? = null,
    val target_user_id: Int? = null
)

data class ClubMembershipResponse(
    val success: Boolean,
    val message: String? = null,
    val membership_status: String? = null
)

// ==========================================
// ACTIVITY SYNC & SOCIAL FEED DTOs
// ==========================================

data class ActivitySyncRequest(
    val client_session_id: String,
    val activity_type: String,
    val distance_km: Double,
    val duration_seconds: Long,
    val average_pace: String,
    val source: String = "gps_estimate",
    val started_at: String,
    val ended_at: String,
    val device_provider: String,
    val average_heart_rate: Int? = null,
    val verified_steps: Int? = null,
    val calories_burned: Int? = null,
    val average_speed_kmh: Double? = null,
    val event_id: Int? = null
)

data class LiveGpsPointDto(
    val latitude: Double,
    val longitude: Double,
    val altitude_meters: Double? = null,
    val accuracy_meters: Float? = null,
    val speed_mps: Float? = null,
    val recorded_at: String
)

data class ActivityLiveBatchRequest(
    val client_session_id: String,
    val action: String, // start | batch | pause | resume | finish | discard
    val sequence_number: Int,
    val activity_type: String,
    val distance_km: Double,
    val duration_seconds: Long,
    val current_speed_kmh: Double = 0.0,
    val average_speed_kmh: Double = 0.0,
    val current_pace: String? = null,
    val average_pace: String? = null,
    val source: String = "gps_estimate",
    val device_provider: String = "Phone GPS & Sensors",
    val average_heart_rate: Int? = null,
    val verified_steps: Int? = null,
    val calories_burned: Int? = null,
    val event_id: Int? = null,
    val started_at: String,
    val ended_at: String? = null,
    val points: List<LiveGpsPointDto> = emptyList()
)

data class ActivityLiveBatchResponse(
    val success: Boolean,
    val message: String? = null,
    val duplicate_ignored: Boolean = false,
    val client_session_id: String? = null,
    val status: String? = null,
    val last_sequence_number: Int = 0,
    val activity_id: Int? = null,
    val verification_status: String? = null,
    val verified_distance_km: Double? = null,
    val completed_challenges: List<String> = emptyList()
)

data class ActivitySyncResponse(
    val success: Boolean,
    val message: String? = null,
    val activity_id: Int? = null,
    val verification_status: String? = null,
    val completed_challenges: List<String> = emptyList()
)

data class BackendActivityDto(
    val id: Int,
    val client_session_id: String? = null,
    val activity_type: String,
    val distance_km: Double,
    val duration_seconds: Long,
    val average_pace: String? = null,
    val average_speed_kmh: Double = 0.0,
    val source: String,
    val verification_status: String,
    val device_provider: String? = null,
    val average_heart_rate: Int? = null,
    val verified_steps: Int? = null,
    val calories_burned: Int? = null,
    val activity_date: String,
    val event_id: Int? = null,
    val share_id: Int? = null,
    val shared_visibility: String? = null
)

data class ActivitySummaryDto(
    val total_activities: Int = 0,
    val total_distance_km: Double = 0.0,
    val total_duration_seconds: Long = 0L,
    val walking_distance_km: Double = 0.0,
    val running_distance_km: Double = 0.0,
    val cycling_distance_km: Double = 0.0,
    val weekly_distance_km: Double = 0.0,
    val monthly_distance_km: Double = 0.0,
    val longest_distance_km: Double = 0.0,
    val longest_duration_seconds: Long = 0L
)

data class ActivitiesListResponse(
    val success: Boolean,
    val page: Int = 1,
    val activities: List<BackendActivityDto> = emptyList(),
    val summary: ActivitySummaryDto? = null,
    val message: String? = null
)

data class FeedItemDto(
    val share_id: Int,
    val activity_id: Int,
    val user_id: Int,
    val user_name: String,
    val user_photo: String? = null,
    val user_location: String? = null,
    val college_name: String? = null,
    val college_verification_status: String = "none",
    val club_id: Int? = null,
    val club_name: String? = null,
    val visibility: String = "public",
    val caption: String? = null,
    val achievement_badge: String? = null,
    val activity_type: String,
    val distance_km: Double,
    val duration_seconds: Long,
    val average_pace: String? = null,
    val average_speed_kmh: Double = 0.0,
    val average_heart_rate: Int? = null,
    val calories_burned: Int? = null,
    val verified_steps: Int? = null,
    val activity_date: String,
    val shared_at: String,
    val kudos_count: Int = 0,
    val comment_count: Int = 0,
    val has_kudos: Boolean = false,
    val my_reaction: String? = null
)

data class FeedResponse(
    val success: Boolean,
    val page: Int = 1,
    val feed: List<FeedItemDto> = emptyList(),
    val message: String? = null
)

data class ShareActivityRequest(
    val action: String = "share", // share | update_visibility | remove
    val activity_id: Int? = null,
    val share_id: Int? = null,
    val club_id: Int? = null,
    val visibility: String = "public",
    val caption: String = "",
    val achievement_badge: String = ""
)

data class ShareResponse(
    val success: Boolean,
    val message: String? = null,
    val share_id: Int? = null,
    val visibility: String? = null
)

data class ReactRequest(
    val share_id: Int,
    val reaction_type: String = "kudos"
)

data class ReactResponse(
    val success: Boolean,
    val share_id: Int = 0,
    val kudos_count: Int = 0,
    val has_kudos: Boolean = false,
    val my_reaction: String? = null,
    val message: String? = null
)

data class CommentDto(
    val id: Int,
    val share_id: Int,
    val user_id: Int,
    val user_name: String,
    val user_photo: String? = null,
    val comment_text: String,
    val created_at: String
)

data class ReactionDto(
    val user_id: Int,
    val user_name: String,
    val reaction_type: String
)

data class CommentsResponse(
    val success: Boolean,
    val comments: List<CommentDto> = emptyList(),
    val reactions: List<ReactionDto> = emptyList(),
    val message: String? = null
)

data class CommentPostRequest(
    val action: String = "add", // add | delete
    val share_id: Int? = null,
    val comment_id: Int? = null,
    val comment_text: String? = null
)

data class CommentPostResponse(
    val success: Boolean,
    val comment: CommentDto? = null,
    val message: String? = null
)

// ==========================================
// LEADERBOARD DTOs
// ==========================================

data class LeaderboardEntryDto(
    val rank: Int,
    val user_id: Int,
    val user_name: String,
    val user_photo: String? = null,
    val location: String? = null,
    val college_name: String? = null,
    val college_verification_status: String = "none",
    val total_distance_km: Double = 0.0,
    val total_duration_seconds: Long = 0L,
    val workouts_count: Int = 0,
    val average_speed_kmh: Double? = null,
    val verified_steps: Int? = null,
    val best_pace: String? = null,
    val rank_change: Int? = null,
    val is_current_user: Boolean = false
)

data class LeaderboardResponse(
    val success: Boolean,
    val scope: String = "global",
    val period: String = "weekly",
    val sport: String = "running",
    val window_start: String? = null,
    val window_end: String? = null,
    val page: Int = 1,
    val entries: List<LeaderboardEntryDto> = emptyList(),
    val message: String? = null
)

// ==========================================
// CHALLENGES DTOs
// ==========================================

data class ChallengeDto(
    val id: Int,
    val title: String,
    val description: String,
    val sport_category: String,
    val challenge_type: String, // individual | club | team | college
    val goal_metric: String, // distance_km | workouts_count | active_minutes
    val target_value: Double,
    val start_date: String,
    val end_date: String,
    val days_remaining: Int = 0,
    val creator_name: String = "KINETRA Official",
    val club_id: Int? = null,
    val club_name: String? = null,
    val event_id: Int? = null,
    val event_title: String? = null,
    val college_name: String? = null,
    val visibility: String = "public",
    val reward_badge: String? = null,
    val participant_count: Int = 0,
    val is_joined: Boolean = false,
    val my_progress: Double = 0.0,
    val is_completed: Boolean = false,
    val completed_at: String? = null
) {
    val progressFraction: Float
        get() = if (target_value > 0.0) (my_progress / target_value).toFloat().coerceIn(0f, 1f) else 0f
}

data class ChallengesListResponse(
    val success: Boolean,
    val page: Int = 1,
    val challenges: List<ChallengeDto> = emptyList(),
    val message: String? = null
)

data class ChallengeLeaderboardEntryDto(
    val rank: Int,
    val user_id: Int,
    val user_name: String,
    val user_photo: String? = null,
    val college_name: String? = null,
    val college_verification_status: String = "none",
    val progress: Double = 0.0,
    val is_completed: Boolean = false,
    val is_current_user: Boolean = false
)

data class ChallengeContributionDto(
    val activity_id: Int,
    val activity_type: String,
    val distance_km: Double,
    val duration_seconds: Long,
    val contributed_value: Double,
    val activity_date: String
)

data class ChallengeDetailsResponse(
    val success: Boolean,
    val challenge: ChallengeDto? = null,
    val leaderboard: List<ChallengeLeaderboardEntryDto> = emptyList(),
    val my_contributions: List<ChallengeContributionDto> = emptyList(),
    val message: String? = null
)

data class ChallengeCreateRequest(
    val title: String,
    val description: String,
    val sport_category: String,
    val challenge_type: String,
    val goal_metric: String,
    val target_value: Double,
    val duration_days: Int = 30,
    val club_id: Int? = null,
    val event_id: Int? = null,
    val college_name: String = "",
    val reward_badge: String = ""
)

data class ChallengeCreateResponse(
    val success: Boolean,
    val message: String? = null,
    val challenge_id: Int? = null
)

data class ChallengeJoinRequest(
    val challenge_id: Int,
    val action: String = "join", // join | leave
    val college_name: String? = null,
    val team_name: String? = null
)

data class ChallengeJoinResponse(
    val success: Boolean,
    val message: String? = null,
    val is_joined: Boolean = false,
    val my_progress: Double = 0.0,
    val is_completed: Boolean = false
)

// ==========================================
// ATHLETE COMMUNITY PROFILE & SAFETY DTOs
// ==========================================

data class AthleteClubSummaryDto(
    val id: Int,
    val name: String,
    val category: String,
    val role: String
)

data class CommunityPrefsDto(
    val default_activity_visibility: String = "private",
    val notify_club_requests: Boolean = true,
    val notify_social_interactions: Boolean = true,
    val notify_challenges: Boolean = true,
    val notify_leaderboard: Boolean = true
)

data class AthleteAchievementDto(
    val id: Int,
    val title: String,
    val badge: String = "Challenge Finisher",
    val completed_at: String = ""
)

data class AthleteSharedActivityDto(
    val share_id: Int,
    val activity_id: Int,
    val visibility: String = "public",
    val caption: String? = null,
    val achievement_badge: String? = null,
    val activity_type: String = "running",
    val distance_km: Double = 0.0,
    val duration_seconds: Long = 0L,
    val average_pace: String? = null,
    val activity_date: String = "",
    val kudos_count: Int = 0,
    val comment_count: Int = 0
)

data class ConnectionAthleteDto(
    val connection_id: Int? = null,
    val user_id: Int,
    val name: String,
    val profile_photo: String? = null,
    val location: String? = null,
    val preferred_sports: String? = null,
    val college_name: String? = null,
    val connection_status: String = "none", // none | pending_sent | pending_received | connected | self
    val connections_count: Int = 0,
    val workouts_count: Int = 0,
    val timestamp: String? = null
)

data class ConnectionsListResponse(
    val success: Boolean,
    val tab: String = "discover",
    val pending_received_count: Int = 0,
    val athletes: List<ConnectionAthleteDto> = emptyList(),
    val message: String? = null
)

data class ConnectionActionResponse(
    val success: Boolean,
    val message: String? = null,
    val connection_status: String? = null,
    val connection_id: Int? = null
)

data class AthleteProfileDto(
    val user_id: Int,
    val name: String,
    val bio: String? = null,
    val location: String? = null,
    val preferred_sports: String? = null,
    val profile_photo: String? = null,
    val college_name: String? = null,
    val college_verification_status: String = "none", // none | self_reported | verified
    val college_domain: String? = null,
    val followers_count: Int = 0,
    val following_count: Int = 0,
    val connections_count: Int = 0,
    val connection_status: String = "none",
    val connection_id: Int? = null,
    val is_following: Boolean = false,
    val is_self: Boolean = false,
    val validated_workouts_count: Int = 0,
    val validated_total_km: Double = 0.0,
    val clubs: List<AthleteClubSummaryDto> = emptyList(),
    val achievements: List<AthleteAchievementDto> = emptyList(),
    val shared_activities: List<AthleteSharedActivityDto> = emptyList(),
    val preferences: CommunityPrefsDto? = null
)

data class AthleteProfileResponse(
    val success: Boolean,
    val athlete: AthleteProfileDto? = null,
    val message: String? = null
)

data class UpdateCommunityPrefsRequest(
    val college_name: String? = null,
    val default_activity_visibility: String? = null,
    val notify_club_requests: Boolean? = null,
    val notify_social_interactions: Boolean? = null,
    val notify_challenges: Boolean? = null,
    val notify_leaderboard: Boolean? = null
)

data class UpdateCommunityPrefsResponse(
    val success: Boolean,
    val message: String? = null,
    val college_name: String? = null,
    val college_verification_status: String = "none",
    val college_domain: String? = null,
    val default_activity_visibility: String = "private"
)

data class SocialActionRequest(
    val action: String, // request_connection | accept_connection | decline_connection | cancel_connection | remove_connection | follow | unfollow | block | unblock | report
    val target_user_id: Int? = null,
    val connection_id: Int? = null,
    val target_type: String? = null,
    val target_id: Int? = null,
    val reason: String? = null
)

data class EventDto(
    val id: Int,
    val title: String,
    val sport: String,
    val status: String = "published",
    val description: String? = null,
    val event_date: String,
    val event_time: String? = null,
    val venue: String,
    val locality: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distance_km: Double? = null,
    val entry_fee: Double = 0.0,
    val is_registered: Boolean = false,
    val registration_status: String? = null,
    val linked_challenge_id: Int? = null,
    val linked_challenge_title: String? = null
)

data class EventRegisterRequest(
    val event_id: Int
)

data class EventRegisterResponse(
    val success: Boolean,
    val already_registered: Boolean = false,
    val message: String? = null,
    val registration_id: Int? = null,
    val registration_reference: String? = null,
    val event_id: Int? = null
)

// ==========================================
// AI FITNESS INTELLIGENCE DTOs
// ==========================================

data class AiAnalysisRequest(
    val analysis_type: String = "comprehensive",
    val force_refresh: Boolean = false
)

data class AiAnalyzedDataSummary(
    val total_weekly_km: Double = 0.0,
    val previous_weekly_km: Double = 0.0,
    val weekly_change_percent: Double? = null,
    val weekly_activities_count: Int = 0,
    val total_monthly_km: Double = 0.0,
    val previous_monthly_km: Double = 0.0,
    val monthly_change_percent: Double? = null,
    val monthly_activities_count: Int = 0,
    val consistency_label: String = "",
    val data_sufficiency: String = "insufficient"
)

data class AiSuggestedGoals(
    val weekly_distance_km: Double? = null,
    val monthly_distance_km: Double? = null,
    val weekly_sessions_target: Int? = null,
    val sport_focus_note: String = ""
)

data class AiFitnessAnalysisDto(
    val analysis_type: String = "comprehensive",
    val analysis_period: String = "Last 30 days",
    val data_sufficiency: String = "insufficient",
    val analyzed_data_summary: AiAnalyzedDataSummary? = null,
    val weekly_analysis: String = "",
    val monthly_analysis: String = "",
    val performance_improvements: List<String> = emptyList(),
    val areas_to_improve: List<String> = emptyList(),
    val personalized_recommendations: List<String> = emptyList(),
    val heart_rate_insights: String = "",
    val suggested_goals: AiSuggestedGoals? = null,
    val data_limitations: List<String> = emptyList(),
    val model_used: String = "",
    val generated_at: String = "",
    val cached: Boolean = false
)

data class AiHistoryItemDto(
    val id: Int,
    val analysis_type: String,
    val analysis_period: String,
    val model_used: String,
    val created_at: String,
    val analysis: AiFitnessAnalysisDto
)

data class AiFitnessAnalysisResponse(
    val success: Boolean,
    val cached: Boolean = false,
    val migration_pending: Boolean = false,
    val latest: AiFitnessAnalysisDto? = null,
    val latest_created_at: String? = null,
    val analysis: AiFitnessAnalysisDto? = null,
    val history: List<AiHistoryItemDto> = emptyList(),
    val message: String? = null
)

data class EventsListResponse(
    val success: Boolean,
    val events: List<EventDto> = emptyList(),
    val message: String? = null
)

data class CyclingDemoOverviewDto(
    val total_distance_km: Double = 0.0,
    val total_rides: Int = 0,
    val total_duration_seconds: Int = 0,
    val average_speed_kmh: Double = 0.0,
    val weekly_distance_km: Double = 0.0,
    val average_ride_duration_seconds: Int = 0,
    val average_pace: String = "0'00\""
)

data class CyclingDemoWeekSummaryDto(
    val week_label: String = "",
    val distance_km: Double = 0.0,
    val rides_count: Int = 0,
    val average_speed_kmh: Double = 0.0,
    val duration_seconds: Int = 0
)

data class CyclingDemoRideDto(
    val week_label: String = "",
    val activity_date: String = "",
    val distance_km: Double = 0.0,
    val duration_seconds: Int = 0,
    val average_speed_kmh: Double = 0.0,
    val average_pace: String = "0'00\"",
    val illustrative_heart_rate_bpm: Int? = null
)

data class CyclingDemoDto(
    val is_demo: Boolean = true,
    val demo_title: String = "CYCLING DEMO ANALYSIS",
    val demo_banner: String = "DEMO DATA – NOT REAL USER ACTIVITY",
    val demo_disclaimer: String = "Illustrative sample data – not actual user activity.",
    val overview: CyclingDemoOverviewDto = CyclingDemoOverviewDto(),
    val weekly_breakdown: List<CyclingDemoWeekSummaryDto> = emptyList(),
    val sample_rides: List<CyclingDemoRideDto> = emptyList(),
    val analysis_techniques: List<String> = emptyList(),
    val analysis: AiFitnessAnalysisDto
)

data class CyclingDemoApiResponse(
    val success: Boolean,
    val demo: CyclingDemoDto? = null,
    val message: String? = null
)
