// ==========================================
// SHARED API CONTRACTS
// ==========================================

export interface BaseApiResponse {
  success: boolean;
  message?: string;
}

export interface NormalizedApiError {
  status: number;
  message: string;
  isNetworkError: boolean;
  isUnauthorized: boolean;
}

export interface UserProfile {
  id: number;
  name: string;
  email: string;
  auth_provider?: 'local' | 'google' | 'hybrid' | string;
  has_password?: boolean;
  phone: string | null;
  bio: string | null;
  location: string;
  preferred_sports: string;
  profile_photo: string | null;
  created_at: string | null;
}

// ==========================================
// AUTHENTICATION DTOs
// ==========================================

export interface LoginRequest {
  email: string;
  password: string;
  device_label?: string | null;
}

export interface RegisterRequest {
  name: string;
  email: string;
  password: string;
  device_label?: string | null;
}

export interface GoogleAuthRequest {
  id_token: string;
  device_label?: string | null;
}

export interface SetPasswordRequest {
  google_id_token: string;
  new_password: string;
  confirm_password: string;
}

export interface LoginResponse extends BaseApiResponse {
  token?: string;
  expires_at?: string;
  is_new_user?: boolean;
  user?: UserProfile;
}

// ==========================================
// PROFILE, NOTIFICATIONS & APPEARANCE DTOs
// ==========================================

export interface ProfileResponse extends BaseApiResponse {
  user?: UserProfile;
}

export interface ProfileUpdateRequest {
  user_id?: number;
  name: string;
  email: string;
  phone?: string;
  bio?: string;
  location?: string;
  preferred_sports?: string;
  profile_photo?: string;
}

export interface NotificationItemDto {
  id: number;
  title: string;
  message: string;
  category: 'reminder' | 'update' | 'alert' | string;
  notification_type?: string;
  event_id?: number | null;
  deep_link?: string | null;
  is_read: boolean;
  created_at: string;
}

export interface NotificationListResponse extends BaseApiResponse {
  unread_count: number;
  notifications?: NotificationItemDto[] | null;
}

export interface MarkReadRequest {
  user_id: number;
  notification_id?: number;
  mark_all?: boolean;
}

export interface AppearanceDto {
  user_id: number;
  theme_mode: string;
  accent_color: string;
  visual_style: string;
  theme_palette: string;
  updated_at?: string | null;
}

export interface AppearanceResponse extends BaseApiResponse {
  appearance?: AppearanceDto | null;
}

export interface AppearanceUpdateRequest {
  user_id: number;
  theme_mode: string;
  accent_color: string;
  visual_style: string;
  theme_palette: string;
}

// ==========================================
// ACTIVITIES & TELEMETRY DTOs
// ==========================================

export interface ActivitySyncRequest {
  client_session_id: string;
  activity_type: string;
  distance_km: number;
  duration_seconds: number;
  average_pace: string;
  source?: 'manual' | 'gps_estimate' | 'wearable_import' | 'official_result' | string;
  started_at: string;
  ended_at: string;
  device_provider: string;
  average_heart_rate?: number | null;
  verified_steps?: number | null;
  calories_burned?: number | null;
  average_speed_kmh?: number | null;
}

export interface ActivitySyncResponse extends BaseApiResponse {
  activity_id?: number | null;
  verification_status?: string | null;
  completed_challenges?: string[];
}

export interface BackendActivityDto {
  id: number;
  client_session_id?: string | null;
  activity_type: string;
  distance_km: number;
  duration_seconds: number;
  average_pace?: string | null;
  average_speed_kmh?: number;
  source: string;
  verification_status: string;
  device_provider?: string | null;
  average_heart_rate?: number | null;
  verified_steps?: number | null;
  calories_burned?: number | null;
  activity_date: string;
  share_id?: number | null;
  shared_visibility?: string | null;
}

export interface ActivitiesListResponse extends BaseApiResponse {
  page: number;
  activities: BackendActivityDto[];
  summary?: ActivitySummaryDto | null;
}

