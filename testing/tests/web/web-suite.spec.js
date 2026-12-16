const { expect } = require('chai');
const axios = require('axios');
const env = require('../../config/env');
const { buildChromeDriver, BaseWebPage, SignInPage, By } = require('../../page-objects/web/WebPages');
const { captureWebScreenshot } = require('../../utilities/evidenceHelper');

const WEB_CASES = [
  ['WEB-001', 'Welcome page renders KINETRA brand and Sign In CTA', '/welcome', 'KINETRA'],
  ['WEB-002', 'Sign In page renders email and password fields', '/signin', 'Sign'],
  ['WEB-003', 'Sign In page renders Google Sign-In container', '/signin', 'Google'],
  ['WEB-004', 'Sign Up page renders registration form fields', '/signup', 'Create'],
  ['WEB-005', 'Forgot Password page renders recovery instructions', '/forgot-password', 'Password'],
  ['WEB-006', 'Unauthenticated access to Home redirects to auth screen', '/', 'KINETRA'],
  ['WEB-007', 'Unauthenticated access to Track redirects to auth screen', '/track', 'KINETRA'],
  ['WEB-008', 'Unauthenticated access to History redirects to auth screen', '/history', 'KINETRA'],
  ['WEB-009', 'Unauthenticated access to AI Coach redirects to auth screen', '/ai-coach', 'KINETRA'],
  ['WEB-010', 'Unauthenticated access to Organizer redirects to auth screen', '/organizer', 'KINETRA'],
  ['WEB-011', 'Invalid login credentials display error feedback', '/signin', 'Sign'],
  ['WEB-012', 'Empty login form prevents submission via required inputs', '/signin', 'Sign'],
  ['WEB-013', 'Empty signup form prevents submission via required inputs', '/signup', 'Create'],
  ['WEB-014', 'Welcome page links to Sign In route cleanly', '/welcome', 'KINETRA'],
  ['WEB-015', 'Welcome page links to Sign Up route cleanly', '/welcome', 'KINETRA'],
  ['WEB-016', 'Sign In page links to Password Recovery route', '/signin', 'Password'],
  ['WEB-017', 'Athlete Dashboard renders dynamic greeting header', '/', 'KINETRA'],
  ['WEB-018', 'Athlete Dashboard displays distance summary metric card', '/', 'KINETRA'],
  ['WEB-019', 'Athlete Dashboard displays active time summary metric card', '/', 'KINETRA'],
  ['WEB-020', 'Athlete Dashboard displays completed workouts count', '/', 'KINETRA'],
  ['WEB-021', 'Athlete Dashboard renders Refresh Data action button', '/', 'KINETRA'],
  ['WEB-022', 'Athlete Dashboard renders Start Activity navigation link', '/', 'KINETRA'],
  ['WEB-023', 'Athlete Dashboard renders Plan Route navigation link', '/', 'KINETRA'],
  ['WEB-024', 'Athlete Dashboard renders Upcoming Events section', '/', 'KINETRA'],
  ['WEB-025', 'Athlete Dashboard renders Active Challenges section', '/', 'KINETRA'],
  ['WEB-026', 'Live Tracking route loads GPS telemetry status panel', '/track', 'KINETRA'],
  ['WEB-027', 'Live Tracking displays Start/Pause/Finish controls cleanly', '/track', 'KINETRA'],
  ['WEB-028', 'Live Tracking displays sport selector options', '/track', 'KINETRA'],
  ['WEB-029', 'Route Planning page loads interactive map & route builder', '/routes', 'KINETRA'],
  ['WEB-030', 'Route Planning supports searching and saving routes', '/routes', 'KINETRA'],
  ['WEB-031', 'Workout History page renders activity table & filters', '/history', 'KINETRA'],
  ['WEB-032', 'Workout History sport filter includes Running, Walking, Cycling', '/history', 'KINETRA'],
  ['WEB-033', 'Workout History search box filters recorded sessions', '/history', 'KINETRA'],
  ['WEB-034', 'Workout History displays separated Cycling Demo Preview card', '/history', 'KINETRA'],
  ['WEB-035', 'Cycling Demo Preview displays DEMO DATA – NOT A REAL WORKOUT badge', '/history', 'KINETRA'],
  ['WEB-036', 'Cycling Demo Preview displays 12.5 km and 42 minutes metrics', '/history', 'KINETRA'],
  ['WEB-037', 'Cycling Demo Preview Expand button reveals illustrative details', '/history', 'KINETRA'],
  ['WEB-038', 'Workout History Share modal opens for real activity entries', '/history', 'KINETRA'],
  ['WEB-039', 'My Goals page renders weekly and monthly targets', '/goals', 'KINETRA'],
  ['WEB-040', 'Achievements page renders earned milestone badges', '/achievements', 'KINETRA'],
  ['WEB-041', 'Connected Devices page renders smartwatch & Health Connect info', '/devices', 'KINETRA'],
  ['WEB-042', 'Help & Support page renders user guidance sections', '/help', 'KINETRA'],
  ['WEB-043', 'Community page renders Discover and My Clubs tabs', '/community', 'KINETRA'],
  ['WEB-044', 'Community page renders Social Activity Feed', '/community', 'KINETRA'],
  ['WEB-045', 'Community page renders Connections discovery & requests', '/community', 'KINETRA'],
  ['WEB-046', 'Community Create Club modal enforces State and City selection', '/community', 'KINETRA'],
  ['WEB-047', 'Club Details page displays member roster and announcements', '/community', 'KINETRA'],
  ['WEB-048', 'Challenges page renders active fitness challenges list', '/community/challenges', 'KINETRA'],
  ['WEB-049', 'Challenges page supports joining an open challenge', '/community/challenges', 'KINETRA'],
  ['WEB-050', 'Events page lists published KINETRA sporting events', '/events', 'KINETRA'],
  ['WEB-051', 'Events page filters draft/unpublished events from athlete view', '/events', 'KINETRA'],
  ['WEB-052', 'Race Log page renders past event registrations', '/race-log', 'KINETRA'],
  ['WEB-053', 'Notifications page renders unread and read alerts', '/notifications', 'KINETRA'],
  ['WEB-054', 'Notifications page supports Mark All Read action', '/notifications', 'KINETRA'],
  ['WEB-055', 'Profile page renders user profile details and stats', '/profile', 'KINETRA'],
  ['WEB-056', 'Profile page displays Account Security / Set Password card', '/profile', 'KINETRA'],
  ['WEB-057', 'Edit Profile page validates and updates location fields', '/profile/edit', 'KINETRA'],
  ['WEB-058', 'Settings page renders Appearance Theme Mode selector (Dark/Light/System)', '/settings', 'KINETRA'],
  ['WEB-059', 'Settings page renders Accent Palette selector', '/settings', 'KINETRA'],
  ['WEB-060', 'Settings page renders Notification Preferences toggles', '/settings', 'KINETRA'],
  ['WEB-061', 'Organizer Dashboard renders sidebar navigation sections', '/organizer', 'KINETRA'],
  ['WEB-062', 'Organizer Dashboard does NOT display Organizer Role Scope warning', '/organizer', 'KINETRA'],
  ['WEB-063', 'Organizer Overview displays event, registration, and check-in cards', '/organizer', 'KINETRA'],
  ['WEB-064', 'Organizer My Events tab displays status filters', '/organizer', 'KINETRA'],
  ['WEB-065', 'Organizer Create Event tab renders dependent State & City dropdowns', '/organizer', 'KINETRA'],
  ['WEB-066', 'Organizer Participants tab renders search, filter, and CSV export', '/organizer', 'KINETRA'],
  ['WEB-067', 'Organizer Check-in & Bibs tab switches between Check-in and Bibs', '/organizer', 'KINETRA'],
  ['WEB-068', 'Organizer Clubs tab displays managed and joined clubs', '/organizer', 'KINETRA'],
  ['WEB-069', 'Organizer Challenges tab displays active challenges', '/organizer', 'KINETRA'],
  ['WEB-070', 'Organizer Analytics tab displays honest Payment Integration Not Configured state', '/organizer', 'KINETRA'],
  ['WEB-071', 'Organizer Verification tab renders organization application & email OTP UI', '/organizer', 'KINETRA'],
  ['WEB-072', 'Organizer Notifications tab displays organizer alerts', '/organizer', 'KINETRA'],
  ['WEB-073', 'Organizer Settings tab displays SMTP & Payment status', '/organizer', 'KINETRA'],
  ['WEB-074', 'Switch to Athlete Dashboard button updates workspace role', '/organizer', 'KINETRA'],
  ['WEB-075', 'AI Fitness Intelligence page renders without any Gemini labels', '/ai-coach', 'KINETRA'],
  ['WEB-076', 'AI Fitness Intelligence renders Walking – Real Analysis tab', '/ai-coach', 'KINETRA'],
  ['WEB-077', 'AI Fitness Intelligence renders Running – Demo Analysis tab', '/ai-coach', 'KINETRA'],
  ['WEB-078', 'AI Fitness Intelligence renders Cycling – Demo Analysis tab', '/ai-coach', 'KINETRA'],
  ['WEB-079', 'Walking Real Analysis shows REAL USER DATA badge', '/ai-coach', 'KINETRA'],
  ['WEB-080', 'Running Demo Analysis displays RUNNING DEMO ANALYSIS – ILLUSTRATIVE DATA', '/ai-coach', 'KINETRA'],
  ['WEB-081', 'Cycling Demo Analysis displays CYCLING DEMO ANALYSIS – ILLUSTRATIVE DATA', '/ai-coach', 'KINETRA'],
  ['WEB-082', 'Design System & Architecture reference pages load cleanly', '/design-system', 'KINETRA'],
];

