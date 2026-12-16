const { expect } = require('chai');
const autocannon = require('autocannon');
const env = require('../../config/env');
const { createApiClient } = require('../../utilities/apiClient');
const { registerAndLoginSyntheticUser } = require('../../utilities/testAuthHelper');

function runBench(url, headers = {}, connections = 5, duration = 2) {
  return new Promise((resolve, reject) => {
    autocannon({ url, headers, connections, duration }, (err, res) => {
      if (err) reject(err);
      else resolve(res);
    });
  });
}

describe('Backend Performance & Load Suite (PERF-001 to PERF-016)', function () {
  this.timeout(30000);
  let token = null;
  let client = null;

  before(async function () {
    const u = await registerAndLoginSyntheticUser('perf');
    token = u.token;
    client = createApiClient(token);
  });

  const LATENCY_ENDPOINTS = [
    ['PERF-001', '/events_list.php', 1200],
    ['PERF-002', '/activities_get.php?page=1&limit=20', 1200],
    ['PERF-003', '/clubs_list.php?tab=discover', 1200],
    ['PERF-004', '/challenges_list.php?filter=all', 1200],
    ['PERF-005', '/notifications_get.php', 1200],
    ['PERF-006', '/profile_get.php', 1200],
    ['PERF-007', '/appearance_get.php', 1200],
    ['PERF-008', '/routes_sync.php', 1200],
    ['PERF-009', '/leaderboard_get.php', 1500],
    ['PERF-010', '/community_feed.php', 1500],
  ];

  for (const [id, path, maxMs] of LATENCY_ENDPOINTS) {
    it(`${id}: GET ${path} responds within ${maxMs}ms SLA`, async () => {
      const start = Date.now();
      const r = await client.get(path);
      const elapsed = Date.now() - start;
      expect(r.status).to.equal(200);
      expect(elapsed).to.be.below(maxMs);
    });
  }

  it('PERF-011: Autocannon load check on events_list.php (5 concurrent connections)', async () => {
    const res = await runBench(`${env.apiBaseUrl}/events_list.php`, { Authorization: `Bearer ${token}` }, 5, 2);
    expect(res.errors).to.equal(0);
    expect(res.latency.p97_5).to.be.below(1500);
  });

  it('PERF-012: Autocannon load check on clubs_list.php (5 concurrent connections)', async () => {
    const res = await runBench(`${env.apiBaseUrl}/clubs_list.php`, { Authorization: `Bearer ${token}` }, 5, 2);
    expect(res.errors).to.equal(0);
    expect(res.latency.p97_5).to.be.below(1500);
  });

  it('PERF-013: Autocannon load check on session_validate.php (5 concurrent connections)', async () => {
    const res = await runBench(`${env.apiBaseUrl}/session_validate.php`, { Authorization: `Bearer ${token}` }, 5, 2);
    expect(res.errors).to.equal(0);
    expect(res.latency.p97_5).to.be.below(1000);
  });

  it('PERF-014: Python AI /health responds under 500ms when active', async function () {
    const axios = require('axios');
    const start = Date.now();
    const r = await axios.get(`${env.aiServiceUrl}/health`, { timeout: 2000, validateStatus: () => true }).catch(() => null);
    if (!r || r.status !== 200) this.skip();
    expect(Date.now() - start).to.be.below(500);
  });

  it('PERF-015: AI Cycling Demo endpoint responds under 2500ms when active', async function () {
    const start = Date.now();
    const r = await client.get('/ai_cycling_demo.php');
    if (r.status === 503) this.skip();
    expect(r.status).to.equal(200);
    expect(Date.now() - start).to.be.below(2500);
  });

  it('PERF-016: AI Running Demo endpoint responds under 2500ms when active', async function () {
    const start = Date.now();
    const r = await client.get('/ai_running_demo.php');
    if (r.status === 503) this.skip();
    expect(r.status).to.equal(200);
    expect(Date.now() - start).to.be.below(2500);
  });
});
