export const ROUTE_PATHS = {
  // Public / Auth
  WELCOME: '/welcome',
  SIGN_IN: '/signin',
  SIGN_UP: '/signup',
  FORGOT_PASSWORD: '/forgot-password',

  // Core Athlete Workspace
  HOME: '/',
  DESIGN_SYSTEM: '/design-system',
  ARCHITECTURE: '/architecture',
  LIVE_TRACKING: '/track',
  ROUTES: '/routes',
  ROUTE_DETAILS: '/routes/:routeId',
  HISTORY: '/history',
  GOALS: '/goals',
  ACHIEVEMENTS: '/achievements',
  AI_COACH: '/ai-coach',
  CONNECTED_DEVICES: '/devices',

  // Community & Events
  COMMUNITY: '/community',
  CLUB_DETAILS: '/community/clubs/:clubId',
  CHALLENGES: '/community/challenges',
  CHALLENGE_DETAILS: '/community/challenges/:challengeId',
  EVENTS: '/events',
  RACE_DAY: '/events/:eventId',
  RACE_ENTRY: '/events/:eventId/enter',
  RACE_CONFIRMED: '/events/:eventId/confirmed',
  RACE_LOG: '/race-log',

  // Organizer Role
  ORGANIZER: '/organizer',

  // Account & Preferences
  PROFILE: '/profile',
  EDIT_PROFILE: '/profile/edit',
  NOTIFICATIONS: '/notifications',
  SETTINGS: '/settings',
  HELP: '/help',
} as const;
