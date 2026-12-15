import {
  Activity,
  Award,
  Bell,
  Calendar,
  Compass,
  Flag,
  HelpCircle,
  History,
  Home,
  LayoutDashboard,
  Map,
  Play,
  Settings,
  Shield,
  Sparkles,
  Target,
  Trophy,
  User,
  Users,
  Watch,
  type LucideIcon,
} from 'lucide-react';
import type { RouteScreenMeta, WorkspaceRole } from '../types/common';
import { ROUTE_PATHS } from './routePaths';

export interface SidebarNavItem {
  label: string;
  to: string;
  icon: LucideIcon;
  badge?: string;
  roles: WorkspaceRole[];
}

export interface SidebarSection {
  id: string;
  heading: string;
  items: SidebarNavItem[];
}

export const SIDEBAR_SECTIONS: SidebarSection[] = [
  {
    id: 'core',
    heading: 'Overview',
    items: [
      {
        label: 'Home Workspace',
        to: ROUTE_PATHS.HOME,
        icon: Home,
        roles: ['athlete', 'organizer'],
      },
    ],
  },
  {
    id: 'training',
    heading: 'Training & Telemetry',
    items: [
      {
        label: 'Live Tracking',
        to: ROUTE_PATHS.LIVE_TRACKING,
        icon: Play,
        badge: 'LIVE',
        roles: ['athlete'],
      },
      {
        label: 'Route Planning',
        to: ROUTE_PATHS.ROUTES,
        icon: Map,
        badge: 'MAP',
        roles: ['athlete'],
      },
      {
        label: 'Workout History',
        to: ROUTE_PATHS.HISTORY,
        icon: History,
        roles: ['athlete'],
      },
      {
        label: 'My Goals',
        to: ROUTE_PATHS.GOALS,
        icon: Target,
        roles: ['athlete'],
      },
      {
        label: 'Connected Devices',
        to: ROUTE_PATHS.CONNECTED_DEVICES,
        icon: Watch,
        badge: 'WEAR',
        roles: ['athlete'],
      },
      {
        label: 'AI Intelligence',
        to: ROUTE_PATHS.AI_COACH,
        icon: Sparkles,
        roles: ['athlete'],
      },
    ],
  },
  {
    id: 'community',
    heading: 'Community & Races',
    items: [
      {
        label: 'Community Hub',
        to: ROUTE_PATHS.COMMUNITY,
        icon: Users,
        badge: 'CLUBS',
        roles: ['athlete', 'organizer'],
      },
      {
        label: 'Events & Races',
        to: ROUTE_PATHS.EVENTS,
        icon: Calendar,
        roles: ['athlete', 'organizer'],
      },
      {
        label: 'Challenges',
        to: ROUTE_PATHS.CHALLENGES,
        icon: Trophy,
        roles: ['athlete'],
      },
      {
        label: 'Achievements',
        to: ROUTE_PATHS.ACHIEVEMENTS,
        icon: Award,
        roles: ['athlete'],
      },
      {
        label: 'Race Log',
        to: ROUTE_PATHS.RACE_LOG,
        icon: Flag,
        roles: ['athlete'],
      },
    ],
  },
  {
    id: 'organizer',
    heading: 'Organizer Role',
    items: [
      {
        label: 'Organizer Dashboard',
        to: ROUTE_PATHS.ORGANIZER,
        icon: LayoutDashboard,
        badge: 'ORG',
        roles: ['organizer', 'athlete'],
      },
    ],
  },
  {
    id: 'account',
    heading: 'Account & Preferences',
    items: [
      {
        label: 'Athlete Profile',
        to: ROUTE_PATHS.PROFILE,
        icon: User,
        roles: ['athlete', 'organizer'],
      },
      {
        label: 'Notifications',
        to: ROUTE_PATHS.NOTIFICATIONS,
        icon: Bell,
        roles: ['athlete', 'organizer'],
      },
      {
        label: 'Settings & Appearance',
        to: ROUTE_PATHS.SETTINGS,
        icon: Settings,
        roles: ['athlete', 'organizer'],
      },
      {
        label: 'Help & Support',
        to: ROUTE_PATHS.HELP,
        icon: HelpCircle,
        roles: ['athlete', 'organizer'],
      },
    ],
  },
];