export interface ActivitySummaryDto {
  total_activities: number;
  total_distance_km: number;
  total_duration_seconds: number;
  walking_distance_km: number;
  running_distance_km: number;
  cycling_distance_km: number;
  weekly_distance_km: number;
  monthly_distance_km: number;
  longest_distance_km: number;
  longest_duration_seconds: number;
}

export interface LiveActivitySessionDto {
  client_session_id: string;
  activity_type: string;
  status: 'in_progress' | 'paused' | string;
  source: string;
  device_provider?: string | null;
  event_id?: number | null;
  last_sequence_number: number;
  distance_km: number;
  duration_seconds: number;
  current_speed_kmh: number;
  average_speed_kmh: number;
  current_pace?: string | null;
  average_pace?: string | null;
  average_heart_rate?: number | null;
  verified_steps?: number | null;
  calories_burned?: number | null;
  started_at: string;
  last_heartbeat_at: string;
}

export interface LiveActivityStatusResponse extends BaseApiResponse {
  live_session: LiveActivitySessionDto | null;
}

// ==========================================
// AI FITNESS INTELLIGENCE DTOs
// ==========================================

export interface AiAnalyzedDataSummaryDto {
  total_weekly_km: number;
  previous_weekly_km: number;
  weekly_change_percent?: number | null;
  weekly_activities_count: number;
  total_monthly_km: number;
  previous_monthly_km?: number;
  previous_month_distance_km?: number;
  monthly_change_percent?: number | null;
  monthly_activities_count: number;
  consistency_label: string;
  data_sufficiency: 'sufficient' | 'limited' | 'insufficient' | string;
}

export interface AiSuggestedGoalsDto {
  weekly_distance_km?: number | null;
  monthly_distance_km?: number | null;
  weekly_sessions_target?: number | null;
  sport_focus_note: string;
}

export interface AiFitnessAnalysisDto {
  analysis_type: string;
  analysis_period: string;
  data_sufficiency: string;
  analyzed_data_summary: AiAnalyzedDataSummaryDto;
  weekly_analysis: string;
  monthly_analysis: string;
  performance_improvements: string[];
  areas_to_improve: string[];
  personalized_recommendations: string[];
  heart_rate_insights: string;
  suggested_goals: AiSuggestedGoalsDto;
  data_limitations: string[];
  model_used: string;
  generated_at: string;
  cached: boolean;
}

export interface AiHistoryItemDto {
  id: number;
  analysis_type: string;
  analysis_period: string;
  model_used: string;
  created_at: string;
  analysis: AiFitnessAnalysisDto;
}

export interface AiFitnessAnalysisResponse extends BaseApiResponse {
  cached?: boolean;
  migration_pending?: boolean;
  latest?: AiFitnessAnalysisDto | null;
  latest_created_at?: string | null;
  analysis?: AiFitnessAnalysisDto | null;
  history?: AiHistoryItemDto[];
}

export interface CyclingDemoRideDto {
  week_label: string;
  activity_date: string;
  distance_km: number;
  duration_seconds: number;
  average_speed_kmh: number;
  average_pace: string;
  illustrative_heart_rate_bpm?: number | null;
}

export interface CyclingDemoWeekSummaryDto {
  week_label: string;
  distance_km: number;
  sessions_count?: number;
  rides_count: number;
  average_speed_kmh: number;
  average_pace?: string;
  duration_seconds: number;
}

export interface CyclingDemoOverviewDto {
  sport?: 'running' | 'cycling';
  total_distance_km: number;
  total_sessions?: number;
  total_rides: number;
  total_duration_seconds: number;
  average_speed_kmh: number;
  weekly_distance_km: number;
  average_session_duration_seconds?: number;
  average_ride_duration_seconds: number;
  average_pace: string;
}

