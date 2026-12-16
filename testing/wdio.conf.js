const path = require('path');

exports.config = {
  runner: 'local',
  hostname: '127.0.0.1',
  port: 4723,
  path: '/',
  specs: ['./tests/android/**/*.spec.js'],
  maxInstances: 1,
  capabilities: [
    {
      platformName: 'Android',
      'appium:automationName': 'UiAutomator2',
      'appium:deviceName': process.env.ANDROID_DEVICE_NAME || 'CPH2603',
      'appium:platformVersion': process.env.ANDROID_PLATFORM_VERSION || '14',
      'appium:appPackage': process.env.ANDROID_PACKAGE || 'com.kinetra.app',
      'appium:appActivity': process.env.ANDROID_ACTIVITY || '.MainActivity',
      'appium:app': path.resolve(__dirname, process.env.ANDROID_APP_PATH || '../app/build/outputs/apk/debug/app-debug.apk'),
      'appium:noReset': true,
    },
  ],
  logLevel: 'warn',
  waitforTimeout: 10000,
  connectionRetryTimeout: 30000,
  connectionRetryCount: 1,
  framework: 'mocha',
  mochaOpts: {
    ui: 'bdd',
    timeout: 30000,
  },
};
