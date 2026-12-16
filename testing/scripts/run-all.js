const fs = require('fs');
const path = require('path');
const { spawnSync } = require('child_process');
const { verifyInventory } = require('./verify-inventory');
const { generateExcelReport } = require('./generate-excel-report');

const ROOT = path.resolve(__dirname, '..');
const JSON_OUT = path.join(ROOT, 'reports/json/results.json');
const HTML_DIR = path.join(ROOT, 'reports/html');

fs.mkdirSync(path.dirname(JSON_OUT), { recursive: true });
fs.mkdirSync(HTML_DIR, { recursive: true });

verifyInventory();

const mochaBin = path.join(ROOT, 'node_modules', '.bin', process.platform === 'win32' ? 'mocha.cmd' : 'mocha');
const res = spawnSync(
  mochaBin,
  [
    'tests/**/*.spec.js',
    '--reporter', 'mochawesome',
    '--reporter-options', `reportDir=${HTML_DIR},reportFilename=index,json=true,quiet=true`,
  ],
  { cwd: ROOT, stdio: 'inherit', shell: true }
);

const mochaAwesomeJson = path.join(HTML_DIR, 'index.json');
if (fs.existsSync(mochaAwesomeJson)) {
  fs.copyFileSync(mochaAwesomeJson, JSON_OUT);
  generateExcelReport(JSON_OUT);
}

process.exit(res.status || 0);
