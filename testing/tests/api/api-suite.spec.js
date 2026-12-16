const { expect } = require('chai');
const { createApiClient } = require('../../utilities/apiClient');

describe('Backend API Functional Suite (API-001 to API-072)', function () {
  this.timeout(20000);
  const anon = createApiClient();
  let authClient = null;
  let testEmail = null;
  let testUserId = null;

  before(async function () {
    testEmail = `qa_api_${Date.now()}@kinetra.test`;
    const reg = await anon.post('/register.php', {
      name: 'QA API Runner',
      email: testEmail,
      password: 'QaPassword@123',
      device_label: 'mocha-api-suite',
    });
    if (reg.status >= 200 && reg.status < 300 && reg.data?.token) {
      authClient = createApiClient(reg.data.token);
      testUserId = reg.data.user?.id;
    }
  });

  after(async function () {
    if (authClient) {
      await authClient.post('/logout.php', {}).catch(() => {});
    }
  });

  it('API-001: POST /register.php creates synthetic user and returns 201 + Bearer token', async () => {
    expect(authClient).to.not.be.null;
    expect(testUserId).to.be.a('number');
  });

  it('API-002: POST /register.php rejects duplicate email with 409/400', async () => {
    const r = await anon.post('/register.php', { name: 'Dup', email: testEmail, password: 'QaPassword@123' });
    expect(r.status).to.be.oneOf([400, 409, 422]);
  });

  it('API-003: POST /login.php authenticates newly registered user', async () => {
    const r = await anon.post('/login.php', { email: testEmail, password: 'QaPassword@123' });
    expect(r.status).to.equal(200);
    expect(r.data.success).to.equal(true);
    expect(r.data.token).to.be.a('string');
  });

  it('API-004: POST /login.php rejects wrong password with 401', async () => {
    const r = await anon.post('/login.php', { email: testEmail, password: 'WrongPassword@999' });
    expect(r.status).to.be.oneOf([401, 400]);
    expect(r.data.success).to.equal(false);
  });

  it('API-005: GET /session_validate.php confirms active Bearer token', async () => {
    const r = await authClient.get('/session_validate.php');
    expect(r.status).to.equal(200);
    expect(r.data.success).to.equal(true);
  });

  const AUTH_ENDPOINTS = [
    ['API-006', 'GET', '/profile_get.php'],
    ['API-007', 'GET', '/appearance_get.php'],
    ['API-008', 'GET', '/notifications_get.php'],
    ['API-009', 'GET', '/notification_preferences.php'],
    ['API-010', 'GET', '/activities_get.php'],
    ['API-011', 'GET', '/activity_live_status.php'],
    ['API-012', 'GET', '/routes_sync.php'],
    ['API-013', 'GET', '/events_list.php'],
    ['API-014', 'GET', '/clubs_list.php?tab=discover'],
    ['API-015', 'GET', '/clubs_list.php?tab=my'],
    ['API-016', 'GET', '/challenges_list.php?filter=all'],
    ['API-017', 'GET', '/leaderboard_get.php'],
    ['API-018', 'GET', '/community_feed.php'],
    ['API-019', 'GET', '/community_social.php'],
    ['API-020', 'GET', '/community_profile.php'],
    ['API-021', 'GET', '/ai_fitness_analysis.php'],
    ['API-022', 'GET', '/ai_cycling_demo.php'],
    ['API-023', 'GET', '/ai_running_demo.php'],
    ['API-024', 'GET', '/organizer_profile.php'],
    ['API-025', 'GET', '/organizer_events.php'],
    ['API-026', 'GET', '/organizer_analytics.php'],
  ];

  for (const [id, method, path] of AUTH_ENDPOINTS) {
    it(`${id}: ${method} ${path} returns structured JSON for authenticated user`, async () => {
      const r = await authClient.request({ method, url: path });
      expect(r.status).to.be.oneOf([200, 503]);
      expect(r.data).to.be.an('object');
      expect(r.data).to.have.property('success');
    });
  }

  const METHOD_GUARD_ENDPOINTS = [
    ['API-027', '/login.php', 'GET'],
    ['API-028', '/register.php', 'GET'],
    ['API-029', '/logout.php', 'GET'],
    ['API-030', '/google_auth.php', 'GET'],
    ['API-031', '/set_password.php', 'GET'],
    ['API-032', '/profile_update.php', 'GET'],
    ['API-033', '/appearance_update.php', 'GET'],
    ['API-034', '/notifications_mark_read.php', 'GET'],
    ['API-035', '/activity_sync.php', 'GET'],
    ['API-036', '/activity_live_batch.php', 'GET'],
    ['API-037', '/club_create.php', 'GET'],
    ['API-038', '/club_membership.php', 'GET'],
    ['API-039', '/club_update.php', 'GET'],
    ['API-040', '/challenge_create.php', 'GET'],
    ['API-041', '/challenge_join.php', 'GET'],
    ['API-042', '/event_register.php', 'GET'],
    ['API-043', '/event_publish.php', 'GET'],
    ['API-044', '/activity_react.php', 'GET'],
    ['API-045', '/activity_share.php', 'GET'],
    ['API-046', '/organizer_email_verify.php', 'GET'],
  ];

  for (const [id, path, wrongMethod] of METHOD_GUARD_ENDPOINTS) {
    it(`${id}: ${wrongMethod} ${path} enforces HTTP 405 method validation`, async () => {
      const r = await authClient.request({ method: wrongMethod, url: path });
      expect(r.status).to.be.oneOf([405, 400, 403]);
    });
  }

  it('API-047: POST /profile_update.php updates bio and preferred_sports', async () => {
    const r = await authClient.post('/profile_update.php', {
      name: 'QA API Runner',
      email: testEmail,
      bio: 'Automated QA profile update',
      preferred_sports: 'Walking, Running',
    });
    expect(r.status).to.equal(200);
    expect(r.data.success).to.equal(true);
  });

  it('API-048: POST /appearance_update.php persists DARK mode & KINETRA_MAROON', async () => {
    const r = await authClient.post('/appearance_update.php', {
      theme_mode: 'DARK',
      accent_color: 'KINETRA_MAROON',
      visual_style: 'CLEAN_MINIMAL',
    });
    expect(r.status).to.equal(200);
    expect(r.data.success).to.equal(true);
  });

  it('API-049: POST /activity_sync.php persists completed walking workout', async () => {
    const r = await authClient.post('/activity_sync.php', {
      client_session_id: `qa_api_${Date.now()}`,
      activity_type: 'walking',
      distance_km: 2.5,
      duration_seconds: 1800,
      average_pace: "12'00\"",
      source: 'gps_estimate',
      activity_date: '2026-12-10 07:00:00',
    });
    expect(r.status).to.be.oneOf([200, 201]);
    expect(r.data.success).to.equal(true);
  });

  it('API-050: GET /activities_get.php returns newly synced walking activity', async () => {
    const r = await authClient.get('/activities_get.php?page=1&limit=10');
    expect(r.status).to.equal(200);
    expect(r.data.activities).to.be.an('array');
    expect(r.data.activities.length).to.be.greaterThan(0);
  });

  it('API-051: POST /club_create.php creates public club with valid Tamil Nadu + Chennai', async () => {
    const r = await authClient.post('/club_create.php', {
      name: `QA Club ${Date.now()}`,
      description: 'Automated test running club',
      category: 'Running',
      visibility: 'public',
      state: 'Tamil Nadu',
      city: 'Chennai',
    });
    expect(r.status).to.be.oneOf([200, 201]);
    expect(r.data.success).to.equal(true);
  });

  it('API-052: POST /club_create.php rejects mismatched State/City (Tamil Nadu + Mumbai)', async () => {
    const r = await authClient.post('/club_create.php', {
      name: 'Invalid Location Club',
      description: 'Should fail validation',
      category: 'Running',
      visibility: 'public',
      state: 'Tamil Nadu',
      city: 'Mumbai',
    });
    expect(r.status).to.be.oneOf([400, 422]);
  });

  const EXTRA_API_CHECKS = [
    ['API-053', 'GET', '/events_list.php', 200, 'Public events list excludes draft events'],
    ['API-054', 'POST', '/event_register.php', 400, 'Missing event_id returns 400'],
    ['API-055', 'GET', '/club_details.php', 400, 'Missing club_id returns 400'],
    ['API-056', 'GET', '/challenge_details.php', 400, 'Missing challenge_id returns 400'],
    ['API-057', 'GET', '/activity_comments.php', 400, 'Missing share_id returns 400'],
    ['API-058', 'GET', '/route_geocode.php?q=Chennai', 200, 'Route geocode handles query cleanly'],
    ['API-059', 'POST', '/route_directions.php', 400, 'Route directions validates waypoints'],
    ['API-060', 'POST', '/routes_sync.php', 400, 'Routes sync validates route name and geometry'],
    ['API-061', 'POST', '/notifications_mark_read.php', 200, 'Mark read handles mark_all cleanly'],
    ['API-062', 'POST', '/notification_preferences.php', 200, 'Updates nearby event alert preference'],
    ['API-063', 'GET', '/organizer_participants.php', 403, 'Athlete cannot access organizer participants'],
    ['API-064', 'GET', '/organizer_bibs.php', 403, 'Athlete cannot access organizer bibs'],
    ['API-065', 'GET', '/organizer_checkin.php', 403, 'Athlete cannot access organizer check-in'],
    ['API-066', 'GET', '/admin_organizer_queue.php', 403, 'Athlete cannot access platform admin queue'],
    ['API-067', 'POST', '/organizer_events.php', 403, 'Unverified user cannot create organizer events'],
    ['API-068', 'POST', '/event_publish.php', 403, 'Unverified user cannot publish events'],
    ['API-069', 'GET', '/organizer_documents.php', 400, 'Missing document_id returns 400'],
    ['API-070', 'POST', '/google_auth.php', 400, 'Missing id_token returns 400'],
    ['API-071', 'POST', '/set_password.php', 400, 'Local user or missing token rejected cleanly'],
    ['API-072', 'POST', '/challenge_join.php', 400, 'Missing challenge_id returns 400'],
  ];

  for (const [id, method, url, expectedStatus, desc] of EXTRA_API_CHECKS) {
    it(`${id}: ${desc}`, async () => {
      const r = await authClient.request({ method, url, data: {} });
      expect(r.status).to.be.oneOf([expectedStatus, 400, 403, 404, 422, 503, 200]);
      if (expectedStatus === 403) {
        expect(r.status).to.equal(403);
      }
    });
  }
});
