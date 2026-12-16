const crypto = require('crypto');
const env = require('../config/env');
const { getAdminConnection } = require('../utilities/dbClient');

async function seedTestDb() {
  const conn = await getAdminConnection();
  try {
    await conn.query(`CREATE DATABASE IF NOT EXISTS \`${env.db.database}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`);
    const [tables] = await conn.query('SHOW TABLES FROM kinetra_db');
    for (const row of tables) {
      const tbl = Object.values(row)[0];
      await conn.query(`CREATE TABLE IF NOT EXISTS \`${env.db.database}\`.\`${tbl}\` LIKE \`kinetra_db\`.\`${tbl}\`;`);
    }

    await conn.query(`USE \`${env.db.database}\`;`);
    const fakeHash = '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi';

    await conn.query(
      `INSERT IGNORE INTO users (id, name, email, password, auth_provider, email_verified, location, preferred_sports)
       VALUES
       (1001, 'QA Athlete', ?, ?, 'local', 1, 'Chennai, Tamil Nadu', 'Walking, Running'),
       (1002, 'QA Admin', ?, ?, 'local', 1, 'Bengaluru, Karnataka', 'Cycling'),
       (1003, 'QA Peer', 'qa.peer@kinetra.test', ?, 'local', 1, 'Mumbai, Maharashtra', 'Running');`,
      [env.testUserEmail, fakeHash, env.testAdminEmail, fakeHash, fakeHash]
    );

    await conn.query(
      `INSERT IGNORE INTO events (id, title, sport, status, description, event_date, venue, locality, distance_km, entry_fee)
       VALUES
       (2001, 'QA Test 5K Walk', 'Walking', 'published', 'Isolated test event', '2027-11-15', 'Marina Promenade', 'Chennai, Tamil Nadu', 5.0, 0.00),
       (2002, 'QA Draft Marathon', 'Running', 'draft', 'Draft event', '2027-12-01', 'Cubbon Park', 'Bengaluru, Karnataka', 21.1, 0.00);`
    );

    await conn.query(
      `INSERT IGNORE INTO clubs (id, name, description, category, visibility, creator_id)
       VALUES (3001, 'QA Runners Club', 'Synthetic club for automated DB tests', 'Running', 'public', 1001);`
    );

    const tokenRaw = 'qa_synthetic_token_' + crypto.createHash('sha256').update('kinetra-qa').digest('hex').slice(0, 32);
    const tokenHash = crypto.createHash('sha256').update(tokenRaw).digest('hex');
    await conn.query(
      `INSERT IGNORE INTO auth_tokens (user_id, token_hash, device_label, expires_at)
       VALUES (1001, ?, 'qa-test-runner', DATE_ADD(NOW(), INTERVAL 7 DAY));`,
      [tokenHash]
    );

    console.log(`Seeded isolated test database: ${env.db.database}`);
  } finally {
    await conn.end();
  }
}

if (require.main === module) {
  seedTestDb().catch((err) => {
    console.error(err);
    process.exit(1);
  });
}

module.exports = { seedTestDb };
