package com.kinetra.app.community.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetra.app.community.model.*
import com.kinetra.app.community.repository.CommunityRepository
import com.kinetra.app.data.SessionManager
import com.kinetra.app.tracking.model.WorkoutSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CommunitySection(val label: String) {
    FEED("Feed"),
    CONNECTIONS("Connections"),
    CLUBS("Clubs"),
    LEADERBOARDS("Rankings"),
    CHALLENGES("Challenges"),
    COLLEGE("College")
}

data class CommunityUiState(
    val activeSection: CommunitySection = CommunitySection.FEED,

    // Feed
    val feedScope: String = "all", // all | friends | mine
    val feedItems: List<FeedItemDto> = emptyList(),
    val feedPage: Int = 1,
    val feedLoading: Boolean = false,
    val myActivities: List<BackendActivityDto> = emptyList(),

    // Clubs
    val clubsTab: String = "discover", // discover | my
    val clubCategory: ClubCategory = ClubCategory.ALL,
    val clubSearchQuery: String = "",
    val discoverClubs: List<ClubDto> = emptyList(),
    val myClubs: List<ClubDto> = emptyList(),
    val clubsLoading: Boolean = false,

    // Selected Club Details
    val selectedClubDetails: ClubDetailsResponse? = null,
    val clubFeed: List<FeedItemDto> = emptyList(),
    val clubLeaderboard: List<LeaderboardEntryDto> = emptyList(),
    val clubDetailsLoading: Boolean = false,

    // Selected Activity Detail & Comments
    val selectedFeedItem: FeedItemDto? = null,
    val comments: List<CommentDto> = emptyList(),
    val reactions: List<ReactionDto> = emptyList(),
    val commentsLoading: Boolean = false,

    // Leaderboards
    val leaderboardScope: String = "global", // global | club | friends | college
    val leaderboardPeriod: String = "weekly", // weekly | monthly
    val leaderboardSport: String = "running", // running | walking | cycling
    val leaderboardClubId: Int = 0,
    val leaderboardCollegeFilter: String = "",
    val leaderboardEntries: List<LeaderboardEntryDto> = emptyList(),
    val leaderboardLoading: Boolean = false,

    // Challenges
    val challengeFilter: String = "all", // all | joined | completed | club | college
    val challengeSport: String = "All",
    val challenges: List<ChallengeDto> = emptyList(),
    val challengesLoading: Boolean = false,
    val selectedChallengeDetails: ChallengeDetailsResponse? = null,
    val challengeDetailsLoading: Boolean = false,

    // Intercollege & Events
    val collegeEvents: List<EventDto> = emptyList(),

    // Athlete Community Profile & Self Preferences
    val selfProfile: AthleteProfileDto? = null,
    val inspectedAthlete: AthleteProfileDto? = null,
    val athleteLoading: Boolean = false,

    // Social Connections
    val connectionsTab: String = "discover", // discover | connections | received | sent
    val connectionSearchQuery: String = "",
    val connectionAthletes: List<ConnectionAthleteDto> = emptyList(),
    val pendingConnectionRequestsCount: Int = 0,
    val connectionsLoading: Boolean = false,

    // Messages
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isSubmitting: Boolean = false
)

class CommunityViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CommunityUiState())
    val uiState: StateFlow<CommunityUiState> = _uiState.asStateFlow()

    fun clearUserData() {
        _uiState.value = CommunityUiState()
    }

    fun dismissMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun selectSection(section: CommunitySection) {
        _uiState.update { it.copy(activeSection = section) }
        when (section) {
            CommunitySection.FEED -> loadFeed(refresh = true)
            CommunitySection.CONNECTIONS -> loadConnections()
            CommunitySection.CLUBS -> loadClubs()
            CommunitySection.LEADERBOARDS -> loadLeaderboard()
            CommunitySection.CHALLENGES -> loadChallenges()
            CommunitySection.COLLEGE -> {
                loadSelfProfile()
                loadChallenges(filterOverride = "college")
                loadCollegeEvents()
            }
        }
    }

    fun initializeCommunity() {
        if (!SessionManager.isAuthenticated()) return
        viewModelScope.launch {
            CommunityRepository.syncPendingWorkouts()
            loadSelfProfile()
            loadClubs(forceBoth = true)
            loadFeed(refresh = true)
        }
    }

    fun syncFinishedWorkout(session: WorkoutSession) {
        viewModelScope.launch {
            val res = CommunityRepository.syncWorkoutSession(session)
            res.getOrNull()?.let { sync ->
                if (sync.completed_challenges.isNotEmpty()) {
                    _uiState.update {
                        it.copy(statusMessage = "Completed challenge: ${sync.completed_challenges.joinToString()}")
                    }
                }
            }
        }
    }

    // ==========================================
    // FEED & SHARING
    // ==========================================

    fun setFeedScope(scope: String) {
        _uiState.update { it.copy(feedScope = scope) }
        loadFeed(refresh = true)
    }

    fun loadFeed(refresh: Boolean = false) {
        viewModelScope.launch {
            val nextPage = if (refresh) 1 else _uiState.value.feedPage + 1
            _uiState.update { it.copy(feedLoading = true, errorMessage = null) }
            val result = CommunityRepository.getFeed(scope = _uiState.value.feedScope, page = nextPage)
            result.fold(
                onSuccess = { res ->
                    val merged = if (refresh) res.feed else (_uiState.value.feedItems + res.feed).distinctBy { it.share_id }
                    _uiState.update { it.copy(feedItems = merged, feedPage = nextPage, feedLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(feedLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun loadMyActivitiesForSharing() {
        viewModelScope.launch {
            CommunityRepository.syncPendingWorkouts()
            CommunityRepository.getMyActivities().onSuccess { res ->
                _uiState.update { it.copy(myActivities = res.activities) }
            }
        }
    }

    fun shareActivity(
        activityId: Int,
        visibility: ShareVisibility,
        clubId: Int?,
        caption: String,
        badge: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val res = CommunityRepository.shareActivity(
                ShareActivityRequest(
                    action = "share",
                    activity_id = activityId,
                    club_id = clubId,
                    visibility = visibility.apiValue,
                    caption = caption,
                    achievement_badge = badge
                )
            )
            res.fold(
                onSuccess = {
                    _uiState.update { it.copy(isSubmitting = false, statusMessage = "Activity shared to ${visibility.label}.") }
                    loadFeed(refresh = true)
                    loadMyActivitiesForSharing()
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun removeSharedActivity(shareId: Int) {
        viewModelScope.launch {
            CommunityRepository.shareActivity(ShareActivityRequest(action = "remove", share_id = shareId)).fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            feedItems = state.feedItems.filterNot { it.share_id == shareId },
                            selectedFeedItem = if (state.selectedFeedItem?.share_id == shareId) null else state.selectedFeedItem,
                            statusMessage = "Shared post removed."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun updateShareVisibility(shareId: Int, visibility: ShareVisibility) {
        viewModelScope.launch {
            CommunityRepository.shareActivity(
                ShareActivityRequest(action = "update_visibility", share_id = shareId, visibility = visibility.apiValue)
            ).onSuccess {
                _uiState.update { state ->
                    state.copy(
                        feedItems = state.feedItems.map { if (it.share_id == shareId) it.copy(visibility = visibility.apiValue) else it },
                        statusMessage = "Visibility updated to ${visibility.label}."
                    )
                }
            }
        }
    }

    fun toggleReaction(shareId: Int, reactionType: String = "kudos") {
        viewModelScope.launch {
            CommunityRepository.reactToShare(shareId, reactionType).fold(
                onSuccess = { res ->
                    _uiState.update { state ->
                        val updatedFeed = state.feedItems.map { item ->
                            if (item.share_id == shareId) {
                                item.copy(
                                    kudos_count = res.kudos_count,
                                    has_kudos = res.has_kudos,
                                    my_reaction = res.my_reaction
                                )
                            } else item
                        }
                        val updatedSelected = state.selectedFeedItem?.let {
                            if (it.share_id == shareId) {
                                it.copy(kudos_count = res.kudos_count, has_kudos = res.has_kudos, my_reaction = res.my_reaction)
                            } else it
                        }
                        state.copy(feedItems = updatedFeed, selectedFeedItem = updatedSelected)
                    }
                    if (_uiState.value.selectedFeedItem?.share_id == shareId) {
                        loadComments(shareId)
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun openFeedItemDetails(item: FeedItemDto) {
        _uiState.update { it.copy(selectedFeedItem = item, comments = emptyList(), reactions = emptyList()) }
        loadComments(item.share_id)
    }

    fun loadComments(shareId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(commentsLoading = true) }
            CommunityRepository.getComments(shareId).fold(
                onSuccess = { res ->
                    _uiState.update {
                        it.copy(comments = res.comments, reactions = res.reactions, commentsLoading = false)
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(commentsLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun addComment(shareId: Int, text: String, onSuccess: () -> Unit = {}) {
        val clean = CommunityFormatters.sanitizeClientComment(text)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            CommunityRepository.postComment(shareId, clean).fold(
                onSuccess = { res ->
                    val newComment = res.comment
                    _uiState.update { state ->
                        val updatedComments = if (newComment != null) state.comments + newComment else state.comments
                        val updatedFeed = state.feedItems.map {
                            if (it.share_id == shareId) it.copy(comment_count = it.comment_count + 1) else it
                        }
                        val updatedSel = state.selectedFeedItem?.let {
                            if (it.share_id == shareId) it.copy(comment_count = it.comment_count + 1) else it
                        }
                        state.copy(
                            comments = updatedComments,
                            feedItems = updatedFeed,
                            selectedFeedItem = updatedSel,
                            isSubmitting = false
                        )
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun deleteComment(shareId: Int, commentId: Int) {
        viewModelScope.launch {
            CommunityRepository.deleteComment(commentId).fold(
                onSuccess = {
                    _uiState.update { state ->
                        val updatedComments = state.comments.filterNot { it.id == commentId }
                        val updatedFeed = state.feedItems.map {
                            if (it.share_id == shareId) it.copy(comment_count = maxOf(0, it.comment_count - 1)) else it
                        }
                        state.copy(comments = updatedComments, feedItems = updatedFeed)
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    // ==========================================
    // CLUBS
    // ==========================================

    fun setClubsTab(tab: String) {
        _uiState.update { it.copy(clubsTab = tab) }
        loadClubs()
    }

    fun setClubCategory(category: ClubCategory) {
        _uiState.update { it.copy(clubCategory = category) }
        loadClubs()
    }

    fun setClubSearchQuery(query: String) {
        _uiState.update { it.copy(clubSearchQuery = query) }
        loadClubs()
    }

    fun loadClubs(forceBoth: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(clubsLoading = true, errorMessage = null) }
            val state = _uiState.value
            if (state.clubsTab == "discover" || forceBoth) {
                CommunityRepository.getClubs("discover", state.clubCategory.apiValue, state.clubSearchQuery).fold(
                    onSuccess = { res -> _uiState.update { it.copy(discoverClubs = res.clubs) } },
                    onFailure = { err -> _uiState.update { it.copy(errorMessage = err.message) } }
                )
            }
            if (state.clubsTab == "my" || forceBoth) {
                CommunityRepository.getClubs("my", "All", state.clubSearchQuery).fold(
                    onSuccess = { res -> _uiState.update { it.copy(myClubs = res.clubs) } },
                    onFailure = { err -> _uiState.update { it.copy(errorMessage = err.message) } }
                )
            }
            _uiState.update { it.copy(clubsLoading = false) }
        }
    }

    fun createClub(
        name: String,
        description: String,
        category: ClubCategory,
        isPrivate: Boolean,
        collegeName: String,
        state: String = "",
        city: String = "",
        onCreated: (ClubDto) -> Unit
    ) {
        if (!IndianLocationCatalog.isValidCityForState(state, city)) {
            _uiState.update { it.copy(errorMessage = "Please select a valid State and City.") }
            return
        }
        val formattedLocation = IndianLocationCatalog.formatLocation(city, state)
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            CommunityRepository.createClub(
                ClubCreateRequest(
                    name = name,
                    description = description,
                    category = category.apiValue,
                    visibility = if (isPrivate) "private" else "public",
                    icon_key = category.iconKey,
                    college_name = collegeName,
                    location = formattedLocation,
                    state = state.trim(),
                    city = city.trim()
                )
            ).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(isSubmitting = false, statusMessage = res.message ?: "Club created!") }
                    loadClubs(forceBoth = true)
                    res.club?.let(onCreated)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun loadClubDetails(clubId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(clubDetailsLoading = true, errorMessage = null) }
            CommunityRepository.getClubDetails(clubId).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(selectedClubDetails = res, clubDetailsLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(clubDetailsLoading = false, errorMessage = err.message) }
                }
            )
            CommunityRepository.getFeed(scope = "club", clubId = clubId).onSuccess { feedRes ->
                _uiState.update { it.copy(clubFeed = feedRes.feed) }
            }
            CommunityRepository.getLeaderboard(scope = "club", period = "weekly", sport = "running", clubId = clubId).onSuccess { lbRes ->
                _uiState.update { it.copy(clubLeaderboard = lbRes.entries) }
            }
        }
    }

    fun updateClub(
        clubId: Int,
        name: String,
        description: String,
        category: ClubCategory,
        isPrivate: Boolean,
        collegeName: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            CommunityRepository.updateClub(
                ClubUpdateRequest(
                    club_id = clubId,
                    action = "edit",
                    name = name,
                    description = description,
                    category = category.apiValue,
                    visibility = if (isPrivate) "private" else "public",
                    icon_key = category.iconKey,
                    college_name = collegeName
                )
            ).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(isSubmitting = false, statusMessage = res.message ?: "Club updated.") }
                    loadClubDetails(clubId)
                    loadClubs(forceBoth = true)
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun archiveClub(clubId: Int, onArchived: () -> Unit) {
        viewModelScope.launch {
            CommunityRepository.updateClub(ClubUpdateRequest(club_id = clubId, action = "archive")).fold(
                onSuccess = {
                    _uiState.update { it.copy(statusMessage = "Club archived.", selectedClubDetails = null) }
                    loadClubs(forceBoth = true)
                    onArchived()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun manageClubMembership(
        clubId: Int,
        action: String,
        inviteCode: String? = null,
        message: String? = null,
        requestId: Int? = null,
        targetUserId: Int? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            CommunityRepository.manageClubMembership(
                ClubMembershipRequest(
                    club_id = clubId,
                    action = action,
                    invite_code = inviteCode,
                    message = message,
                    request_id = requestId,
                    target_user_id = targetUserId
                )
            ).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(isSubmitting = false, statusMessage = res.message) }
                    loadClubs(forceBoth = true)
                    if (_uiState.value.selectedClubDetails?.club?.id == clubId) {
                        loadClubDetails(clubId)
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
            )
        }
    }

    // ==========================================
    // LEADERBOARDS
    // ==========================================

    fun updateLeaderboardFilters(
        scope: String = _uiState.value.leaderboardScope,
        period: String = _uiState.value.leaderboardPeriod,
        sport: String = _uiState.value.leaderboardSport,
        clubId: Int = _uiState.value.leaderboardClubId,
        collegeFilter: String = _uiState.value.leaderboardCollegeFilter
    ) {
        _uiState.update {
            it.copy(
                leaderboardScope = scope,
                leaderboardPeriod = period,
                leaderboardSport = sport,
                leaderboardClubId = clubId,
                leaderboardCollegeFilter = collegeFilter
            )
        }
        loadLeaderboard()
    }

    fun loadLeaderboard() {
        viewModelScope.launch {
            val s = _uiState.value
            if (s.leaderboardScope == "club" && s.leaderboardClubId <= 0) {
                val defaultClub = s.myClubs.firstOrNull()?.id ?: s.discoverClubs.firstOrNull()?.id ?: 0
                if (defaultClub > 0) {
                    _uiState.update { it.copy(leaderboardClubId = defaultClub) }
                }
            }
            val current = _uiState.value
            if (current.leaderboardScope == "club" && current.leaderboardClubId <= 0) {
                _uiState.update { it.copy(leaderboardEntries = emptyList(), leaderboardLoading = false) }
                return@launch
            }
            _uiState.update { it.copy(leaderboardLoading = true, errorMessage = null) }
            CommunityRepository.getLeaderboard(
                scope = current.leaderboardScope,
                period = current.leaderboardPeriod,
                sport = current.leaderboardSport,
                clubId = current.leaderboardClubId,
                collegeName = current.leaderboardCollegeFilter
            ).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(leaderboardEntries = res.entries, leaderboardLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(leaderboardLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    // ==========================================
    // CHALLENGES
    // ==========================================

    fun setChallengeFilters(filter: String = _uiState.value.challengeFilter, sport: String = _uiState.value.challengeSport) {
        _uiState.update { it.copy(challengeFilter = filter, challengeSport = sport) }
        loadChallenges()
    }

    fun loadChallenges(filterOverride: String? = null) {
        viewModelScope.launch {
            val f = filterOverride ?: _uiState.value.challengeFilter
            _uiState.update { it.copy(challengesLoading = true, errorMessage = null) }
            CommunityRepository.getChallenges(filter = f, sport = _uiState.value.challengeSport).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(challenges = res.challenges, challengesLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(challengesLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun createChallenge(
        title: String,
        description: String,
        sportCategory: String,
        challengeType: String,
        goalMetric: String,
        targetValue: Double,
        durationDays: Int,
        clubId: Int? = null,
        collegeName: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            CommunityRepository.createChallenge(
                ChallengeCreateRequest(
                    title = title,
                    description = description,
                    sport_category = sportCategory,
                    challenge_type = challengeType,
                    goal_metric = goalMetric,
                    target_value = targetValue,
                    duration_days = durationDays,
                    club_id = clubId,
                    college_name = collegeName
                )
            ).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(isSubmitting = false, statusMessage = res.message ?: "Challenge created!") }
                    loadChallenges()
                    clubId?.let { loadClubDetails(it) }
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun loadChallengeDetails(challengeId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(challengeDetailsLoading = true, errorMessage = null) }
            CommunityRepository.getChallengeDetails(challengeId).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(selectedChallengeDetails = res, challengeDetailsLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(challengeDetailsLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun joinOrLeaveChallenge(challengeId: Int, action: String = "join", teamName: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            CommunityRepository.joinOrLeaveChallenge(
                ChallengeJoinRequest(
                    challenge_id = challengeId,
                    action = action,
                    college_name = _uiState.value.selfProfile?.college_name,
                    team_name = teamName
                )
            ).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(isSubmitting = false, statusMessage = res.message) }
                    loadChallenges()
                    if (_uiState.value.selectedChallengeDetails?.challenge?.id == challengeId) {
                        loadChallengeDetails(challengeId)
                    }
                    _uiState.value.selectedClubDetails?.club?.id?.let { loadClubDetails(it) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
            )
        }
    }

    // ==========================================
    // INTERCOLLEGE, ATHLETE PROFILE & SAFETY
    // ==========================================

    fun loadCollegeEvents() {
        viewModelScope.launch {
            CommunityRepository.getEvents().onSuccess { res ->
                _uiState.update { it.copy(collegeEvents = res.events) }
            }
        }
    }

    fun loadSelfProfile() {
        val uid = SessionManager.getCurrentUserId()
        if (uid <= 0) return
        viewModelScope.launch {
            CommunityRepository.getAthleteProfile(uid).onSuccess { res ->
                _uiState.update { it.copy(selfProfile = res.athlete) }
            }
        }
    }

    fun openAthleteProfile(userId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(athleteLoading = true, inspectedAthlete = null) }
            CommunityRepository.getAthleteProfile(userId).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(inspectedAthlete = res.athlete, athleteLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(athleteLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun closeAthleteProfile() {
        _uiState.update { it.copy(inspectedAthlete = null) }
    }

    fun updateCommunityPrefs(request: UpdateCommunityPrefsRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            CommunityRepository.updateCommunityPrefs(request).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(isSubmitting = false, statusMessage = res.message) }
                    loadSelfProfile()
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun toggleFollowAthlete(targetUserId: Int, currentlyFollowing: Boolean) {
        viewModelScope.launch {
            val action = if (currentlyFollowing) "unfollow" else "follow"
            CommunityRepository.performSocialAction(SocialActionRequest(action = action, target_user_id = targetUserId)).fold(
                onSuccess = {
                    _uiState.update { state ->
                        val cur = state.inspectedAthlete
                        val updated = if (cur != null && cur.user_id == targetUserId) {
                            cur.copy(
                                is_following = !currentlyFollowing,
                                followers_count = if (currentlyFollowing) maxOf(0, cur.followers_count - 1) else cur.followers_count + 1
                            )
                        } else cur
                        state.copy(inspectedAthlete = updated)
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun blockUser(targetUserId: Int) {
        viewModelScope.launch {
            CommunityRepository.performSocialAction(SocialActionRequest(action = "block", target_user_id = targetUserId)).fold(
                onSuccess = { res ->
                    _uiState.update { state ->
                        state.copy(
                            inspectedAthlete = null,
                            feedItems = state.feedItems.filterNot { it.user_id == targetUserId },
                            statusMessage = res.message
                        )
                    }
                    loadLeaderboard()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun reportContent(targetType: String, targetId: Int, reason: String) {
        viewModelScope.launch {
            CommunityRepository.performSocialAction(
                SocialActionRequest(action = "report", target_type = targetType, target_id = targetId, reason = reason)
            ).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(statusMessage = res.message ?: "Submitted for moderation review.") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    // ==========================================
    // SOCIAL CONNECTIONS & CLUB INVITES/ANNOUNCEMENTS
    // ==========================================

    fun setConnectionsTab(tab: String) {
        _uiState.update { it.copy(connectionsTab = tab) }
        loadConnections()
    }

    fun setConnectionSearchQuery(query: String) {
        _uiState.update { it.copy(connectionSearchQuery = query) }
        loadConnections()
    }

    fun loadConnections() {
        viewModelScope.launch {
            _uiState.update { it.copy(connectionsLoading = true, errorMessage = null) }
            val state = _uiState.value
            CommunityRepository.getConnections(tab = state.connectionsTab, query = state.connectionSearchQuery).fold(
                onSuccess = { res ->
                    _uiState.update {
                        it.copy(
                            connectionAthletes = res.athletes,
                            pendingConnectionRequestsCount = res.pending_received_count,
                            connectionsLoading = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(connectionsLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun performConnectionAction(action: String, targetUserId: Int? = null, connectionId: Int? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            CommunityRepository.performConnectionAction(
                SocialActionRequest(
                    action = action,
                    target_user_id = targetUserId,
                    connection_id = connectionId
                )
            ).fold(
                onSuccess = { res ->
                    _uiState.update { state ->
                        val inspected = state.inspectedAthlete
                        val updatedInspected = if (inspected != null && targetUserId != null && inspected.user_id == targetUserId) {
                            inspected.copy(
                                connection_status = res.connection_status ?: inspected.connection_status,
                                connection_id = res.connection_id ?: inspected.connection_id
                            )
                        } else inspected
                        state.copy(
                            isSubmitting = false,
                            statusMessage = res.message,
                            inspectedAthlete = updatedInspected
                        )
                    }
                    loadConnections()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun inviteConnectionToClub(clubId: Int, targetUserId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            CommunityRepository.manageClubMembership(
                ClubMembershipRequest(club_id = clubId, action = "invite_connection", target_user_id = targetUserId)
            ).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(isSubmitting = false, statusMessage = res.message ?: "Invitation sent!") }
                    loadClubDetails(clubId)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun respondToClubInvite(clubId: Int, accept: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            CommunityRepository.manageClubMembership(
                ClubMembershipRequest(
                    club_id = clubId,
                    action = if (accept) "accept_invite" else "decline_invite"
                )
            ).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(isSubmitting = false, statusMessage = res.message) }
                    loadClubDetails(clubId)
                    loadClubs(forceBoth = true)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun postClubAnnouncement(clubId: Int, title: String, message: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            CommunityRepository.manageClubMembership(
                ClubMembershipRequest(
                    club_id = clubId,
                    action = "post_announcement",
                    title = title,
                    message = message
                )
            ).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(isSubmitting = false, statusMessage = res.message ?: "Announcement posted!") }
                    loadClubDetails(clubId)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
            )
        }
    }
}
