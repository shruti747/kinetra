const { expect } = require('chai');
const { createApiClient } = require('../../utilities/apiClient');
const { registerAndLoginSyntheticUser } = require('../../utilities/testAuthHelper');

describe('Authentication & Authorization Suite (AUTH-001 to AUTH-022)', function () {
  this.timeout(20000);
  const anon = createApiClient();
  let userToken = null;

  before(async function () {
    const u = await registerAndLoginSyntheticUser('auth');
    userToken = u.token;
  });

  const PROTECTED_GETS = [
    ['AUTH-001', '/profile_get.php'],
    ['AUTH-002', '/activities_get.php'],
    ['AUTH-003', '/events_list.php'],
    ['AUTH-004', '/clubs_list.php'],
    ['AUTH-005', '/challenges_list.php'],
    ['AUTH-006', '/notifications_get.php'],
    ['AUTH-007', '/routes_sync.php'],
    ['AUTH-008', '/ai_fitness_analysis.php'],
    ['AUTH-009', '/ai_cycling_demo.php'],
    ['AUTH-010', '/ai_running_demo.php'],
    ['AUTH-011', '/organizer_profile.php'],
    ['AUTH-012', '/organizer_events.php'],
    ['AUTH-013', '/organizer_analytics.php'],
    ['AUTH-014', '/admin_organizer_queue.php'],
  ];

  for (const [id, url] of PROTECTED_GETS) {
    it(`${id}: Rejects unauthenticated request to ${url} with 401`, async () => {
      const r = await anon.get(url);
      expect(r.status).to.equal(401);
    });
  }

  it('AUTH-015: Rejects malformed Bearer token with 401', async () => {
    const bad = createApiClient('invalid_token_xyz_12345');
    const r = await bad.get('/session_validate.php');
    expect(r.status).to.equal(401);
  });

  it('AUTH-016: Accepts valid Bearer token on session_validate.php', async () => {
    const good = createApiClient(userToken);
    const r = await good.get('/session_validate.php');
    expect(r.status).to.equal(200);
  });

  it('AUTH-017: Athlete role cannot access admin_organizer_queue.php (HTTP 403)', async () => {
    const good = createApiClient(userToken);
    const r = await good.get('/admin_organizer_queue.php');
    expect(r.status).to.equal(403);
  });

  it('AUTH-018: Unverified organizer cannot create events via organizer_events.php (HTTP 403)', async () => {
    const good = createApiClient(userToken);
    const r = await good.post('/organizer_events.php', { title: 'Unverified Event', event_date: '2027-01-01', venue: 'Park', state: 'Tamil Nadu', city: 'Chennai' });
    expect(r.status).to.equal(403);
  });

  it('AUTH-019: Unverified organizer cannot access organizer_participants.php (HTTP 403)', async () => {
    const good = createApiClient(userToken);
    const r = await good.get('/organizer_participants.php?event_id=1');
    expect(r.status).to.equal(403);
  });

  it('AUTH-020: Unverified organizer cannot access organizer_bibs.php (HTTP 403)', async () => {
    const good = createApiClient(userToken);
    const r = await good.get('/organizer_bibs.php?event_id=1');
    expect(r.status).to.equal(403);
  });

  it('AUTH-021: Logout revokes Bearer token so subsequent calls return 401', async () => {
    const u = await registerAndLoginSyntheticUser('auth_logout');
    const c = createApiClient(u.token);
    const out = await c.post('/logout.php', {});
    expect(out.status).to.equal(200);
    const after = await c.get('/session_validate.php');
    expect(after.status).to.equal(401);
  });

  it('AUTH-022: Google OAuth endpoint rejects empty or forged ID token cleanly', async () => {
    const r = await anon.post('/google_auth.php', { id_token: 'forged.jwt.token' });
    expect(r.status).to.be.oneOf([400, 401, 422]);
  });
});
