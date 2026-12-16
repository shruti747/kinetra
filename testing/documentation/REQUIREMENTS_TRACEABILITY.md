# KINETRA – Requirements Traceability Matrix

| Requirement Area | Test ID Range | Verification Method |
|---|---|---|
| Local, Google & Hybrid Authentication | `AUTH-001`..`AUTH-022`, `WEB-001`..`WEB-016`, `AND-001`..`AND-016` | Selenium, Appium, API & Token checks |
| Athlete Dashboard, Steps & Live Tracking | `WEB-017`..`WEB-030`, `AND-017`..`AND-038`, `API-015`..`API-028` | Selenium, Appium, Live batch & GPS checks |
| Routes, History & Cycling Demo Preview | `WEB-031`..`WEB-042`, `AND-039`..`AND-048`, `API-029`..`API-036` | Selenium, Appium, Demo isolation checks |
| Community, Connections, Clubs & Challenges | `WEB-043`..`WEB-060`, `AND-049`..`AND-066`, `API-037`..`API-054` | Selenium, Appium, DB FK & uniqueness checks |
| Events & Organizer Platform | `WEB-061`..`WEB-074`, `AND-067`..`AND-074`, `API-055`..`API-066` | Selenium, Role-based access & schema checks |
| Local Python AI (Walking Real + Run/Cycle Demo) | `AI-001`..`AI-016`, `WEB-075`..`WEB-082`, `AND-075`..`AND-082` | FastAPI, PHP proxy, Selenium & Appium checks |
| Database Integrity & Constraints | `DB-001`..`DB-026`, `INT-001`..`INT-030` | `mysql2` schema, FK, cascade & cross-platform sync |
| Input Validation & Defensive Security | `VAL-001`..`VAL-030`, `SEC-001`..`SEC-026` | SQLi, XSS, IDOR, CSRF, privilege escalation checks |
| Performance, Accessibility & Reliability | `PERF-001`..`PERF-016`, `ACC-001`..`ACC-016`, `REL-001`..`REL-012` | `autocannon`, `axe-core`, viewports, retry/timeout |
