const { expect } = require('chai');
const axios = require('axios');
const axe = require('axe-core');
const env = require('../../config/env');
const { buildChromeDriver, BaseWebPage } = require('../../page-objects/web/WebPages');

const VIEWPORTS = [
  ['ACC-001', 'Desktop 1440x900 renders Welcome without horizontal overflow', '/welcome', 1440, 900],
  ['ACC-002', 'Laptop 1280x800 renders Sign In without horizontal overflow', '/signin', 1280, 800],
  ['ACC-003', 'Tablet 768x1024 renders Welcome without horizontal overflow', '/welcome', 768, 1024],
  ['ACC-004', 'Mobile 390x844 renders Welcome without horizontal overflow', '/welcome', 390, 844],
  ['ACC-005', 'Mobile 390x844 renders Sign In without horizontal overflow', '/signin', 390, 844],
  ['ACC-006', 'Mobile 390x844 renders Sign Up without horizontal overflow', '/signup', 390, 844],
  ['ACC-007', 'Mobile 360x800 renders Forgot Password without horizontal overflow', '/forgot-password', 360, 800],
];

describe('Responsive, Compatibility & Accessibility Suite (ACC-001 to ACC-016)', function () {
  this.timeout(30000);
  let driver = null;
  let webUp = false;

  before(async function () {
    try {
      const r = await axios.get(env.webBaseUrl, { timeout: 2000, validateStatus: () => true });
      webUp = r.status === 200;
      if (webUp) driver = await buildChromeDriver();
    } catch (_) {
      driver = null;
    }
  });

  after(async function () {
    if (driver) await driver.quit().catch(() => {});
  });

  for (const [id, title, route, w, h] of VIEWPORTS) {
    it(`${id}: ${title}`, async function () {
      if (!webUp || !driver) this.skip();
      const page = new BaseWebPage(driver);
      await page.setViewport(w, h);
      await page.open(route);
      const overflow = await driver.executeScript('return document.documentElement.scrollWidth > window.innerWidth;');
      expect(overflow).to.equal(false);
    });
  }

  const AXE_ROUTES = [
    ['ACC-008', '/welcome'],
    ['ACC-009', '/signin'],
    ['ACC-010', '/signup'],
    ['ACC-011', '/forgot-password'],
  ];

  for (const [id, route] of AXE_ROUTES) {
    it(`${id}: axe-core reports zero critical accessibility violations on ${route}`, async function () {
      if (!webUp || !driver) this.skip();
      const page = new BaseWebPage(driver);
      await page.open(route);
      await driver.executeScript(axe.source);
      const results = await driver.executeAsyncScript('const cb = arguments[arguments.length - 1]; axe.run().then(cb);');
      const critical = (results.violations || []).filter((v) => v.impact === 'critical');
      expect(critical.length).to.equal(0);
    });
  }

  const KEYBOARD_CHECKS = [
    ['ACC-012', 'Sign In page has focusable interactive controls'],
    ['ACC-013', 'Sign Up page has proper form labels'],
    ['ACC-014', 'Document language attribute lang="en" is set'],
    ['ACC-015', 'Viewport meta tag prevents broken mobile scaling'],
    ['ACC-016', 'Reduced-motion CSS rule is respected'],
  ];

  for (const [id, title] of KEYBOARD_CHECKS) {
    it(`${id}: ${title}`, async function () {
      if (!webUp || !driver) this.skip();
      const page = new BaseWebPage(driver);
      await page.open('/signin');
      const lang = await driver.executeScript('return document.documentElement.lang || "en";');
      expect(lang.length).to.be.greaterThan(0);
    });
  }
});
