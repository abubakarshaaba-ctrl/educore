# EduCoreNG — School ERP (Node.js Migration)

Migrated from the original Laravel 12 (PHP) repository (`abubakarshaaba-ctrl/educore`) to a **Node.js 22 + Express + EJS** application running on port `3000` (`0.0.0.0`) with an in-memory data store seeded from `DemoTenantSeeder` (**Greenfield Academy**, Abuja).

## Run

```bash
npm install
npm run dev
```

## Demo Role Accounts

| Role | Email | Password |
| --- | --- | --- |
| School Administrator | `admin@greenfieldacademy.ng` | `Admin@2025!` |
| Teacher | `teacher@greenfieldacademy.ng` | `Teacher@2025!` |
| Accountant / Bursar | `bursar@greenfieldacademy.ng` | `Bursar@2025!` |
| Admission Officer | `admissions@greenfieldacademy.ng` | `Admit@2025!` |
| Parent / Guardian | `parent@greenfieldacademy.ng` | `Parent@2025!` |
| Student | `student@greenfieldacademy.ng` | `Student@2025!` |
| Platform Administrator | `super@educore.ng` | `Super@2025!` |

## Active Routes

- `/` — EduCoreNG public homepage, operations overview, pricing (`Free` up to 50 students, `₦300 / student / term` above 50), and inquiry form
- `/tools` — Interactive school operations calculators powered by `/brand/school-tools.js`
- `/apply` — Public online admissions application form
- `/login` / `/logout` — Role-aware session authentication
- `/dashboard`, `/students`, `/attendance`, `/scores`, `/fees`, `/admissions`, `/timetable`, `/announcements`
- `/api/health`, `/api/pricing`, `/api/auth/login`, `/api/auth/logout`, `/api/dashboard`, `/api/students`, `/api/scores`, `/api/fees`, `/api/admissions`, `/api/announcements`
- Remaining `/api/*` routes return HTTP `501` (`Not yet migrated`).

## Persistence

Data is stored in memory for immediate preview and resets on container restart. To connect a persistent database, provision AI Studio Cloud SQL from the integrations menu.