export interface CyclingDemoDto {
  is_demo: boolean;
  sport?: 'running' | 'cycling';
  demo_title: string;
  demo_banner: string;
  demo_disclaimer: string;
  overview: CyclingDemoOverviewDto;
  weekly_breakdown: CyclingDemoWeekSummaryDto[];
  sample_sessions?: CyclingDemoRideDto[];
  sample_rides: CyclingDemoRideDto[];
  analysis_techniques: string[];
  analysis: AiFitnessAnalysisDto;
}

export interface CyclingDemoApiResponse extends BaseApiResponse {
  demo?: CyclingDemoDto;
}

// ==========================================
// CLUBS DTOs
// ==========================================

export interface ClubDto {
  id: number;
  name: string;
  description: string;
  category: string;
  image_url?: string | null;
  icon_key: string;
  visibility: string;
  invite_code?: string | null;
  college_name?: string | null;
  location?: string | null;
  creator_id: number;
  creator_name: string;
  member_count: number;
  membership_status: 'none' | 'pending' | 'member' | 'moderator' | 'admin' | string;
  created_at: string;
}

export interface ClubMemberDto {
  user_id: number;
  name: string;
  profile_photo?: string | null;
  location?: string | null;
  role: string;
  college_name?: string | null;
  college_verification_status: string;
  joined_at: string;
}

export interface ClubRequestDto {
  request_id: number;
  user_id: number;
  user_name: string;
  profile_photo?: string | null;
  location?: string | null;
  college_name?: string | null;
  college_verification_status: string;
  message?: string | null;
  created_at: string;
}

export interface ClubChallengeSummaryDto {
  id: number;
  title: string;
  description: string;
  sport_category: string;
  goal_metric: string;
  target_value: number;
  end_date: string;
  participant_count: number;
  is_joined: boolean;
  my_progress: number;
}

export interface ClubsListResponse extends BaseApiResponse {
  page: number;
  clubs: ClubDto[];
}

export interface ClubAnnouncementDto {
  id: number;
  title: string;
  message: string;
  author_id: number;
  author_name: string;
  created_at: string;
}

export interface ClubActivitySummaryDto {
  total_workouts: number;
  total_distance_km: number;
  total_minutes: number;
  active_members: number;
}

export interface ClubInvitableConnectionDto {
  user_id: number;
  name: string;
  profile_photo?: string | null;
  preferred_sports?: string | null;
}

export interface ClubPendingInviteDto {
  invitation_id: number;
  inviter_name: string;
  created_at: string;
}

export interface ClubDetailsResponse extends BaseApiResponse {
  club?: ClubDto | null;
  members: ClubMemberDto[];
  pending_requests: ClubRequestDto[];
  challenges: ClubChallengeSummaryDto[];
  announcements?: ClubAnnouncementDto[];
  activity_summary?: ClubActivitySummaryDto | null;
  invitable_connections?: ClubInvitableConnectionDto[];
  my_pending_invite?: ClubPendingInviteDto | null;
}

export interface ClubCreateRequest {
  name: string;
  description: string;
  category: string;
  visibility: string;
  icon_key: string;
  image_url?: string;
  college_name?: string;
  location?: string;
}

export interface ClubCreateResponse extends BaseApiResponse {
  club?: ClubDto | null;
}

export interface ClubUpdateRequest {
  club_id: number;
  action?: 'edit' | 'archive';
  name?: string;
  description?: string;
  category?: string;
  visibility?: string;
  icon_key?: string;
  image_url?: string;
  college_name?: string;
  location?: string;
}

export interface ClubMembershipRequest {
  club_id: number;
  action:
    | 'join'
    | 'request'
    | 'leave'
    | 'approve_request'
    | 'reject_request'
    | 'promote_moderator'
    | 'demote_member'
    | 'remove_member'
    | 'invite_connection'
    | 'accept_invite'
    | 'decline_invite'
    | 'post_announcement';
  invite_code?: string;
  message?: string;
  title?: string;
  request_id?: number;
  target_user_id?: number;
}

