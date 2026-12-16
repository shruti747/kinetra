# KINETRA – Master Test Plan

## 1. Scope & Target Distribution (420+ Unique Test Cases)
| Category | Prefix | Planned Count | Minimum Required |
|---|---|---:|---:|
| Web Functional (Selenium) | `WEB-` | 82 | 80 |
| Android Functional (Appium) | `AND-` | 82 | 80 |
| Backend API | `API-` | 72 | 70 |
| Database | `DB-` | 26 | 25 |
| Cross-Platform Integration | `INT-` | 30 | 30 |
| Input Validation & Boundary | `VAL-` | 30 | 30 |
| Authentication & Authorization | `AUTH-` | 22 | 20 |
| Defensive Security | `SEC-` | 26 | 25 |
| Performance & Load | `PERF-` | 16 | 15 |
| Responsive & Accessibility | `ACC-` | 16 | 15 |
| Reliability & Recovery | `REL-` | 12 | 10 |
| Local Python AI & Demos | `AI-` | 16 | — |
| **Total** | | **430** | **400** |

## 2. Isolation & Safety Rules
- Target DB is `kinetra_test_db` (never `kinetra_db` for destructive/seed tests).
- Production safety guard aborts execution if `APP_ENV=production`.
- Performance tests bound to local test hosts (`localhost` / `127.0.0.1`).
