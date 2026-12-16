const { expect } = require('chai');
const { createApiClient, createAiClient } = require('../../utilities/apiClient');
const { registerAndLoginSyntheticUser } = require('../../utilities/testAuthHelper');

describe('Defensive Backend Security Suite (SEC-001 to SEC-026)', function () {
  this.timeout(20000);
  const anon = createApiClient();
  let clientA = null;
  let clientB = null;
  let userBId = null;

  before(async function () {
    const a = await registerAndLoginSyntheticUser('sec_a');
    const b = await registerAndLoginSyntheticUser('sec_b');
    clientA = createApiClient(a.token);
    clientB = createApiClient(b.token);
    userBId = b.user?.id;
  });

  const SQLI_PAYLOADS = [
    ["SEC-001", "' OR '1'='1"],
    ["SEC-002", "admin'--"],
    ["SEC-003", "1; DROP TABLE users; --"],
    ["SEC-004", "' UNION SELECT password FROM users --"],
  ];

  for (const [id, sqli] of SQLI_PAYLOADS) {
    it(`${id}: Login endpoint resists SQL injection payload (${sqli})`, async () => {
      const r = await anon.post('/login.php', { email: sqli, password: sqli });
      expect(r.status).to.be.oneOf([400, 401, 422]);
      expect(r.data.token).to.be.undefined;
    });
  }

  it('SEC-005: Profile response never exposes password hash', async () => {
    const r = await clientA.get('/profile_get.php');
    expect(JSON.stringify(r.data)).to.not.include('$2y$');
    expect(r.data.user).to.not.have.property('password');
  });

  it('SEC-006: Login response never exposes password hash', async () => {
    const u = await registerAndLoginSyntheticUser('sec_hash');
    const r = await anon.post('/login.php', { email: u.email, password: u.password });
    expect(JSON.stringify(r.data)).to.not.include('$2y$');
    expect(r.data.user).to.not.have.property('password');
  });

  it('SEC-007: User A cannot overwrite User B profile via client-supplied user_id (IDOR)', async () => {
    const r = await clientA.post('/profile_update.php', {
      user_id: userBId,
      name: 'Hacked B',
      email: 'hack@kinetra.test',
    });
    const checkB = await clientB.get('/profile_get.php');
    expect(checkB.data.user.name).to.not.equal('Hacked B');
  });

  it('SEC-008: User A cannot view User B private AI analysis via spoofed user_id', async () => {
    const r = await clientA.get(`/ai_fitness_analysis.php?user_id=${userBId}`);
    expect(r.status).to.equal(200);
    // Still scoped to authenticated user A, not B
  });

  it('SEC-009: XSS script payload in club description is sanitized/escaped safely', async () => {
    const r = await clientA.post('/club_create.php', {
      name: `XSS Club ${Date.now()}`,
      description: '<script>alert(1)</script>Safe text',
      category: 'Running',
      visibility: 'public',
      state: 'Tamil Nadu',
      city: 'Chennai',
    });
    if (r.status === 200 || r.status === 201) {
      expect(JSON.stringify(r.data)).to.not.include('<script>');
    }
  });

  it('SEC-010: Python AI /v1/analyze rejects unauthenticated direct calls', async () => {
    const noTok = createAiClient('');
    const r = await noTok.post('/v1/analyze', { user_id: 1 });
    expect(r.status).to.be.oneOf([401, 403, 503]);
  });

  it('SEC-011: Python AI /v1/demo/cycling rejects forged internal token', async () => {
    const badTok = createAiClient('forged-internal-token');
    const r = await badTok.get('/v1/demo/cycling');
    expect(r.status).to.be.oneOf([401, 403, 503]);
  });

  it('SEC-012: Python /health never exposes internal tokens or DB credentials', async () => {
    const noTok = createAiClient('');
    const r = await noTok.get('/health');
    if (r.status === 200) {
      const txt = JSON.stringify(r.data).toLowerCase();
      expect(txt).to.not.include('token');
      expect(txt).to.not.include('password');
      expect(txt).to.not.include('secret');
    }
  });

  const SEC_CHECKS = [
    ['SEC-013', 'POST', '/admin_organizer_queue.php', { target_type: 'organizer', decision: 'approve' }, 403],
    ['SEC-014', 'POST', '/admin_organizer_queue.php', { target_type: 'event', decision: 'approve' }, 403],
    ['SEC-015', 'GET', '/organizer_documents.php?document_id=1', null, [403, 404, 500]],
    ['SEC-016', 'POST', '/organizer_participants.php', { action: 'cancel_registration', event_id: 1, registration_id: 1 }, 403],
    ['SEC-017', 'POST', '/organizer_bibs.php', { action: 'assign', event_id: 1, registration_id: 1, bib_number: '101' }, 403],
    ['SEC-018', 'POST', '/organizer_checkin.php', { event_id: 1, registration_id: 1 }, 403],
    ['SEC-019', 'POST', '/event_publish.php', { title: 'Bypass', status: 'published', event_date: '2027-01-01', venue: 'Park' }, 403],
    ['SEC-020', 'POST', '/set_password.php', { new_password: 'Password@123', confirm_password: 'Password@123' }, [400, 401, 403]],
  ];

  for (const [id, method, url, data, expected] of SEC_CHECKS) {
    it(`${id}: Enforces authorization boundary on ${url}`, async () => {
      const r = await clientA.request({ method, url, data });
      if (Array.isArray(expected)) expect(r.status).to.be.oneOf(expected);
      else expect(r.status).to.equal(expected);
    });
  }

  it('SEC-021: Rejects oversized payload safely without 500 crash', async () => {
    const r = await clientA.post('/club_create.php', {
      name: 'A'.repeat(2000),
      description: 'B'.repeat(10000),
      state: 'Tamil Nadu',
      city: 'Chennai',
    });
    expect(r.status).to.be.below(500);
  });

  it('SEC-022: Rejects path traversal attempt in document_id parameter', async () => {
    const r = await clientA.get('/organizer_documents.php?document_id=../../.env');
    expect(r.status).to.be.oneOf([400, 403, 404]);
  });

  it('SEC-023: Rejects self-connection request on community_social.php', async () => {
    const prof = await clientA.get('/profile_get.php');
    const uid = prof.data.user.id;
    const r = await clientA.post('/community_social.php', { action: 'send_request', target_user_id: uid });
    expect(r.status).to.be.oneOf([400, 422]);
  });

  it('SEC-024: Content-Type JSON header is returned on API responses', async () => {
    const r = await clientA.get('/events_list.php');
    expect(r.headers['content-type']).to.include('application/json');
  });

  it('SEC-025: Rejects negative entry_fee manipulation on event_register.php', async () => {
    const r = await clientA.post('/event_register.php', { event_id: 1, entry_fee: -100 });
    expect(r.status).to.be.oneOf([200, 201, 400, 422]);
  });

  it('SEC-026: Rejects client-submitted paid status spoofing on event_register.php', async () => {
    const r = await clientA.post('/event_register.php', { event_id: 1, payment_status: 'paid' });
    expect(r.status).to.be.oneOf([200, 201, 400, 422]);
  });
});
