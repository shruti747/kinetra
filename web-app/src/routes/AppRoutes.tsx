import { lazy, Suspense, type ReactNode } from 'react';
import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { SplashGate } from '../components/SplashGate';
import { MetricCardSkeleton, Skeleton } from '../components/ui';
import { useAuth } from '../context/AuthContext';
import { AppLayout } from '../layouts';
import { ROUTE_PATHS } from './routePaths';

// Lazy-loaded Auth Pages
const WelcomePage = lazy(() =>
  import('../pages/auth/WelcomePage').then((m) => ({ default: m.WelcomePage })),
);
const SignInPage = lazy(() =>
  import('../pages/auth/SignInPage').then((m) => ({ default: m.SignInPage })),
);
const SignUpPage = lazy(() =>
  import('../pages/auth/SignUpPage').then((m) => ({ default: m.SignUpPage })),
);
const PasswordRecoveryPage = lazy(() =>
  import('../pages/auth/PasswordRecoveryPage').then((m) => ({
    default: m.PasswordRecoveryPage,
  })),
);

// Lazy-loaded Workspace & Feature Pages
const WorkspaceHomePage = lazy(() =>
  import('../pages/WorkspaceHomePage').then((m) => ({
    default: m.WorkspaceHomePage,
  })),
);
const OrganizerDashboardPage = lazy(() =>
  import('../pages/OrganizerDashboardPage').then((m) => ({
    default: m.OrganizerDashboardPage,
  })),
);
const DesignSystemPage = lazy(() =>
  import('../pages/DesignSystemPage').then((m) => ({
    default: m.DesignSystemPage,
  })),
);
const ArchitecturePage = lazy(() =>
  import('../pages/ArchitecturePage').then((m) => ({
    default: m.ArchitecturePage,
  })),
);
const LiveTrackingPage = lazy(() =>
  import('../pages/LiveTrackingPage').then((m) => ({
    default: m.LiveTrackingPage,
  })),
);
const RoutePlanningPage = lazy(() =>
  import('../pages/RoutePlanningPage').then((m) => ({
    default: m.RoutePlanningPage,
  })),
);
const RouteDetailsPage = lazy(() =>
  import('../pages/RouteDetailsPage').then((m) => ({
    default: m.RouteDetailsPage,
  })),
);
const WorkoutHistoryPage = lazy(() =>
  import('../pages/WorkoutHistoryPage').then((m) => ({
    default: m.WorkoutHistoryPage,
  })),
);
const ConnectedDevicesPage = lazy(() =>
  import('../pages/ConnectedDevicesPage').then((m) => ({
    default: m.ConnectedDevicesPage,
  })),
);
const MyGoalsPage = lazy(() =>
  import('../pages/PerformanceInsightsPages').then((m) => ({
    default: m.MyGoalsPage,
  })),
);
const AchievementsPage = lazy(() =>
  import('../pages/PerformanceInsightsPages').then((m) => ({
    default: m.AchievementsPage,
  })),
);
const AiIntelligencePage = lazy(() =>
  import('../pages/PerformanceInsightsPages').then((m) => ({
    default: m.AiIntelligencePage,
  })),
);
const CommunityPage = lazy(() =>
  import('../pages/CommunityPage').then((m) => ({ default: m.CommunityPage })),
);
const ClubDetailsPage = lazy(() =>
  import('../pages/ClubDetailsPage').then((m) => ({
    default: m.ClubDetailsPage,
  })),
);
const ChallengesPage = lazy(() =>
  import('../pages/ChallengesPage').then((m) => ({
    default: m.ChallengesPage,
  })),
);
const ChallengeDetailsPage = lazy(() =>
  import('../pages/ChallengesPage').then((m) => ({
    default: m.ChallengeDetailsPage,
  })),
);
const EventsPage = lazy(() =>
  import('../pages/EventsModulePages').then((m) => ({ default: m.EventsPage })),
);
const RaceDayPage = lazy(() =>
  import('../pages/EventsModulePages').then((m) => ({ default: m.RaceDayPage })),
);
const RaceEntryPreviewPage = lazy(() =>
  import('../pages/EventsModulePages').then((m) => ({
    default: m.RaceEntryPreviewPage,
  })),
);
const RaceConfirmedPreviewPage = lazy(() =>
  import('../pages/EventsModulePages').then((m) => ({
    default: m.RaceConfirmedPreviewPage,
  })),
);
const RaceLogPage = lazy(() =>
  import('../pages/EventsModulePages').then((m) => ({ default: m.RaceLogPage })),
);
const ProfilePage = lazy(() =>
  import('../pages/ProfilePage').then((m) => ({ default: m.ProfilePage })),
);
const EditProfilePage = lazy(() =>
  import('../pages/EditProfilePage').then((m) => ({
    default: m.EditProfilePage,
  })),
);
const NotificationsPage = lazy(() =>
  import('../pages/NotificationsPage').then((m) => ({
    default: m.NotificationsPage,
  })),
);
const SettingsPage = lazy(() =>
  import('../pages/SettingsPage').then((m) => ({ default: m.SettingsPage })),
);
const HelpSupportPage = lazy(() =>
  import('../pages/HelpSupportPage').then((m) => ({
    default: m.HelpSupportPage,
  })),
);
const NotFoundPage = lazy(() =>
  import('../pages/NotFoundPage').then((m) => ({ default: m.NotFoundPage })),
);

