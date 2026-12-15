import type {
  AthleteProfileResponse,
  BaseApiResponse,
  ChallengeCreateRequest,
  ChallengeCreateResponse,
  ChallengeDetailsResponse,
  ChallengeJoinRequest,
  ChallengeJoinResponse,
  ChallengesListResponse,
  ClubCreateRequest,
  ClubCreateResponse,
  ClubDetailsResponse,
  ClubMembershipRequest,
  ClubMembershipResponse,
  ClubsListResponse,
  ClubUpdateRequest,
  CommentPostRequest,
  CommentPostResponse,
  CommentsResponse,
  ConnectionActionResponse,
  ConnectionsListResponse,
  EventRegisterResponse,
  EventsListResponse,
  FeedResponse,
  LeaderboardResponse,
  ReactRequest,
  ReactResponse,
  ShareActivityRequest,
  ShareResponse,
  SocialActionRequest,
  UpdateCommunityPrefsRequest,
  UpdateCommunityPrefsResponse,
} from '../types/api';
import { apiClient } from './apiClient';

export const communityService = {
  // Clubs
  async getClubs(params?: {
    tab?: string;
    category?: string;
    q?: string;
    page?: number;
    limit?: number;
  }): Promise<ClubsListResponse> {
    const response = await apiClient.get<ClubsListResponse>('clubs_list.php', {
      params: {
        tab: params?.tab ?? 'discover',
        category: params?.category ?? 'All',
        q: params?.q ?? '',
        page: params?.page ?? 1,
        limit: params?.limit ?? 20,
      },
    });
    return response.data;
  },

  async createClub(payload: ClubCreateRequest): Promise<ClubCreateResponse> {
    const response = await apiClient.post<ClubCreateResponse>(
      'club_create.php',
      payload,
    );
    return response.data;
  },

  async updateClub(payload: ClubUpdateRequest): Promise<BaseApiResponse> {
    const response = await apiClient.post<BaseApiResponse>(
      'club_update.php',
      payload,
    );
    return response.data;
  },

  async getClubDetails(clubId: number): Promise<ClubDetailsResponse> {
    const response = await apiClient.get<ClubDetailsResponse>(
      'club_details.php',
      { params: { club_id: clubId } },
    );
    return response.data;
  },

  async manageClubMembership(
    payload: ClubMembershipRequest,
  ): Promise<ClubMembershipResponse> {
    const response = await apiClient.post<ClubMembershipResponse>(
      'club_membership.php',
      payload,
    );
    return response.data;
  },

  // Social Feed & Interactions
  async getFeed(params?: {
    scope?: string;
    club_id?: number;
    page?: number;
    limit?: number;
  }): Promise<FeedResponse> {
    const response = await apiClient.get<FeedResponse>('community_feed.php', {
      params: {
        scope: params?.scope ?? 'all',
        club_id: params?.club_id ?? 0,
        page: params?.page ?? 1,
        limit: params?.limit ?? 15,
      },
    });
    return response.data;
  },

  async shareActivity(payload: ShareActivityRequest): Promise<ShareResponse> {
    const response = await apiClient.post<ShareResponse>(
      'activity_share.php',
      payload,
    );
    return response.data;
  },

  async reactToShare(payload: ReactRequest): Promise<ReactResponse> {
    const response = await apiClient.post<ReactResponse>(
      'activity_react.php',
      payload,
    );
    return response.data;
  },

  async getComments(shareId: number, page = 1): Promise<CommentsResponse> {
    const response = await apiClient.get<CommentsResponse>(
      'activity_comments.php',
      { params: { share_id: shareId, page } },
    );
    return response.data;
  },

  async postOrDeleteComment(
    payload: CommentPostRequest,
  ): Promise<CommentPostResponse> {
    const response = await apiClient.post<CommentPostResponse>(
      'activity_comments.php',
      payload,
    );
    return response.data;
  },

  // Leaderboards
  async getLeaderboard(params?: {
    scope?: string;
    period?: string;
    sport?: string;
    club_id?: number;
    college_name?: string;
    page?: number;
    limit?: number;
  }): Promise<LeaderboardResponse> {
    const response = await apiClient.get<LeaderboardResponse>(
      'leaderboard_get.php',
      {
        params: {
          scope: params?.scope ?? 'global',
          period: params?.period ?? 'weekly',
          sport: params?.sport ?? 'running',
          club_id: params?.club_id ?? 0,
          college_name: params?.college_name ?? '',
          page: params?.page ?? 1,
          limit: params?.limit ?? 25,
        },
      },
    );
    return response.data;
  },

  // Challenges
  async getChallenges(params?: {
    filter?: string;
    sport?: string;
    club_id?: number;
    page?: number;
  }): Promise<ChallengesListResponse> {
    const response = await apiClient.get<ChallengesListResponse>(
      'challenges_list.php',
      {
        params: {
          filter: params?.filter ?? 'all',
          sport: params?.sport ?? 'All',
          club_id: params?.club_id ?? 0,
          page: params?.page ?? 1,
        },
      },
    );
    return response.data;
  },

  async createChallenge(
    payload: ChallengeCreateRequest,
  ): Promise<ChallengeCreateResponse> {
    const response = await apiClient.post<ChallengeCreateResponse>(
      'challenge_create.php',
      payload,
    );
    return response.data;
  },

  async getChallengeDetails(
    challengeId: number,
  ): Promise<ChallengeDetailsResponse> {
    const response = await apiClient.get<ChallengeDetailsResponse>(
      'challenge_details.php',
      { params: { challenge_id: challengeId } },
    );
    return response.data;
  },

  async joinOrLeaveChallenge(
    payload: ChallengeJoinRequest,
  ): Promise<ChallengeJoinResponse> {
    const response = await apiClient.post<ChallengeJoinResponse>(
      'challenge_join.php',
      payload,
    );
    return response.data;
  },

  // Community Profile, Preferences & Safety
  async getAthleteProfile(userId: number): Promise<AthleteProfileResponse> {
    const response = await apiClient.get<AthleteProfileResponse>(
      'community_profile.php',
      { params: { user_id: userId } },
    );
    return response.data;
  },

  async updateCommunityPrefs(
    payload: UpdateCommunityPrefsRequest,
  ): Promise<UpdateCommunityPrefsResponse> {
    const response = await apiClient.post<UpdateCommunityPrefsResponse>(
      'community_profile.php',
      payload,
    );
    return response.data;
  },

  async getConnections(
    tab: 'discover' | 'connections' | 'received' | 'sent' = 'discover',
    q = '',
  ): Promise<ConnectionsListResponse> {
    const response = await apiClient.get<ConnectionsListResponse>(
      'community_social.php',
      { params: { tab, q: q || undefined } },
    );
    return response.data;
  },

  async performSocialAction(
    payload: SocialActionRequest,
  ): Promise<ConnectionActionResponse> {
    const response = await apiClient.post<ConnectionActionResponse>(
      'community_social.php',
      payload,
    );
    return response.data;
  },

  // Events
  async getEvents(): Promise<EventsListResponse> {
    const response = await apiClient.get<EventsListResponse>('events_list.php');
    return response.data;
  },

  async registerForEvent(eventId: number): Promise<EventRegisterResponse> {
    const response = await apiClient.post<EventRegisterResponse>(
      'event_register.php',
      { event_id: eventId },
    );
    return response.data;
  },
};
