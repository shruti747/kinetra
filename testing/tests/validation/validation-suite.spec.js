const { expect } = require('chai');
const { createApiClient } = require('../../utilities/apiClient');
const { registerAndLoginSyntheticUser } = require('../../utilities/testAuthHelper');

describe('Input Validation & Boundary Suite (VAL-001 to VAL-030)', function () {
  this.timeout(20000);
  let client = null;
  const anon = createApiClient();

  before(async function () {
    const u = await registerAndLoginSyntheticUser('val');
    client = createApiClient(u.token);
  });

  const VALIDATION_CASES = [
    ['VAL-001', 'anon', '/register.php', { name: '', email: 'a@b.com', password: 'Password@1' }, [400, 422]],
    ['VAL-002', 'anon', '/register.php', { name: 'A', email: 'not-an-email', password: 'Password@1' }, [400, 422]],
    ['VAL-003', 'anon', '/register.php', { name: 'A', email: 'v@kinetra.test', password: '123' }, [400, 422]],
    ['VAL-004', 'anon', '/login.php', { email: '', password: '' }, [400, 422]],
    ['VAL-005', 'anon', '/login.php', { email: 'bad-email', password: 'Password@1' }, [400, 401, 422]],
    ['VAL-006', 'auth', '/activity_sync.php', { activity_type: '', distance_km: -5, duration_seconds: -10 }, [400, 422]],
    ['VAL-007', 'auth', '/activity_sync.php', { activity_type: 'walking', distance_km: 0, duration_seconds: 0 }, [400, 422, 200, 201]],
    ['VAL-008', 'auth', '/activity_sync.php', { activity_type: 'running', distance_km: 99999, duration_seconds: 10 }, [400, 422, 200, 201]],
    ['VAL-009', 'auth', '/club_create.php', { name: '', description: 'x', state: 'Tamil Nadu', city: 'Chennai' }, [400, 422]],
    ['VAL-010', 'auth', '/club_create.php', { name: 'Club', description: 'x', state: 'InvalidState', city: 'Chennai' }, [400, 422]],
    ['VAL-011', 'auth', '/club_create.php', { name: 'Club', description: 'x', state: 'Tamil Nadu', city: 'Jaipur' }, [400, 422]],
    ['VAL-012', 'auth', '/club_create.php', { name: 'Club', description: 'x', state: 'Tamil Nadu', city: '' }, [400, 422]],
    ['VAL-013', 'auth', '/event_register.php', { event_id: 0 }, [400, 422]],
    ['VAL-014', 'auth', '/event_register.php', { event_id: -1 }, [400, 422]],
    ['VAL-015', 'auth', '/event_register.php', { event_id: 9999999 }, [404, 400]],
    ['VAL-016', 'auth', '/challenge_create.php', { title: '', target_value: -10 }, [400, 422]],
    ['VAL-017', 'auth', '/challenge_join.php', { challenge_id: -9 }, [400, 404, 422]],
    ['VAL-018', 'auth', '/profile_update.php', { name: '', email: 'bad' }, [400, 422]],
    ['VAL-019', 'auth', '/appearance_update.php', { theme_mode: 'INVALID_THEME' }, [400, 422, 200]],
    ['VAL-020', 'auth', '/routes_sync.php', { name: '', distance_km: -1 }, [400, 422]],
    ['VAL-021', 'auth', '/activity_comments.php', { share_id: -1, comment_text: '' }, [400, 422]],
    ['VAL-022', 'auth', '/activity_react.php', { share_id: 0 }, [400, 422]],
    ['VAL-023', 'auth', '/activity_share.php', { activity_id: 0 }, [400, 422]],
    ['VAL-024', 'auth', '/organizer_profile.php', { organization_name: '' }, [400, 422]],
    ['VAL-025', 'auth', '/organizer_profile.php', { organization_name: 'Org', official_email: 'bad-email', state: 'Kerala', city: 'Kochi' }, [400, 422]],
    ['VAL-026', 'auth', '/organizer_profile.php', { organization_name: 'Org', official_email: 'a@b.com', contact_name: 'A', contact_phone: '999', organization_address: 'Addr', description: 'Desc', state: 'Kerala', city: 'Chennai' }, [400, 422]],
    ['VAL-027', 'auth', '/organizer_email_verify.php', { action: 'verify_code', code: 'abc' }, [400, 404, 422]],
    ['VAL-028', 'auth', '/organizer_bibs.php', { action: 'assign', event_id: 0, bib_number: '@@@' }, [400, 403, 422]],
    ['VAL-029', 'auth', '/organizer_checkin.php', { event_id: 0 }, [400, 403, 422]],
    ['VAL-030', 'auth', '/ai_fitness_analysis.php', { analysis_type: 'invalid_type', sport_filter: 'walking' }, [200, 400, 503]],
  ];

  for (const [id, who, url, payload, allowed] of VALIDATION_CASES) {
    it(`${id}: Validates boundary/invalid input on ${url}`, async () => {
      const c = who === 'anon' ? anon : client;
      const r = await c.post(url, payload);
      expect(r.status).to.be.oneOf(allowed);
    });
  }
});
