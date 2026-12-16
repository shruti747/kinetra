const { expect } = require('chai');
const { getTestDbConnection } = require('../../utilities/dbClient');
const { seedTestDb } = require('../../scripts/seed-test-db');

describe('Database Integrity & Schema Suite (DB-001 to DB-026)', function () {
  this.timeout(20000);
  let conn = null;

  before(async function () {
    await seedTestDb();
    conn = await getTestDbConnection();
  });

  after(async function () {
    if (conn) await conn.end();
  });

  const REQUIRED_TABLES = [
    ['DB-001', 'users'],
    ['DB-002', 'auth_tokens'],
    ['DB-003', 'user_appearance'],
    ['DB-004', 'activities'],
    ['DB-005', 'activity_gps_points'],
    ['DB-006', 'activity_live_sessions'],
    ['DB-007', 'saved_routes'],
    ['DB-008', 'synced_workout_refs'],
    ['DB-009', 'events'],
    ['DB-010', 'registrations'],
    ['DB-011', 'notifications'],
    ['DB-012', 'clubs'],
    ['DB-013', 'club_members'],
    ['DB-014', 'club_membership_requests'],
    ['DB-015', 'challenges'],
    ['DB-016', 'challenge_participants'],
    ['DB-017', 'ai_fitness_analyses'],
    ['DB-018', 'user_connections'],
  ];

  for (const [id, tbl] of REQUIRED_TABLES) {
    it(`${id}: Table ${tbl} exists in isolated test database`, async () => {
      const [rows] = await conn.query('SHOW TABLES LIKE ?', [tbl]);
      expect(rows.length).to.equal(1);
    });
  }

  it('DB-019: users.email enforces UNIQUE constraint', async () => {
    let failed = false;
    try {
      await conn.query("INSERT INTO users (name, email, auth_provider) VALUES ('Dup', 'qa.athlete@kinetra.test', 'local')");
    } catch (e) {
      failed = e.code === 'ER_DUP_ENTRY';
    }
    expect(failed).to.equal(true);
  });

  it('DB-020: users.auth_provider supports local, google, and hybrid', async () => {
    const [cols] = await conn.query("SHOW COLUMNS FROM users LIKE 'auth_provider'");
    expect(cols[0].Type).to.include('hybrid');
  });

  it('DB-021: Seeded QA athlete exists with valid email_verified flag', async () => {
    const [rows] = await conn.query('SELECT id, email_verified FROM users WHERE id = 1001');
    expect(rows.length).to.equal(1);
    expect(rows[0].email_verified).to.equal(1);
  });

  it('DB-022: Events table preserves draft vs published status separation', async () => {
    const [pub] = await conn.query("SELECT id FROM events WHERE status = 'published'");
    const [draft] = await conn.query("SELECT id FROM events WHERE status = 'draft'");
    expect(pub.length).to.be.greaterThan(0);
    expect(draft.length).to.be.greaterThan(0);
  });

  it('DB-023: Registration insert & unique check works in test DB', async () => {
    await conn.query("INSERT IGNORE INTO registrations (user_id, event_id, status) VALUES (1001, 2001, 'registered')");
    const [rows] = await conn.query('SELECT status FROM registrations WHERE user_id = 1001 AND event_id = 2001');
    expect(rows[0].status).to.equal('registered');
  });

  it('DB-024: Activities table stores distance_km and duration_seconds accurately', async () => {
    await conn.query("INSERT INTO activities (user_id, activity_type, distance_km, duration_seconds, source) VALUES (1001, 'walking', 3.25, 2100, 'gps_estimate')");
    const [rows] = await conn.query("SELECT distance_km, duration_seconds FROM activities WHERE user_id = 1001 AND activity_type = 'walking' ORDER BY id DESC LIMIT 1");
    expect(Number(rows[0].distance_km)).to.equal(3.25);
    expect(Number(rows[0].duration_seconds)).to.equal(2100);
  });

  it('DB-025: ai_fitness_analyses stores data_fingerprint and model_used cleanly', async () => {
    await conn.query("INSERT INTO ai_fitness_analyses (user_id, analysis_type, analysis_period, data_fingerprint, summary_json, analysis_json, model_used) VALUES (1001, 'comprehensive', 'Last 30 days', 'fp_qa_001', '{}', '{}', 'kinetra-python-ml-v1')");
    const [rows] = await conn.query("SELECT model_used FROM ai_fitness_analyses WHERE data_fingerprint = 'fp_qa_001'");
    expect(rows[0].model_used).to.equal('kinetra-python-ml-v1');
  });

  it('DB-026: Seeded auth_tokens hashes match SHA-256 format (64 hex chars)', async () => {
    const [rows] = await conn.query('SELECT token_hash FROM auth_tokens WHERE user_id = 1001 LIMIT 1');
    expect(rows[0].token_hash).to.match(/^[a-f0-9]{64}$/i);
  });
});
