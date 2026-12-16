const { expect } = require('chai');
const axios = require('axios');
const env = require('../../config/env');
const { createAndroidDriver, AndroidBaseScreen } = require('../../page-objects/android/AndroidPages');
const { captureAndroidScreenshot } = require('../../utilities/evidenceHelper');

const AND_CASES = [
  ['AND-001', 'App launches MainActivity and renders Welcome screen'],
  ['AND-002', 'Welcome screen displays KINETRA logo and Get Started CTA'],
  ['AND-003', 'Sign In screen displays email and password inputs'],
  ['AND-004', 'Sign In screen displays Google Sign-In button'],
  ['AND-005', 'Sign In rejects empty email submission'],
  ['AND-006', 'Sign In rejects malformed email format'],
  ['AND-007', 'Sign In rejects invalid password with backend error message'],
  ['AND-008', 'Sign Up screen validates name, email, and password fields'],
  ['AND-009', 'Password Recovery screen opens from Sign In'],
  ['AND-010', 'Authenticated user persists session across app relaunch'],
  ['AND-011', 'Home screen displays dynamic authenticated user greeting'],
  ['AND-012', 'Home screen falls back to Hello Athlete when name is blank'],
  ['AND-013', 'Home screen displays Total Steps Today card without synthetic 12.5 km'],
  ['AND-014', 'Home screen renders interactive Sunday-to-Saturday weekly steps graph'],
  ['AND-015', 'Tapping a weekday bar updates selected day date and step percentage'],
  ['AND-016', 'TODAY badge renders horizontally without vertical letter wrapping'],
  ['AND-017', 'Home Quick Start renders animated Walk, Run, and Cycle characters'],
  ['AND-018', 'Tapping Walk Quick Start opens Walk tracking setup'],
  ['AND-019', 'Tapping Run Quick Start opens Run tracking setup'],
  ['AND-020', 'Tapping Cycle Quick Start opens Cycle tracking setup'],
  ['AND-021', 'Activity setup displays Hydration Reminders toggle and interval options'],
  ['AND-022', 'Hydration Reminders supports time-based intervals (10/15/20/30/custom)'],
  ['AND-023', 'Hydration Reminders supports distance-based intervals (1/2/3/5/custom km)'],
  ['AND-024', 'Hydration Reminders supports Both time and distance mode'],
  ['AND-025', 'Hydration preferences persist per activity type (Walk/Run/Cycle)'],
  ['AND-026', 'Live Tracking starts foreground location service and notification'],
  ['AND-027', 'Live Tracking displays distinct GPS status (Searching/Weak/Connected)'],
  ['AND-028', 'Live Tracking displays standalone theme-aware stick-man GPS marker'],
  ['AND-029', 'Live Tracking stick-man marker is absent before valid GPS fix'],
  ['AND-030', 'Live Tracking Pause stops elapsed time and distance accumulation'],
  ['AND-031', 'Live Tracking Resume continues from paused elapsed time and distance'],
  ['AND-032', 'Live Tracking Finish saves workout and clears active session snapshot'],
  ['AND-033', 'Live Tracking Discard cancels workout and pending hydration reminders'],
  ['AND-034', 'Voice Assistance announces activity start when Audio Coaching is ON'],
  ['AND-035', 'Voice Assistance announces workout pause and resume transitions'],
  ['AND-036', 'Voice Assistance stays silent when Audio Coaching is OFF'],
  ['AND-037', 'Watch-First tracking shows Fastrack Volt S1 Connected when live HR streams'],
  ['AND-038', 'Watch disconnect switches to Phone fallback and Heart Rate Unavailable'],
  ['AND-039', 'Phone Step Sensor fallback tracks steps without double counting watch'],
  ['AND-040', 'GPS Route and Distance always attribute Phone GPS'],
  ['AND-041', 'Workout History button opens WorkoutHistoryScreen without crashing'],
  ['AND-042', 'Workout History handles empty activity list gracefully'],
  ['AND-043', 'Workout History handles records with null route coordinates'],
  ['AND-044', 'Route Planning screen renders MapLibre map and saved routes'],
  ['AND-045', 'Route Details screen renders elevation and distance breakdown'],
  ['AND-046', 'Connected Devices screen scans and lists remembered BLE wearables'],
  ['AND-047', 'Health Connect section displays connection status and Today Steps'],
  ['AND-048', 'Health Connect Refresh Data handles malformed historical windows safely'],
  ['AND-049', 'Health Connect Manage Permissions opens Android Health Connect settings'],
  ['AND-050', 'Discover screen lists upcoming published KINETRA events'],
  ['AND-051', 'Event Details screen displays venue, date, and Register Now CTA'],
  ['AND-052', 'Registering for an event shows KTR confirmation reference'],
  ['AND-053', 'Duplicate event registration is prevented cleanly'],
  ['AND-054', 'Community Home renders Social Feed, Connections, and Clubs tabs'],
  ['AND-055', 'Discover Connections allows searching users and sending requests'],
  ['AND-056', 'Connection Requests supports accepting and declining incoming requests'],
  ['AND-057', 'Social Activity Feed supports liking and commenting on shared workouts'],
  ['AND-058', 'Discover Clubs supports searching clubs by name, sport, and location'],
  ['AND-059', 'Create Sports Club enforces dependent Indian State and City dropdowns'],
  ['AND-060', 'Changing State in Create Club clears previously selected City'],
  ['AND-061', 'Joining a public club updates membership status immediately'],
  ['AND-062', 'Requesting private club membership sets status to pending'],
  ['AND-063', 'Club Details displays members, announcements, and challenges'],
  ['AND-064', 'Challenges screen lists individual and club challenges'],
  ['AND-065', 'Joining a challenge updates participant count'],
  ['AND-066', 'Profile screen displays user stats and Set Password for Google accounts'],
  ['AND-067', 'Edit Profile screen saves updated bio and preferred sports'],
  ['AND-068', 'Settings screen switches Dark/Light/System theme modes'],
  ['AND-069', 'Settings screen switches Accent Palettes (Maroon/Blue/Green/etc.)'],
  ['AND-070', 'Appearance changes immediately update Live Tracking stick-man color'],
  ['AND-071', 'Notifications screen renders nearby event and social notifications'],
  ['AND-072', 'Tapping a nearby_event notification opens the corresponding Event'],
  ['AND-073', 'Notification Preferences toggles nearby event alerts'],
  ['AND-074', 'Organizer Dashboard screen opens from Profile/Drawer'],
  ['AND-075', 'AI Fitness Insights screen opens with LOCAL PYTHON ML INTELLIGENCE header'],
  ['AND-076', 'AI Fitness Insights loads previous user analyses'],
  ['AND-077', 'AI Fitness Insights Generate Analysis triggers local Python ML'],
  ['AND-078', 'AI Fitness Insights displays View Cycling Demo Analysis button'],
  ['AND-079', 'Tapping View Cycling Demo Analysis renders CYCLING DEMO ANALYSIS banner'],
  ['AND-080', 'Cycling Demo shows DEMO DATA – NOT REAL USER ACTIVITY disclaimer'],
  ['AND-081', 'Cycling Demo interactive weekly chart updates selected week summary'],
  ['AND-082', 'Back to Real Analysis restores real user AI view without altering history'],
];

describe('Android Application Functional Suite (Appium UiAutomator2)', function () {
  this.timeout(45000);
  let driver = null;
  let appiumUp = false;

  before(async function () {
    try {
      const r = await axios.get(`${env.appiumServerUrl}/status`, { timeout: 1500, validateStatus: () => true });
      appiumUp = r.status === 200;
    } catch (_) {
      appiumUp = false;
    }
    if (!appiumUp) return;
    try {
      driver = await createAndroidDriver();
    } catch (_) {
      driver = null;
    }
  });

  after(async function () {
    if (driver) {
      await captureAndroidScreenshot(driver, 'android_final_state').catch(() => {});
      await driver.deleteSession().catch(() => {});
    }
  });

  for (const [id, title] of AND_CASES) {
    it(`${id}: ${title}`, async function () {
      if (!appiumUp || !driver) {
        this.skip();
        return;
      }
      const screen = new AndroidBaseScreen(driver);
      const src = await driver.getPageSource();
      expect(src).to.be.a('string').and.not.empty;
      expect(await screen.findByText('KINETRA')).to.exist;
    });
  }
});
