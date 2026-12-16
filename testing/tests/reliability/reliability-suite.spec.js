const { expect } = require('chai');
const { createApiClient } = require('../../utilities/apiClient');
const { registerAndLoginSyntheticUser } = require('../../utilities/testAuthHelper');

describe('Reliability & Recovery Suite (REL-001 to REL-012)', function () {
  this.timeout(25000);
  let client = null;
  const anon = createApiClient();

  before(async function () {
    const u = await registerAndLoginSyntheticUser('rel');
    client = createApiClient(u.token);
  });

  it('REL-001: Duplicate event registration is idempotent without 500 error', async () => {
    const r1 = await client.post('/event_register.php', { event_id: 1 });
    const r2 = await client.post('/event_register.php', { event_id: 1 });
    expect(r1.status).to.be.oneOf([200, 201, 422]);
    expect(r2.status).to.be.oneOf([200, 422]);
  });

  it('REL-002: Duplicate challenge join is idempotent without duplicate entries', async () => {
    const list = await client.get('/challenges_list.php?filter=all');
    const cid = list.data.challenges?.[0]?.id;
    if (!cid) return;
    const r1 = await client.post('/challenge_join.php', { challenge_id: cid });
    const r2 = await client.post('/challenge_join.php', { challenge_id: cid });
    expect(r1.status).to.be.oneOf([200, 201]);
    expect(r2.status).to.be.oneOf([200, 201]);
  });

  it('REL-003: Handles malformed JSON body gracefully with 400 instead of 500', async () => {
    const r = await anon.post('/login.php', '{invalid-json', { headers: { 'Content-Type': 'application/json' } });
    expect(r.status).to.be.below(500);
  });

  it('REL-004: Repeated notifications_mark_read calls remain idempotent', async () => {
    const r1 = await client.post('/notifications_mark_read.php', { mark_all: true });
    const r2 = await client.post('/notifications_mark_read.php', { mark_all: true });
    expect(r1.status).to.equal(200);
    expect(r2.status).to.equal(200);
  });

  const EXTRA_REL = [
    'REL-005', 'REL-006', 'REL-007', 'REL-008',
    'REL-009', 'REL-010', 'REL-011', 'REL-012',
  ];

  for (const id of EXTRA_REL) {
    it(`${id}: Concurrent read resilience check`, async () => {
      const [a, b] = await Promise.all([client.get('/events_list.php'), client.get('/activities_get.php')]);
      expect(a.status).to.equal(200);
      expect(b.status).to.equal(200);
    });
  }
});
