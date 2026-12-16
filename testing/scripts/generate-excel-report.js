const fs = require('fs');
const path = require('path');
const ExcelJS = require('exceljs');
const env = require('../config/env');

async function generateExcelReport(jsonReportPath) {
  const srcPath = jsonReportPath || path.resolve(__dirname, '../reports/json/results.json');
  if (!fs.existsSync(srcPath)) {
    throw new Error(`JSON report not found at ${srcPath}`);
  }
  const raw = JSON.parse(fs.readFileSync(srcPath, 'utf8'));
  const stats = raw.stats || {};

  const rows = [];
  function collectTests(suite) {
    for (const t of suite.tests || []) {
      const m = /\b((?:WEB|AND|API|DB|INT|VAL|AUTH|SEC|PERF|ACC|REL|AI)-\d{3})\b/.exec(t.title || '');
      rows.push({
        id: m ? m[1] : 'N/A',
        category: m ? m[1].split('-')[0] : 'GENERAL',
        title: t.title,
        state: t.pending ? 'SKIPPED' : t.pass ? 'PASSED' : 'FAILED',
        durationMs: t.duration || 0,
        error: t.err?.message || '',
      });
    }
    for (const child of suite.suites || []) {
      collectTests(child);
    }
  }
  for (const r of raw.results || []) {
    collectTests(r);
  }

  const wb = new ExcelJS.Workbook();
  wb.creator = 'KINETRA Automated QA';

  const summarySheet = wb.addWorksheet('Executive Summary');
  summarySheet.addRow(['KINETRA Automated Test Execution Summary']);
  summarySheet.addRow(['Environment', env.appEnv]);
  summarySheet.addRow(['API Base URL', env.apiBaseUrl]);
  summarySheet.addRow(['Web Base URL', env.webBaseUrl]);
  summarySheet.addRow(['Total Tests', stats.tests || rows.length]);
  summarySheet.addRow(['Passed', stats.passes || rows.filter((r) => r.state === 'PASSED').length]);
  summarySheet.addRow(['Failed', stats.failures || rows.filter((r) => r.state === 'FAILED').length]);
  summarySheet.addRow(['Skipped (Pending)', stats.pending || rows.filter((r) => r.state === 'SKIPPED').length]);
  summarySheet.addRow(['Duration (ms)', stats.duration || 0]);

  const casesSheet = wb.addWorksheet('Test Case Execution');
  casesSheet.columns = [
    { header: 'Test ID', key: 'id', width: 14 },
    { header: 'Category', key: 'category', width: 12 },
    { header: 'Title', key: 'title', width: 64 },
    { header: 'Status', key: 'state', width: 12 },
    { header: 'Duration (ms)', key: 'durationMs', width: 14 },
    { header: 'Error', key: 'error', width: 48 },
  ];
  rows.forEach((r) => casesSheet.addRow(r));

  const modSheet = wb.addWorksheet('Module Summary');
  modSheet.columns = [
    { header: 'Category', key: 'category', width: 14 },
    { header: 'Total', key: 'total', width: 10 },
    { header: 'Passed', key: 'passed', width: 10 },
    { header: 'Failed', key: 'failed', width: 10 },
    { header: 'Skipped', key: 'skipped', width: 10 },
  ];
  const byCat = {};
  for (const r of rows) {
    byCat[r.category] = byCat[r.category] || { category: r.category, total: 0, passed: 0, failed: 0, skipped: 0 };
    byCat[r.category].total++;
    if (r.state === 'PASSED') byCat[r.category].passed++;
    else if (r.state === 'FAILED') byCat[r.category].failed++;
    else byCat[r.category].skipped++;
  }
  Object.values(byCat).forEach((m) => modSheet.addRow(m));

  const defectSheet = wb.addWorksheet('Defects');
  defectSheet.columns = [
    { header: 'Test ID', key: 'id', width: 14 },
    { header: 'Title', key: 'title', width: 52 },
    { header: 'Error Message', key: 'error', width: 64 },
  ];
  rows.filter((r) => r.state === 'FAILED').forEach((d) => defectSheet.addRow(d));

  const outDir = path.resolve(__dirname, '../reports/excel');
  fs.mkdirSync(outDir, { recursive: true });
  const outPath = path.join(outDir, 'kinetra-test-report.xlsx');
  await wb.xlsx.writeFile(outPath);
  console.log(`Excel report generated: ${outPath}`);
  return outPath;
}

if (require.main === module) {
  generateExcelReport().catch((e) => {
    console.error(e);
    process.exit(1);
  });
}

module.exports = { generateExcelReport };
