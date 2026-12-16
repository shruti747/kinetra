const fs = require('fs');
const path = require('path');

const TESTS_DIR = path.resolve(__dirname, '../tests');
const ID_REGEX = /\b(WEB|AND|API|DB|INT|VAL|AUTH|SEC|PERF|ACC|REL|AI)-(\d{3})\b/g;

function walk(dir, acc = []) {
  if (!fs.existsSync(dir)) return acc;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) walk(full, acc);
    else if (entry.name.endsWith('.spec.js')) acc.push(full);
  }
  return acc;
}

function verifyInventory() {
  const files = walk(TESTS_DIR);
  const counts = {
    WEB: 0, AND: 0, API: 0, DB: 0, INT: 0, VAL: 0,
    AUTH: 0, SEC: 0, PERF: 0, ACC: 0, REL: 0, AI: 0,
  };
  const seen = new Map();
  const duplicates = [];

  for (const file of files) {
    const content = fs.readFileSync(file, 'utf8');
    const rel = path.relative(TESTS_DIR, file);
    let match;
    while ((match = ID_REGEX.exec(content)) !== null) {
      const lineStart = content.lastIndexOf('\n', match.index) + 1;
      const lineText = content.slice(lineStart, content.indexOf('\n', match.index) === -1 ? content.length : content.indexOf('\n', match.index));
      if (/^\s*describe\s*\(/.test(lineText) || /\bif\s*\(\s*id\s*===/.test(lineText)) {
        continue;
      }
      const id = `${match[1]}-${match[2]}`;
      if (seen.has(id)) {
        duplicates.push({ id, first: seen.get(id), second: rel });
      } else {
        seen.set(id, rel);
        counts[match[1]] = (counts[match[1]] || 0) + 1;
      }
    }
  }

  const total = seen.size;
  console.log('=== KINETRA Test Case Inventory ===');
  console.table(counts);
  console.log(`Total unique test IDs: ${total}`);
  if (duplicates.length > 0) {
    console.error('Duplicate test IDs found:', duplicates);
    process.exit(1);
  }
  if (total < 400) {
    console.error(`Expected >= 400 unique test cases, found ${total}.`);
    process.exit(1);
  }
  return { counts, total };
}

if (require.main === module) {
  verifyInventory();
}

module.exports = { verifyInventory };