export interface ClubMembershipResponse extends BaseApiResponse {
  membership_status?: string | null;
}

// ==========================================
// FEED, REACTIONS & COMMENTS DTOs
// ==========================================

export interface FeedItemDto {
  share_id: number;
  activity_id: number;
  user_id: number;
  user_name: string;
  user_photo?: string | null;
  user_location?: string | null;
  college_name?: string | null;
  college_verification_status: string;
  club_id?: number | null;
  club_name?: string | null;
  visibility: string;
  caption?: string | null;
  achievement_badge?: string | null;
  activity_type: string;
  distance_km: number;
  duration_seconds: number;
  average_pace?: string | null;
  average_speed_kmh?: number;
  average_heart_rate?: number | null;
  calories_burned?: number | null;
  verified_steps?: number | null;
  activity_date: string;
  shared_at: string;
  kudos_count: number;
  comment_count: number;
  has_kudos: boolean;
  my_reaction?: string | null;
}

export interface FeedResponse extends BaseApiResponse {
  page: number;
  feed: FeedItemDto[];
}

export interface ShareActivityRequest {
  action?: 'share' | 'update_visibility' | 'remove';
  activity_id?: number;
  share_id?: number;
  club_id?: number | null;
  visibility?: 'private' | 'friends' | 'club' | 'public';
  caption?: string;
  achievement_badge?: string;
}

export interface ShareResponse extends BaseApiResponse {
  share_id?: number | null;
  visibility?: string | null;
}

export interface ReactRequest {
  share_id: number;
  reaction_type?: 'kudos' | 'fire' | 'clap' | 'trophy' | string;
}

export interface ReactResponse extends BaseApiResponse {
  share_id: number;
  kudos_count: number;
  has_kudos: boolean;
  my_reaction?: string | null;
}

export interface CommentDto {
  id: number;
  share_id: number;
  user_id: number;
  user_name: string;
  user_photo?: string | null;
  comment_text: string;
  created_at: string;
}

export interface ReactionDto {
  user_id: number;
  user_name: string;
  reaction_type: string;
}

export interface CommentsResponse extends BaseApiResponse {
  comments: CommentDto[];
  reactions: ReactionDto[];
}

export interface CommentPostRequest {
  action?: 'add' | 'delete';
  share_id?: number;
  comment_id?: number;
  comment_text?: string;
}

export interface CommentPostResponse extends BaseApiResponse {
  comment?: CommentDto | null;
}

// ==========================================
// LEADERBOARD, CHALLENGES & EVENTS DTOs
// ==========================================

export interface LeaderboardEntryDto {
  rank: number;
  user_id: number;
  user_name: string;
  user_photo?: string | null;
  location?: string | null;
  college_name?: string | null;
  college_verification_status: string;
  total_distance_km: number;
  total_duration_seconds: number;
  workouts_count: number;
  average_speed_kmh?: number | null;
  verified_steps?: number | null;
  best_pace?: string | null;
  rank_change?: number | null;
  is_current_user: boolean;
}

export interface LeaderboardResponse extends BaseApiResponse {
  scope: string;
  period: string;
  sport: string;
  window_start?: string | null;
  window_end?: string | null;
  page: number;
  entries: LeaderboardEntryDto[];
}

export interface ChallengeDto {
  id: number;
  title: string;
  description: string;
  sport_category: string;
  challenge_type: 'individual' | 'club' | 'team' | 'college' | string;
  goal_metric: 'distance_km' | 'workouts_count' | 'active_minutes' | string;
  target_value: number;
  start_date: string;
  end_date: string;
  days_remaining: number;
  creator_name: string;
  club_id?: number | null;
  club_name?: string | null;
  event_id?: number | null;
  event_title?: string | null;
  college_name?: string | null;
  visibility: string;
  reward_badge?: string | null;
  participant_count: number;
  is_joined: boolean;
  my_progress: number;
  is_completed: boolean;
  completed_at?: string | null;
}

