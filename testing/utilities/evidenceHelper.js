const fs = require('fs');
const path = require('path');

async function captureWebScreenshot(driver, name) {
  if (!driver) return null;
  const dir = path.resolve(__dirname, '../reports/screenshots/web');
  fs.mkdirSync(dir, { recursive: true });
  const filePath = path.join(dir, `${name.replace(/[^a-zA-Z0-9_-]/g, '_')}.png`);
  const base64 = await driver.takeScreenshot();
  fs.writeFileSync(filePath, base64, 'base64');
  return filePath;
}

async function captureAndroidScreenshot(driver, name) {
  if (!driver) return null;
  const dir = path.resolve(__dirname, '../reports/screenshots/android');
  fs.mkdirSync(dir, { recursive: true });
  const filePath = path.join(dir, `${name.replace(/[^a-zA-Z0-9_-]/g, '_')}.png`);
  const base64 = await driver.takeScreenshot();
  fs.writeFileSync(filePath, base64, 'base64');
  return filePath;
}

module.exports = { captureWebScreenshot, captureAndroidScreenshot };
