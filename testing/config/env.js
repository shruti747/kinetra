const path = require('path');
const dotenv = require('dotenv');

dotenv.config({ path: path.resolve(__dirname, '../.env') });

const appEnv = (process.env.APP_ENV || 'test').toLowerCase();
if (appEnv === 'production' || appEnv === 'prod') {
  throw new Error('SAFETY ABORT: APP_ENV=production is forbidden for automated test execution.');
}

const dbName = process.env.TEST_DB_NAME || 'kinetra_test_db';
if (dbName === 'kinetra_db') {
  throw new Error('SAFETY ABORT: TEST_DB_NAME must never point to production kinetra_db.');
}

module.exports = {
  appEnv,
  webBaseUrl: (process.env.WEB_BASE_URL || 'http://localhost:5173').replace(/\/+$/, ''),
  apiBaseUrl: (process.env.API_BASE_URL || 'http://localhost/kinetra-backend/api').replace(/\/+$/, ''),
  aiServiceUrl: (process.env.AI_SERVICE_URL || 'http://127.0.0.1:8001').replace(/\/+$/, ''),
  aiInternalToken: process.env.AI_SERVICE_INTERNAL_TOKEN || '',
  androidAppPath: path.resolve(__dirname, '..', process.env.ANDROID_APP_PATH || '../app/build/outputs/apk/debug/app-debug.apk'),
  androidPackage: process.env.ANDROID_PACKAGE || 'com.kinetra.app',
  androidActivity: process.env.ANDROID_ACTIVITY || '.MainActivity',
  appiumServerUrl: process.env.APPIUM_SERVER_URL || 'http://127.0.0.1:4723',
  androidDeviceName: process.env.ANDROID_DEVICE_NAME || 'CPH2603',
  androidPlatformVersion: process.env.ANDROID_PLATFORM_VERSION || '14',
  testUserEmail: process.env.TEST_USER_EMAIL || 'qa.athlete@kinetra.test',
  testUserPassword: process.env.TEST_USER_PASSWORD || 'TestPassword@123',
  testAdminEmail: process.env.TEST_ADMIN_EMAIL || 'qa.admin@kinetra.test',
  testAdminPassword: process.env.TEST_ADMIN_PASSWORD || 'AdminPassword@123',
  db: {
    host: process.env.TEST_DB_HOST || '127.0.0.1',
    port: Number(process.env.TEST_DB_PORT || 3306),
    database: dbName,
    user: process.env.TEST_DB_USER || 'root',
    password: process.env.TEST_DB_PASSWORD || '',
  },
  timeoutMs: Number(process.env.TEST_TIMEOUT || 20000),
  browser: process.env.BROWSER || 'chrome',
  headless: String(process.env.HEADLESS || 'true').toLowerCase() === 'true',
};
