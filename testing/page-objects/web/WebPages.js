const { Builder, By, until } = require('selenium-webdriver');
const chrome = require('selenium-webdriver/chrome');
const env = require('../../config/env');

async function buildChromeDriver() {
  const options = new chrome.Options();
  if (env.headless) {
    options.addArguments('--headless=new', '--no-sandbox', '--disable-dev-shm-usage', '--window-size=1440,900');
  } else {
    options.addArguments('--window-size=1440,900');
  }
  return new Builder().forBrowser('chrome').setChromeOptions(options).build();
}

class BaseWebPage {
  constructor(driver) {
    this.driver = driver;
  }

  async open(routePath = '/') {
    await this.driver.get(`${env.webBaseUrl}${routePath}`);
    await this.driver.wait(until.elementLocated(By.css('body')), env.timeoutMs);
    await this.driver.wait(async () => {
      const text = await this.driver.findElement(By.css('body')).getText().catch(() => '');
      return text.length > 0 && !text.includes('PRECISION MOTION TELEMETRY');
    }, 5000).catch(() => {});
  }

  async bodyText() {
    const el = await this.driver.findElement(By.css('body'));
    return el.getText();
  }

  async title() {
    return this.driver.getTitle();
  }

  async currentUrl() {
    return this.driver.getCurrentUrl();
  }

  async setViewport(width, height) {
    await this.driver.manage().window().setRect({ width, height });
  }
}

class SignInPage extends BaseWebPage {
  async login(email, password) {
    await this.open('/signin');
    const emailInput = await this.driver.findElement(By.css('input[type="email"]'));
    const passInput = await this.driver.findElement(By.css('input[type="password"]'));
    await emailInput.clear();
    await emailInput.sendKeys(email);
    await passInput.clear();
    await passInput.sendKeys(password);
    const submitBtn = await this.driver.findElement(By.css('button[type="submit"]'));
    await submitBtn.click();
  }
}

module.exports = { buildChromeDriver, BaseWebPage, SignInPage, By, until };
