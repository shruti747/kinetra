# KINETRA Centralized Testing Framework

## Commands
- `npm run preflight` — Verify Apache, MySQL, Python AI, Vite, Appium, and APK availability.
- `npm run verify:inventory` — Confirm >= 400 unique test IDs across all 12 categories.
- `npm run db:seed` / `npm run db:cleanup` — Seed or drop isolated `kinetra_test_db`.
- `npm run test:all` — Run all suites and generate Mochawesome HTML + ExcelJS `.xlsx` reports.