export interface ChallengesListResponse extends BaseApiResponse {
  page: number;
  challenges: ChallengeDto[];
}

export interface ChallengeLeaderboardEntryDto {
  rank: number;
  user_id: number;
  user_name: string;
  user_photo?: string | null;
  college_name?: string | null;
  college_verification_status: string;
  progress: number;
  is_completed: boolean;
  is_current_user: boolean;
}

export interface ChallengeContributionDto {
  activity_id: number;
  activity_type: string;
  distance_km: number;
  duration_seconds: number;
  contributed_value: number;
  activity_date: string;
}

export interface ChallengeDetailsResponse extends BaseApiResponse {
  challenge?: ChallengeDto | null;
  leaderboard: ChallengeLeaderboardEntryDto[];
  my_contributions: ChallengeContributionDto[];
}

export interface ChallengeCreateRequest {
  title: string;
  description: string;
  sport_category: string;
  challenge_type: string;
  goal_metric: string;
  target_value: number;
  duration_days?: number;
  club_id?: number | null;
  event_id?: number | null;
  college_name?: string;
  reward_badge?: string;
}

export interface ChallengeCreateResponse extends BaseApiResponse {
  challenge_id?: number | null;
}

export interface ChallengeJoinRequest {
  challenge_id: number;
  action?: 'join' | 'leave';
  college_name?: string;
  team_name?: string;
}

export interface ChallengeJoinResponse extends BaseApiResponse {
  is_joined: boolean;
  my_progress: number;
  is_completed: boolean;
}

export interface EventDto {
  id: number;
  title: string;
  sport: string;
  status?: 'draft' | 'published' | 'cancelled' | 'closed' | string;
  description?: string | null;
  event_date: string;
  event_time?: string | null;
  venue: string;
  locality?: string | null;
  distance_km?: number | null;
  entry_fee: number;
  is_registered: boolean;
  registration_status?: string | null;
  linked_challenge_id?: number | null;
  linked_challenge_title?: string | null;
}

export interface EventRegisterResponse extends BaseApiResponse {
  already_registered?: boolean;
  registration_id?: number;
  registration_reference?: string;
  event_id?: number;
}

export interface EventsListResponse extends BaseApiResponse {
  events: EventDto[];
}

// ==========================================
// ATHLETE COMMUNITY PROFILE & SAFETY DTOs
// ==========================================

export interface AthleteClubSummaryDto {
  id: number;
  name: string;
  category: string;
  role: string;
}

export interface CommunityPrefsDto {
  default_activity_visibility: string;
  notify_club_requests: boolean;
  notify_social_interactions: boolean;
  notify_challenges: boolean;
  notify_leaderboard: boolean;
}

export interface AthleteProfileDto {
  user_id: number;
  name: string;
  bio?: string | null;
  location?: string | null;
  preferred_sports?: string | null;
  profile_photo?: string | null;
  college_name?: string | null;
  college_verification_status: 'none' | 'self_reported' | 'verified' | string;
  college_domain?: string | null;
  followers_count: number;
  following_count: number;
  is_following: boolean;
  is_self: boolean;
  validated_workouts_count: number;
  validated_total_km: number;
  clubs: AthleteClubSummaryDto[];
  preferences?: CommunityPrefsDto | null;
}

export interface AthleteProfileResponse extends BaseApiResponse {
  athlete?: AthleteProfileDto | null;
}

export interface UpdateCommunityPrefsRequest {
  college_name?: string;
  default_activity_visibility?: string;
  notify_club_requests?: boolean;
  notify_social_interactions?: boolean;
  notify_challenges?: boolean;
  notify_leaderboard?: boolean;
}

export interface UpdateCommunityPrefsResponse extends BaseApiResponse {
  college_name?: string | null;
  college_verification_status: string;
  college_domain?: string | null;
  default_activity_visibility: string;
}

