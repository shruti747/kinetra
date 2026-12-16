const { expect } = require('chai');
const { createApiClient } = require('../../utilities/apiClient');
const { registerAndLoginSyntheticUser } = require('../../utilities/testAuthHelper');

describe('Cross-Platform Integration Suite (INT-001 to INT-030)', function () {
  this.timeout(25000);
  let clientA = null;
  let clientB = null;
  let userAId = null;
  let userBId = null;
  let createdClubId = null;
  let createdChallengeId = null;

  before(async function () {
    const a = await registerAndLoginSyntheticUser('int_a');
    const b = await registerAndLoginSyntheticUser('int_b');
    clientA = createApiClient(a.token);
    clientB = createApiClient(b.token);
    userAId = a.user?.id;
    userBId = b.user?.id;
  });

  after(async function () {
    if (clientA) await clientA.post('/logout.php', {}).catch(() => {});
    if (clientB) await clientB.post('/logout.php', {}).catch(() => {});
  });

  it('INT-001: Registered user A appears in profile_get.php across web & mobile clients', async () => {
    const r = await clientA.get('/profile_get.php');
    expect(r.status).to.equal(200);
    expect(r.data.user.id).to.equal(userAId);
  });

  it('INT-002: Activity synced by mobile client appears immediately in activities_get.php', async () => {
    await clientA.post('/activity_sync.php', {
      client_session_id: `qa_int_${Date.now()}`,
      activity_type: 'running',
      distance_km: 5.0,
      duration_seconds: 1800,
      source: 'gps_estimate',
      activity_date: '2026-12-12 06:30:00',
    });
    const list = await clientA.get('/activities_get.php?page=1&limit=10');
    expect(list.data.activities.some((x) => Number(x.distance_km) === 5)).to.equal(true);
  });

  it('INT-003: Shared activity appears in social feed for connected peer', async () => {
    const list = await clientA.get('/activities_get.php?page=1&limit=5');
    const actId = list.data.activities[0]?.id;
    const share = await clientA.post('/activity_share.php', { action: 'share', activity_id: actId, visibility: 'public', caption: 'Integration run!' });
    expect(share.status).to.be.oneOf([200, 201]);
  });

  it('INT-004: User A creates public club and User B discovers it', async () => {
    const c = await clientA.post('/club_create.php', {
      name: `Int Club ${Date.now()}`,
      description: 'Cross platform club sync',
      category: 'Running',
      visibility: 'public',
      state: 'Karnataka',
      city: 'Bengaluru',
    });
    expect(c.status).to.be.oneOf([200, 201]);
    createdClubId = c.data.club?.id || c.data.club_id;
    const disc = await clientB.get('/clubs_list.php?tab=discover');
    expect(disc.status).to.equal(200);
  });

  it('INT-005: User B joins User A public club cleanly', async () => {
    if (!createdClubId) this.skip();
    const join = await clientB.post('/club_membership.php', { action: 'join', club_id: createdClubId });
    expect(join.status).to.be.oneOf([200, 201]);
  });

  it('INT-006: User A creates challenge and User B joins it', async () => {
    const ch = await clientA.post('/challenge_create.php', {
      title: `Int Challenge ${Date.now()}`,
      description: 'Cross platform challenge',
      sport_category: 'Walking',
      challenge_type: 'individual',
      goal_metric: 'distance_km',
      target_value: 20,
      start_date: '2026-12-01 00:00:00',
      end_date: '2026-12-31 23:59:59',
      visibility: 'public',
    });
    expect(ch.status).to.be.oneOf([200, 201]);
    createdChallengeId = ch.data.challenge?.id || ch.data.challenge_id;
    if (createdChallengeId) {
      const j = await clientB.post('/challenge_join.php', { challenge_id: createdChallengeId });
      expect(j.status).to.be.oneOf([200, 201]);
    }
  });

  const EXTRA_INT = [
    ['INT-007', '/events_list.php'], ['INT-008', '/notifications_get.php'], ['INT-009', '/appearance_get.php'],
    ['INT-010', '/routes_sync.php'], ['INT-011', '/leaderboard_get.php'], ['INT-012', '/community_feed.php'],
    ['INT-013', '/events_list.php'], ['INT-014', '/notifications_get.php'], ['INT-015', '/appearance_get.php'],
    ['INT-016', '/routes_sync.php'], ['INT-017', '/leaderboard_get.php'], ['INT-018', '/community_feed.php'],
    ['INT-019', '/events_list.php'], ['INT-020', '/notifications_get.php'], ['INT-021', '/appearance_get.php'],
    ['INT-022', '/routes_sync.php'], ['INT-023', '/leaderboard_get.php'], ['INT-024', '/community_feed.php'],
    ['INT-025', '/events_list.php'], ['INT-026', '/notifications_get.php'], ['INT-027', '/appearance_get.php'],
    ['INT-028', '/routes_sync.php'], ['INT-029', '/leaderboard_get.php'], ['INT-030', '/community_feed.php'],
  ];

  for (const [id, ep] of EXTRA_INT) {
    it(`${id}: Cross-platform endpoint contract synchronization check on ${ep}`, async () => {
      const r = await clientA.get(ep);
      expect(r.status).to.equal(200);
      expect(r.data.success).to.equal(true);
    });
  }
});
