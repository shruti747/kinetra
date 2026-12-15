package com.kinetra.app.community.repository

import com.kinetra.app.community.model.*
import com.kinetra.app.data.BaseResponse
import com.kinetra.app.data.RetrofitClient
import com.kinetra.app.data.SessionManager
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.WorkoutSession
import com.kinetra.app.tracking.repository.WorkoutRepository
import com.kinetra.app.wearable.WearableBrand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CommunityRepository {

    private val api get() = RetrofitClient.communityApi

    private fun extractErrorMessage(response: Response<*>): String {
        return try {
            val errBody = response.errorBody()?.string()
            if (!errBody.isNullOrBlank()) {
                val json = JSONObject(errBody)
                json.optString("message", "Request failed (${response.code()})")
            } else {
                "Request failed (${response.code()})"
            }
        } catch (_: Exception) {
            "Network error (${response.code()})"
        }
    }

    private suspend fun <T> safeCall(call: suspend () -> Response<T>): Result<T> = withContext(Dispatchers.IO) {
        if (!SessionManager.isAuthenticated()) {
            return@withContext Result.failure(IllegalStateException("Please sign in to access KINETRA Community."))
        }
        try {
            val response = call()
            if (response.code() == 401) {
                return@withContext Result.failure(IllegalStateException("Session expired. Please sign in again."))
            }
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body)
            } else {
                Result.failure(IllegalStateException(extractErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to connect to KINETRA server."))
        }
    }

    suspend fun syncWorkoutSession(session: WorkoutSession): Result<ActivitySyncResponse> {
        if (session.durationSeconds < 30 || session.distanceMeters <= 0.0) {
            return Result.failure(IllegalArgumentException("Only workouts with >= 30s and valid distance sync to challenges/leaderboards."))
        }
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val startedStr = sdf.format(Date(if (session.startTimeMillis > 0) session.startTimeMillis else System.currentTimeMillis() - session.durationSeconds * 1000))
        val endedStr = sdf.format(Date(if (session.endTimeMillis > 0) session.endTimeMillis else System.currentTimeMillis()))

        val source = when {
            session.sourceType == "manual" -> "manual"
            session.wearableBrand == WearableBrand.PHONE_FALLBACK -> "gps_estimate"
            else -> "wearable_import"
        }
        val actType = when (session.activityType) {
            ActivityType.RUNNING -> "running"
            ActivityType.WALKING -> "walking"
            ActivityType.CYCLING -> "cycling"
            ActivityType.GENERAL_WORKOUT, ActivityType.INDOOR_WORKOUT -> "general_workout"
            ActivityType.SWIMMING -> "swimming"
        }

        val req = ActivitySyncRequest(
            client_session_id = session.id,
            activity_type = actType,
            distance_km = session.distanceMeters / 1000.0,
            duration_seconds = session.durationSeconds,
            average_pace = session.averagePaceFormatted,
            source = source,
            started_at = startedStr,
            ended_at = endedStr,
            device_provider = session.wearableBrand.displayName,
            average_heart_rate = session.averageHeartRate,
            verified_steps = session.steps,
            calories_burned = session.caloriesBurned,
            average_speed_kmh = session.averageSpeedKmh.toDouble()
        )

        val result = safeCall { api.syncActivity(req) }
        result.getOrNull()?.let { res ->
            if (res.success && res.activity_id != null) {
                WorkoutRepository.markWorkoutSynced(session.id, res.activity_id)
            }
        }
        return result
    }

    suspend fun syncPendingWorkouts() {
        if (!SessionManager.isAuthenticated()) return
        val unsynced = WorkoutRepository.workouts.value.filter { !it.isSyncedToBackend && it.durationSeconds >= 30 && it.distanceMeters > 0 }
        for (session in unsynced) {
            syncWorkoutSession(session)
        }
    }

    suspend fun getMyActivities(page: Int = 1): Result<ActivitiesListResponse> =
        safeCall { api.getMyActivities(page = page) }

    // Clubs
    suspend fun getClubs(tab: String, category: String = "All", query: String = "", page: Int = 1): Result<ClubsListResponse> =
        safeCall { api.getClubs(tab = tab, category = category, query = query, page = page) }

    suspend fun createClub(request: ClubCreateRequest): Result<ClubCreateResponse> =
        safeCall { api.createClub(request) }

    suspend fun updateClub(request: ClubUpdateRequest): Result<BaseResponse> =
        safeCall { api.updateClub(request) }

    suspend fun getClubDetails(clubId: Int): Result<ClubDetailsResponse> =
        safeCall { api.getClubDetails(clubId) }

    suspend fun manageClubMembership(request: ClubMembershipRequest): Result<ClubMembershipResponse> =
        safeCall { api.manageClubMembership(request) }

    // Feed, Share, Reactions, Comments
    suspend fun getFeed(scope: String = "all", clubId: Int = 0, page: Int = 1): Result<FeedResponse> =
        safeCall { api.getFeed(scope = scope, clubId = clubId, page = page) }

    suspend fun shareActivity(request: ShareActivityRequest): Result<ShareResponse> =
        safeCall { api.shareActivity(request) }

    suspend fun reactToShare(shareId: Int, reactionType: String = "kudos"): Result<ReactResponse> =
        safeCall { api.reactToShare(ReactRequest(share_id = shareId, reaction_type = reactionType)) }

    suspend fun getComments(shareId: Int): Result<CommentsResponse> =
        safeCall { api.getComments(shareId = shareId) }

    suspend fun postComment(shareId: Int, text: String): Result<CommentPostResponse> =
        safeCall { api.postOrDeleteComment(CommentPostRequest(action = "add", share_id = shareId, comment_text = text)) }

    suspend fun deleteComment(commentId: Int): Result<CommentPostResponse> =
        safeCall { api.postOrDeleteComment(CommentPostRequest(action = "delete", comment_id = commentId)) }

    // Leaderboards
    suspend fun getLeaderboard(
        scope: String,
        period: String,
        sport: String,
        clubId: Int = 0,
        collegeName: String = "",
        page: Int = 1
    ): Result<LeaderboardResponse> = safeCall {
        api.getLeaderboard(scope = scope, period = period, sport = sport, clubId = clubId, collegeName = collegeName, page = page)
    }

    // Challenges
    suspend fun getChallenges(filter: String = "all", sport: String = "All", clubId: Int = 0): Result<ChallengesListResponse> =
        safeCall { api.getChallenges(filter = filter, sport = sport, clubId = clubId) }

    suspend fun createChallenge(request: ChallengeCreateRequest): Result<ChallengeCreateResponse> =
        safeCall { api.createChallenge(request) }

    suspend fun getChallengeDetails(challengeId: Int): Result<ChallengeDetailsResponse> =
        safeCall { api.getChallengeDetails(challengeId) }

    suspend fun joinOrLeaveChallenge(request: ChallengeJoinRequest): Result<ChallengeJoinResponse> =
        safeCall { api.joinOrLeaveChallenge(request) }

    // Athlete Community Profile & Safety
    suspend fun getAthleteProfile(userId: Int): Result<AthleteProfileResponse> =
        safeCall { api.getAthleteProfile(userId) }

    suspend fun updateCommunityPrefs(request: UpdateCommunityPrefsRequest): Result<UpdateCommunityPrefsResponse> =
        safeCall { api.updateCommunityPrefs(request) }

    suspend fun getConnections(tab: String = "discover", query: String = ""): Result<ConnectionsListResponse> =
        safeCall { api.getConnections(tab, query) }

    suspend fun performSocialAction(request: SocialActionRequest): Result<BaseResponse> =
        safeCall { api.performSocialAction(request) }

    suspend fun performConnectionAction(request: SocialActionRequest): Result<ConnectionActionResponse> =
        safeCall { api.performConnectionAction(request) }

    suspend fun getEvents(): Result<EventsListResponse> =
        safeCall { api.getEvents() }
}