export interface ConnectionAthleteDto {
  connection_id?: number | null;
  user_id: number;
  name: string;
  profile_photo?: string | null;
  location?: string | null;
  preferred_sports?: string | null;
  college_name?: string | null;
  connection_status: 'none' | 'pending_sent' | 'pending_received' | 'connected' | 'self' | string;
  connections_count: number;
  workouts_count: number;
  timestamp?: string | null;
}

export interface ConnectionsListResponse extends BaseApiResponse {
  tab: string;
  pending_received_count: number;
  athletes: ConnectionAthleteDto[];
}

export interface ConnectionActionResponse extends BaseApiResponse {
  connection_status?: string | null;
  connection_id?: number | null;
}

export interface SocialActionRequest {
  action:
    | 'request_connection'
    | 'accept_connection'
    | 'decline_connection'
    | 'cancel_connection'
    | 'remove_connection'
    | 'follow'
    | 'unfollow'
    | 'block'
    | 'unblock'
    | 'report';
  target_user_id?: number;
  connection_id?: number;
  target_type?: 'club' | 'share' | 'comment' | 'user';
  target_id?: number;
  reason?: string;
}

// ==========================================
// ROUTE PLANNING & GEOCODING DTOs
// ==========================================

export interface DirectionsProxyRequest {
  activity_type: string;
  mode: 'point_to_point' | 'round_trip' | string;
  coordinates: number[][];
  target_distance_meters?: number | null;
  seed?: number | null;
}

export interface RouteCoordDto {
  lon: number;
  lat: number;
  ele?: number | null;
}

export interface RouteInstructionDto {
  instruction: string;
  name: string;
  distance_meters: number;
  duration_seconds: number;
  type: number;
  waypoint_index: number;
  lat?: number | null;
  lon?: number | null;
}

export interface RouteOptionDto {
  option_label: string;
  profile: string;
  distance_meters: number;
  duration_seconds: number;
  ascent_meters?: number | null;
  descent_meters?: number | null;
  points: RouteCoordDto[];
  instructions: RouteInstructionDto[];
}

export interface DirectionsProxyResponse extends BaseApiResponse {
  code?: string | null;
  provider?: string | null;
  profile?: string | null;
  mode?: string | null;
  target_distance_meters?: number | null;
  routes: RouteOptionDto[];
}

export interface GeocodePlaceDto {
  name: string;
  subtitle: string;
  latitude: number;
  longitude: number;
  type: string;
}

export interface GeocodeResponse extends BaseApiResponse {
  provider?: string | null;
  places: GeocodePlaceDto[];
}

export interface SavedRouteSyncRequest {
  action: 'save' | 'rename' | 'toggle_favourite' | 'delete' | 'mark_used';
  client_route_id: string;
  name?: string;
  activity_type?: string;
  is_circular?: boolean;
  start_name?: string;
  start_lat?: number;
  start_lon?: number;
  destination_name?: string;
  destination_lat?: number;
  destination_lon?: number;
  waypoints_json?: string | null;
  geometry_json?: string;
  instructions_json?: string | null;
  distance_meters?: number;
  estimated_duration_seconds?: number;
  elevation_gain_meters?: number | null;
  elevation_loss_meters?: number | null;
  is_favourite?: boolean;
}

export interface SavedRouteServerDto {
  id: number;
  client_route_id: string;
  name: string;
  activity_type: string;
  is_circular: boolean;
  start_name: string;
  start_lat: number;
  start_lon: number;
  destination_name: string;
  destination_lat: number;
  destination_lon: number;
  waypoints_json?: string | null;
  geometry_json: string;
  instructions_json?: string | null;
  distance_meters: number;
  estimated_duration_seconds: number;
  elevation_gain_meters?: number | null;
  elevation_loss_meters?: number | null;
  is_favourite: boolean;
  is_private: boolean;
  last_used_at?: string | null;
  created_at: string;
}

export interface SavedRoutesListResponse extends BaseApiResponse {
  routes: SavedRouteServerDto[];
}
