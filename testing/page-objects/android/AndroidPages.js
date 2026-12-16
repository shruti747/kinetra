const { remote } = require('webdriverio');
const env = require('../../config/env');

async function createAndroidDriver() {
  const url = new URL(env.appiumServerUrl);
  return remote({
    hostname: url.hostname,
    port: Number(url.port || 4723),
    path: '/',
    logLevel: 'error',
    capabilities: {
      platformName: 'Android',
      'appium:automationName': 'UiAutomator2',
      'appium:deviceName': env.androidDeviceName,
      'appium:platformVersion': env.androidPlatformVersion,
      'appium:appPackage': env.androidPackage,
      'appium:appActivity': env.androidActivity,
      'appium:app': env.androidAppPath,
      'appium:noReset': true,
    },
  });
}

class AndroidBaseScreen {
  constructor(driver) {
    this.driver = driver;
  }

  async findByText(text) {
    return this.driver.$(`android=new UiSelector().textContains("${text}")`);
  }

  async findByDesc(desc) {
    return this.driver.$(`android=new UiSelector().descriptionContains("${desc}")`);
  }

  async tapText(text) {
    const el = await this.findByText(text);
    await el.waitForDisplayed({ timeout: env.timeoutMs });
    await el.click();
  }

  async isTextVisible(text) {
    const el = await this.findByText(text);
    return el.isDisplayed();
  }
}

module.exports = { createAndroidDriver, AndroidBaseScreen };