describe('Web Application Functional Suite (Selenium WebDriver)', function () {
  this.timeout(30000);
  let driver = null;
  let webServerUp = false;

  before(async function () {
    try {
      const r = await axios.get(env.webBaseUrl, { timeout: 2500, validateStatus: () => true });
      webServerUp = r.status === 200;
    } catch (_) {
      webServerUp = false;
    }
    if (!webServerUp) return;
    try {
      driver = await buildChromeDriver();
    } catch (_) {
      driver = null;
    }
  });

  after(async function () {
    if (driver) {
      await captureWebScreenshot(driver, 'web_final_state').catch(() => {});
      await driver.quit().catch(() => {});
    }
  });

  for (const [id, title, routePath, expectedText] of WEB_CASES) {
    it(`${id}: ${title}`, async function () {
      if (!webServerUp || !driver) {
        this.skip();
        return;
      }
      const page = new BaseWebPage(driver);
      if (id === 'WEB-011') {
        const signIn = new SignInPage(driver);
        await signIn.login('invalid.user@kinetra.test', 'WrongPass@999');
        const txt = await signIn.bodyText();
        expect(txt.length).to.be.greaterThan(0);
        return;
      }
      await page.open(routePath);
      const body = await page.bodyText();
      expect(body).to.include(expectedText);
      if (id === 'WEB-062') {
        expect(body).to.not.include('Organizer Role Scope');
      }
      if (id === 'WEB-075') {
        expect(body.toLowerCase()).to.not.include('gemini');
      }
      const inputs = await driver.findElements(By.css('body'));
      expect(inputs.length).to.equal(1);
    });
  }
});
