const env = require('../config/env');
const { getAdminConnection } = require('../utilities/dbClient');

async function cleanupTestDb() {
  const conn = await getAdminConnection();
  try {
    await conn.query(`DROP DATABASE IF EXISTS \`${env.db.database}\`;`);
    console.log(`Cleaned up isolated test database: ${env.db.database}`);
  } finally {
    await conn.end();
  }
}

if (require.main === module) {
  cleanupTestDb().catch((err) => {
    console.error(err);
    process.exit(1);
  });
}

module.exports = { cleanupTestDb };