export const MOBILE_BOTTOM_TABS = [
  { label: 'Home', to: ROUTE_PATHS.HOME, icon: Home },
  { label: 'History', to: ROUTE_PATHS.HISTORY, icon: Activity },
  { label: 'Goals', to: ROUTE_PATHS.GOALS, icon: Trophy },
  { label: 'Events', to: ROUTE_PATHS.EVENTS, icon: Compass },
  { label: 'Profile', to: ROUTE_PATHS.PROFILE, icon: Shield },
];

export const ROUTE_CATALOG: RouteScreenMeta[] = [
  {
    path: ROUTE_PATHS.HOME,
    title: 'Home Telemetry Workspace',
    eyebrow: 'Athlete Dashboard',
    description: 'Primary overview summarizing recent sessions, active routes, events, and community pulse.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['home.php', 'notifications_get.php'],
  },
  {
    path: ROUTE_PATHS.DESIGN_SYSTEM,
    title: 'Design System & UI Kit',
    eyebrow: 'Component Workbench',
    description: 'Interactive palette, typography, button, input, table, modal, skeleton, and toast showcase.',
    role: 'athlete',
    backendStatus: 'design-system',
  },
  {
    path: ROUTE_PATHS.ARCHITECTURE,
    title: 'Folder Architecture',
    eyebrow: 'Codebase Blueprint',
    description: 'Modular TypeScript architecture ready for feature development.',
    role: 'athlete',
    backendStatus: 'design-system',
  },
  {
    path: ROUTE_PATHS.LIVE_TRACKING,
    title: 'Live Activity Tracking',
    eyebrow: 'Session Recorder',
    description: 'Browser workout session tracker and manual/GPS activity recording adapted for desktop & mobile.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['sync_workout.php', 'activities_create.php'],
  },
  {
    path: ROUTE_PATHS.ROUTES,
    title: 'Route Planning',
    eyebrow: 'Geospatial Explorer',
    description: 'Plan custom running/walking/cycling routes, generate loops, and inspect saved courses.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['saved_routes_list.php', 'saved_routes_create.php', 'route_plan.php'],
  },
  {
    path: ROUTE_PATHS.HISTORY,
    title: 'Workout History',
    eyebrow: 'Activity Ledger',
    description: 'Filterable workout history table supporting verified, wearable, and manual activity logs.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['activities_get.php', 'activities_create.php'],
  },
  {
    path: ROUTE_PATHS.GOALS,
    title: 'My Goals',
    eyebrow: 'Targets & Volume',
    description: 'Weekly and monthly volume target interface carried over from Android MyGoalsScreen.',
    role: 'athlete',
    backendStatus: 'simulated',
  },
  {
    path: ROUTE_PATHS.CONNECTED_DEVICES,
    title: 'Connected Devices',
    eyebrow: 'Wearable Sync Ledger',
    description: 'Review synced device telemetry sources and workout import records.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['sync_workout.php', 'activities_get.php'],
  },
  {
    path: ROUTE_PATHS.AI_COACH,
    title: 'AI Intelligence',
    eyebrow: 'Training Insights',
    description: 'Simulated coaching insights interface adapted from Android AiIntelligenceScreen.',
    role: 'athlete',
    backendStatus: 'simulated',
  },
  {
    path: ROUTE_PATHS.COMMUNITY,
    title: 'Community Hub',
    eyebrow: 'Clubs, Feed & Following',
    description: 'Multi-column social feed, clubs directory, comments, reactions, and reporting.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['community_feed.php', 'clubs_list.php', 'club_join.php', 'activity_react.php'],
  },
  {
    path: ROUTE_PATHS.EVENTS,
    title: 'Events & Races',
    eyebrow: 'Discover Competitions',
    description: 'Browse athletic events, inspect race dates/fees, and manage event registrations.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['events_list.php', 'event_register.php', 'user_registrations.php'],
  },
  {
    path: ROUTE_PATHS.CHALLENGES,
    title: 'Challenges',
    eyebrow: 'Active Competitions',
    description: 'Join distance, workout-count, or active-minute challenges across clubs and campuses.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['challenges_list.php', 'challenge_join.php', 'challenge_leaderboard.php'],
  },
  {
    path: ROUTE_PATHS.ACHIEVEMENTS,
    title: 'Achievements',
    eyebrow: 'Milestone Badges',
    description: 'Local badge progress showcase adapted from Android AchievementsScreen.',
    role: 'athlete',
    backendStatus: 'simulated',
  },
  {
    path: ROUTE_PATHS.RACE_LOG,
    title: 'Race Log',
    eyebrow: 'Completed & Upcoming Registrations',
    description: 'Track your registered and completed events synced with MySQL registrations.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['user_registrations.php'],
  },
  {
    path: ROUTE_PATHS.ORGANIZER,
    title: 'Organizer Dashboard',
    eyebrow: 'Event & Club Operations',
    description: 'Live events, active challenge participation, and managed clubs from the PHP backend.',
    role: 'organizer',
    backendStatus: 'verified',
    endpoints: ['events_list.php', 'challenges_list.php', 'clubs_list.php'],
  },
  {
    path: ROUTE_PATHS.PROFILE,
    title: 'Athlete Profile',
    eyebrow: 'Identity & Sports',
    description: 'Manage your athlete bio, location, sports preferences, and follower connections.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['profile_get.php', 'user_community_profile.php'],
  },
  {
    path: ROUTE_PATHS.EDIT_PROFILE,
    title: 'Edit Profile',
    eyebrow: 'Profile Settings',
    description: 'Update name, phone, location, preferred sports, and athlete bio.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['profile_update.php'],
  },
  {
    path: ROUTE_PATHS.NOTIFICATIONS,
    title: 'Notifications',
    eyebrow: 'Alerts & Reminders',
    description: 'Read account updates, challenge reminders, and mark notifications as read.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['notifications_get.php', 'notifications_mark_read.php'],
  },
  {
    path: ROUTE_PATHS.SETTINGS,
    title: 'Settings & Appearance',
    eyebrow: 'Theme, Palette & Session',
    description: 'Configure theme mode, 9 accent palettes, visual style, and session controls.',
    role: 'athlete',
    backendStatus: 'verified',
    endpoints: ['appearance_get.php', 'appearance_update.php', 'logout.php'],
  },
  {
    path: ROUTE_PATHS.HELP,
    title: 'Help & Support',
    eyebrow: 'Documentation & FAQs',
    description: 'Platform guidance, telemetry troubleshooting, and privacy notes.',
    role: 'athlete',
    backendStatus: 'design-system',
  },
];