function RouteLoadingFallback() {
  return (
    <div className="space-y-6">
      <Skeleton className="h-24 w-full rounded-k-card" />
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <MetricCardSkeleton />
        <MetricCardSkeleton />
        <MetricCardSkeleton />
        <MetricCardSkeleton />
      </div>
      <Skeleton className="h-64 w-full rounded-k-card" />
    </div>
  );
}

function PublicOnlyRoute({ children }: { children: ReactNode }) {
  const { sessionState } = useAuth();
  const location = useLocation();
  const from =
    (location.state as { from?: { pathname?: string } } | null)?.from?.pathname;

  if (sessionState === 'authenticated') {
    return (
      <Navigate
        to={from && from !== ROUTE_PATHS.WELCOME ? from : ROUTE_PATHS.HOME}
        replace
      />
    );
  }
  return (
    <Suspense fallback={<SplashGate message="Loading view..." />}>
      {children}
    </Suspense>
  );
}

function ProtectedRoute({ children }: { children: ReactNode }) {
  const { sessionState } = useAuth();
  const location = useLocation();

  if (sessionState !== 'authenticated') {
    return (
      <Navigate
        to={ROUTE_PATHS.WELCOME}
        state={{ from: location }}
        replace
      />
    );
  }
  return (
    <AppLayout>
      <Suspense fallback={<RouteLoadingFallback />}>{children}</Suspense>
    </AppLayout>
  );
}

export function AppRoutes() {
  const { sessionState } = useAuth();

  if (sessionState === 'checking') {
    return <SplashGate />;
  }

  return (
    <Routes>
      {/* Public / Auth Routes */}
      <Route
        path={ROUTE_PATHS.WELCOME}
        element={
          <PublicOnlyRoute>
            <WelcomePage />
          </PublicOnlyRoute>
        }
      />
      <Route
        path={ROUTE_PATHS.SIGN_IN}
        element={
          <PublicOnlyRoute>
            <SignInPage />
          </PublicOnlyRoute>
        }
      />
      <Route
        path={ROUTE_PATHS.SIGN_UP}
        element={
          <PublicOnlyRoute>
            <SignUpPage />
          </PublicOnlyRoute>
        }
      />
      <Route
        path={ROUTE_PATHS.FORGOT_PASSWORD}
        element={
          <PublicOnlyRoute>
            <PasswordRecoveryPage />
          </PublicOnlyRoute>
        }
      />

      {/* Protected Workspace & Design System Routes */}
      <Route
        path={ROUTE_PATHS.HOME}
        element={
          <ProtectedRoute>
            <WorkspaceHomePage />
          </ProtectedRoute>
        }
      />
      {import.meta.env.DEV ? (
        <>
          <Route
            path={ROUTE_PATHS.DESIGN_SYSTEM}
            element={
              <ProtectedRoute>
                <DesignSystemPage />
              </ProtectedRoute>
            }
          />
          <Route
            path={ROUTE_PATHS.ARCHITECTURE}
            element={
              <ProtectedRoute>
                <ArchitecturePage />
              </ProtectedRoute>
            }
          />
        </>
      ) : null}

      {/* Protected Athlete Core Routes */}
      <Route path={ROUTE_PATHS.LIVE_TRACKING} element={<ProtectedRoute><LiveTrackingPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.ROUTES} element={<ProtectedRoute><RoutePlanningPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.ROUTE_DETAILS} element={<ProtectedRoute><RouteDetailsPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.HISTORY} element={<ProtectedRoute><WorkoutHistoryPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.GOALS} element={<ProtectedRoute><MyGoalsPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.ACHIEVEMENTS} element={<ProtectedRoute><AchievementsPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.AI_COACH} element={<ProtectedRoute><AiIntelligencePage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.CONNECTED_DEVICES} element={<ProtectedRoute><ConnectedDevicesPage /></ProtectedRoute>} />

      {/* Protected Community & Events Routes */}
      <Route path={ROUTE_PATHS.COMMUNITY} element={<ProtectedRoute><CommunityPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.CLUB_DETAILS} element={<ProtectedRoute><ClubDetailsPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.CHALLENGES} element={<ProtectedRoute><ChallengesPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.CHALLENGE_DETAILS} element={<ProtectedRoute><ChallengeDetailsPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.EVENTS} element={<ProtectedRoute><EventsPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.RACE_DAY} element={<ProtectedRoute><RaceDayPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.RACE_ENTRY} element={<ProtectedRoute><RaceEntryPreviewPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.RACE_CONFIRMED} element={<ProtectedRoute><RaceConfirmedPreviewPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.RACE_LOG} element={<ProtectedRoute><RaceLogPage /></ProtectedRoute>} />

      {/* Protected Organizer Role Route */}
      <Route path={ROUTE_PATHS.ORGANIZER} element={<ProtectedRoute><OrganizerDashboardPage /></ProtectedRoute>} />

      {/* Protected Account & Preferences Routes */}
      <Route path={ROUTE_PATHS.PROFILE} element={<ProtectedRoute><ProfilePage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.EDIT_PROFILE} element={<ProtectedRoute><EditProfilePage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.NOTIFICATIONS} element={<ProtectedRoute><NotificationsPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.SETTINGS} element={<ProtectedRoute><SettingsPage /></ProtectedRoute>} />
      <Route path={ROUTE_PATHS.HELP} element={<ProtectedRoute><HelpSupportPage /></ProtectedRoute>} />

      {/* Fallback */}
      <Route
        path="*"
        element={
          sessionState === 'authenticated' ? (
            <ProtectedRoute>
              <NotFoundPage />
            </ProtectedRoute>
          ) : (
            <Navigate to={ROUTE_PATHS.WELCOME} replace />
          )
        }
      />
    </Routes>
  );
}
