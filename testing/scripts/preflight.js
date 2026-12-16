const fs = require('fs');
const axios = require('axios');
const env = require('../config/env');
const { getAdminConnection } = require('../utilities/dbClient');

async function runPreflight() {
  console.log('=== KINETRA Testing Preflight Check ===');
  console.log(`APP_ENV=${env.appEnv} | TEST_DB=${env.db.database}`);

  const results = {
    node: process.version,
    apkExists: fs.existsSync(env.androidAppPath),
    apacheApiUp: false,
    pythonAiUp: false,
    webDevUp: false,
    mysqlUp: false,
    appiumUp: false,
  };

  try {
    const r = await axios.get(`${env.apiBaseUrl}/events_list.php`, { timeout: 3000, validateStatus: () => true });
    results.apacheApiUp = r.status > 0;
  } catch (_) {}

  try {
    const r = await axios.get(`${env.aiServiceUrl}/health`, { timeout: 2500, validateStatus: () => true });
    results.pythonAiUp = r.status === 200;
  } catch (_) {}

  try {
    const r = await axios.get(env.webBaseUrl, { timeout: 2500, validateStatus: () => true });
    results.webDevUp = r.status === 200;
  } catch (_) {}

  try {
    const conn = await getAdminConnection();
    await conn.query('SELECT 1');
    await conn.end();
    results.mysqlUp = true;
  } catch (_) {}

  try {
    const r = await axios.get(`${env.appiumServerUrl}/status`, { timeout: 1500, validateStatus: () => true });
    results.appiumUp = r.status === 200;
  } catch (_) {}

  console.table(results);
  return results;
}

if (require.main === module) {
  runPreflight().catch((e) => {
    console.error(e);
    process.exit(1);
  });
}

module.exports = { runPreflight };