export function resolveRouteMeta(pathname: string): RouteScreenMeta {
  const exact = ROUTE_CATALOG.find((item) => item.path === pathname);
  if (exact) return exact;

  if (pathname.startsWith('/routes/')) {
    return {
      path: pathname,
      title: 'Route Details',
      eyebrow: 'Saved Course Telemetry',
      description: 'Inspect distance, elevation, turn instructions, and map geometry.',
      role: 'athlete',
      backendStatus: 'verified',
      endpoints: ['route_details.php', 'saved_routes_update.php'],
    };
  }
  if (pathname.startsWith('/community/clubs/')) {
    return {
      path: pathname,
      title: 'Club Workspace',
      eyebrow: 'Club Members & Requests',
      description: 'View club roster, invite code, membership requests, and club feed.',
      role: 'athlete',
      backendStatus: 'verified',
      endpoints: ['club_details.php', 'club_requests.php'],
    };
  }
  if (pathname.startsWith('/community/challenges/')) {
    return {
      path: pathname,
      title: 'Challenge Leaderboard',
      eyebrow: 'Competition Standings',
      description: 'Live challenge target progress and ranked participant leaderboard.',
      role: 'athlete',
      backendStatus: 'verified',
      endpoints: ['challenge_details.php', 'challenge_leaderboard.php'],
    };
  }
  if (pathname.endsWith('/enter')) {
    return {
      path: pathname,
      title: 'Race Entry',
      eyebrow: 'Registration Checkout (Preview)',
      description: 'Simulated race category and entry preview adapted from Android RaceEntryScreen.',
      role: 'athlete',
      backendStatus: 'simulated',
    };
  }
  if (pathname.endsWith('/confirmed')) {
    return {
      path: pathname,
      title: 'Entry Confirmed',
      eyebrow: 'Pass Summary (Preview)',
      description: 'Simulated confirmation receipt adapted from Android ConfirmedScreen.',
      role: 'athlete',
      backendStatus: 'simulated',
    };
  }
  if (pathname.startsWith('/events/')) {
    return {
      path: pathname,
      title: 'Race Day Details',
      eyebrow: 'Event Specification',
      description: 'Venue, distance, entry fee, and registration status.',
      role: 'athlete',
      backendStatus: 'verified',
      endpoints: ['events_list.php', 'event_register.php'],
    };
  }

  return ROUTE_CATALOG[0];
}
