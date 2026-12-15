package com.kinetra.app.community.data

import com.kinetra.app.community.model.*
import com.kinetra.app.data.BaseResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface CommunityApi {

    // Activities Sync & Listing
    @POST("activity_sync.php")
    suspend fun syncActivity(
        @Body request: ActivitySyncRequest
    ): Response<ActivitySyncResponse>

    @POST("activity_live_batch.php")
    suspend fun sendLiveActivityBatch(
        @Body request: ActivityLiveBatchRequest
    ): Response<ActivityLiveBatchResponse>

    @GET("activities_get.php")
    suspend fun getMyActivities(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ActivitiesListResponse>

    // Clubs
    @GET("clubs_list.php")
    suspend fun getClubs(
        @Query("tab") tab: String = "discover",
        @Query("category") category: String = "All",
        @Query("q") query: String = "",
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ClubsListResponse>

    @POST("club_create.php")
    suspend fun createClub(
        @Body request: ClubCreateRequest
    ): Response<ClubCreateResponse>

    @POST("club_update.php")
    suspend fun updateClub(
        @Body request: ClubUpdateRequest
    ): Response<BaseResponse>

    @GET("club_details.php")
    suspend fun getClubDetails(
        @Query("club_id") clubId: Int
    ): Response<ClubDetailsResponse>

    @POST("club_membership.php")
    suspend fun manageClubMembership(
        @Body request: ClubMembershipRequest
    ): Response<ClubMembershipResponse>

    // Social Feed & Interactions
    @GET("community_feed.php")
    suspend fun getFeed(
        @Query("scope") scope: String = "all",
        @Query("club_id") clubId: Int = 0,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 15
    ): Response<FeedResponse>

    @POST("activity_share.php")
    suspend fun shareActivity(
        @Body request: ShareActivityRequest
    ): Response<ShareResponse>

    @POST("activity_react.php")
    suspend fun reactToShare(
        @Body request: ReactRequest
    ): Response<ReactResponse>

    @GET("activity_comments.php")
    suspend fun getComments(
        @Query("share_id") shareId: Int,
        @Query("page") page: Int = 1
    ): Response<CommentsResponse>

    @POST("activity_comments.php")
    suspend fun postOrDeleteComment(
        @Body request: CommentPostRequest
    ): Response<CommentPostResponse>

    // Leaderboards
    @GET("leaderboard_get.php")
    suspend fun getLeaderboard(
        @Query("scope") scope: String = "global",
        @Query("period") period: String = "weekly",
        @Query("sport") sport: String = "running",
        @Query("club_id") clubId: Int = 0,
        @Query("college_name") collegeName: String = "",
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 25
    ): Response<LeaderboardResponse>

    // Challenges
    @GET("challenges_list.php")
    suspend fun getChallenges(
        @Query("filter") filter: String = "all",
        @Query("sport") sport: String = "All",
        @Query("club_id") clubId: Int = 0,
        @Query("page") page: Int = 1
    ): Response<ChallengesListResponse>

    @POST("challenge_create.php")
    suspend fun createChallenge(
        @Body request: ChallengeCreateRequest
    ): Response<ChallengeCreateResponse>

    @GET("challenge_details.php")
    suspend fun getChallengeDetails(
        @Query("challenge_id") challengeId: Int
    ): Response<ChallengeDetailsResponse>

    @POST("challenge_join.php")
    suspend fun joinOrLeaveChallenge(
        @Body request: ChallengeJoinRequest
    ): Response<ChallengeJoinResponse>

    // Community Athlete Profile, College Verification, Preferences & Safety
    @GET("community_profile.php")
    suspend fun getAthleteProfile(
        @Query("user_id") userId: Int
    ): Response<AthleteProfileResponse>

    @POST("community_profile.php")
    suspend fun updateCommunityPrefs(
        @Body request: UpdateCommunityPrefsRequest
    ): Response<UpdateCommunityPrefsResponse>

    @GET("community_social.php")
    suspend fun getConnections(
        @Query("tab") tab: String = "discover",
        @Query("q") query: String = ""
    ): Response<ConnectionsListResponse>

    @POST("community_social.php")
    suspend fun performSocialAction(
        @Body request: SocialActionRequest
    ): Response<BaseResponse>

    @POST("community_social.php")
    suspend fun performConnectionAction(
        @Body request: SocialActionRequest
    ): Response<ConnectionActionResponse>

    // Events integration
    @GET("events_list.php")
    suspend fun getEvents(): Response<EventsListResponse>

    @POST("event_register.php")
    suspend fun registerForEvent(
        @Body request: EventRegisterRequest
    ): Response<EventRegisterResponse>

    // AI Fitness Intelligence
    @GET("ai_fitness_analysis.php")
    suspend fun getAiAnalysisHistory(): Response<AiFitnessAnalysisResponse>

    @POST("ai_fitness_analysis.php")
    suspend fun generateAiAnalysis(
        @Body request: AiAnalysisRequest
    ): Response<AiFitnessAnalysisResponse>

    @GET("ai_cycling_demo.php")
    suspend fun getCyclingDemoAnalysis(): Response<CyclingDemoApiResponse>
}
