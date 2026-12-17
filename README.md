# CampusEval — Student Comprehensive Evaluation & Conduct Credit Management System

A role-based web application for the full student comprehensive evaluation workflow: base academic scores, bonus-point applications, two-tier review, disciplinary deductions, automatic score calculation, class/major rankings and Excel exports.

The project was built for the 10-day **Software Project Training** individual project (Topic 6). It follows the course's core requirements: reproducible setup, role-based access control, a complete multi-stage workflow, Git history, tests, documentation and a live-demo-ready UI.

## Screenshots

| Administrator dashboard | Second-tier review queue |
|---|---|
| ![Administrator dashboard](docs/screenshots/admin-dashboard.png) | ![Second-tier review](docs/screenshots/advisor-second-review.png) |

| Student evaluation breakdown | Ranked class list |
|---|---|
| ![Student evaluation](docs/screenshots/student-evaluation.png) | ![Rankings](docs/screenshots/admin-rankings.png) |

More screens, dialogs and role views are in [`docs/screenshots/`](docs/screenshots/).

## Main features

### Student
- Submit bonus-point applications with a category, title, description, requested points and supporting attachments.
- Upload PDF, PNG, JPG or JPEG files (up to 3 attachments, 5 MB each).
- Track each application through `PENDING_FIRST`, `PENDING_SECOND`, `APPROVED`, `REJECTED` and `RETURNED`.
- Edit a returned application, add/remove attachments and resubmit it.
- View an itemised personal evaluation: base score, approved bonuses, deductions, total, class rank and major rank.
- Export a personal Excel evaluation report.

### Class representative
- View applications for their own class only.
- Approve, reject or return applications during first-tier review.
- A rejection or return requires a review comment.
- View the complete review history and supporting attachments.

### Advisor / Instructor
- View applications for assigned classes only.
- Confirm final bonus points during second-tier review.
- Reject or return applications with comments.
- Batch approve, batch reject or batch return selected applications awaiting second-tier review.
- Enter base scores and disciplinary deductions for students in assigned classes.
- View class rankings and export a class ranking workbook.
- Export individual evaluation reports.

### Administrator
- Maintain majors, classes and user accounts.
- Assign one of the four system roles; assign students and class representatives to classes; assign advisors to one or more classes.
- Configure bonus and deduction categories with default/maximum points, active state, ordering and descriptions.
- Manage base scores and deductions across all classes.
- View rankings by class and by major.
- Export class ranking sheets and individual reports.

## Technology stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 4.0.10, Spring Web MVC, Spring Security 7, Spring Data JPA, Bean Validation |
| Authentication | JSON Web Tokens (JJWT 0.12.6), BCrypt password hashing |
| Database | MySQL 8.x (H2 in MySQL compatibility mode for tests) |
| Excel export | Apache POI 5.4.1 (`.xlsx`) |
| Frontend | Vue 3, Vue Router 5, Vite 8, Element Plus, ECharts, Axios |
| Testing | JUnit/Spring Boot integration tests, Playwright Core + Microsoft Edge browser smoke tests |

## Repository layout

```text
student-evaluation-system/
├── database/
│   └── init.sql                 # MySQL schema, database and application user
├── docs/
│   ├── diagrams/                # ER, state and score-workflow diagrams (+ sources)
│   ├── screenshots/             # Captured UI screens
│   ├── requirements.md          # Functional and non-functional requirements
│   ├── design.md                # Architecture, ERD, workflows, APIs and security
│   ├── project-plan.md          # Day-by-day plan, milestones and risks
│   ├── test-cases.md            # Manual and automated test cases
│   └── ai-usage-log.md          # Honest AI-assisted development log
├── frontend/
│   ├── src/                     # Vue pages, router, API client, stores and charts
│   ├── scripts/                 # Browser smoke tests and diagram renderer
│   └── package.json
├── sample-data/
│   └── supporting-document.png  # Sample attachment for manual testing and demos
├── scripts/
│   └── generate_sample_attachment.py
├── src/
│   ├── main/java/...            # Controllers, services, repositories, entities, security
│   ├── main/resources/          # application.yml and seed attachment
│   └── test/java/...            # H2 integration tests
├── pom.xml
├── mvnw / mvnw.cmd
└── README.md
```

## Prerequisites

- **Java 17** (`java -version` should report 17).
- **MySQL 8.0 or newer** (MySQL 8.4 was used during development).
- **Node.js 20 or newer** and npm for the Vue frontend.
- No system Maven is required; the Maven wrapper is included.

## Quick start

### 1. Initialize the database

Run the initialization script as a MySQL administrator:

```bash
mysql -u root -p < database/init.sql
```

The script creates the `student_evaluation` database, the `eval_app` application user, and all tables. The default application credentials are:

```text
database: student_evaluation
username: eval_app
password: EvalApp@2026
```

If your MySQL installation uses different credentials, set `DB_USERNAME` and `DB_PASSWORD` before starting the backend.

### 2. Start the backend

From the repository root:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The backend starts on `http://127.0.0.1:8080`.

On first startup, if the `users` table is empty, the application automatically seeds demo majors, classes, accounts, categories, applications, scores and deductions. Subsequent starts keep existing data.

### 3. Start the frontend

In a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Open `http://127.0.0.1:5173`. The Vite development server proxies `/api` to the backend on port 8080.

For a production bundle:

```bash
npm run build
npm run preview
```

The frontend uses hash-based routing, so `frontend/dist` can also be served from any static file host as long as `/api` is proxied to the backend.

### 4. Run the tests

Backend integration tests use an in-memory H2 database and do not touch MySQL:

```bash
./mvnw test
```

Browser smoke tests require both servers to be running and Microsoft Edge installed:

```bash
cd frontend
npm run test:ui       # captures the docs/screenshots set
npm run test:e2e      # creates, reviews and approves a test application
npm run test:returned # edits and resubmits the seeded returned application
```

Set `EDGE_PATH` if Edge is installed somewhere other than the default path.

`test:e2e` writes to the running demo database. To restore the clean seeded dataset, drop and recreate the database, run `database/init.sql`, and restart the backend.

## Demo accounts

All seeded accounts use the password:

```text
Password@123
```

| Username | Role | Scope |
|---|---|---|
| `admin` | Administrator | All majors, classes, users, categories, applications, scores and rankings |
| `advisor1` | Advisor / Instructor | `CS 2023 Class 1`, `CS 2023 Class 2` |
| `advisor2` | Advisor / Instructor | `BA 2023 Class 1` |
| `rep1` | Class Representative | `CS 2023 Class 1` |
| `rep2` | Class Representative | `CS 2023 Class 2` |
| `rep3` | Class Representative | `BA 2023 Class 1` |
| `student1`–`student4` | Student | `CS 2023 Class 1` |
| `student5`–`student8` | Student | `CS 2023 Class 2` |
| `student9`–`student12` | Student | `BA 2023 Class 1` |

Each student has a unique student number from `2023001` to `2023012`. The seeded demo data includes applications in every workflow state so every role can be demonstrated immediately.

### Suggested live demo path

1. Log in as `student1`, open **My applications** and submit a new application with `sample-data/supporting-document.png`.
2. Log in as `rep1`, open **First-tier review** and approve the new application.
3. Log in as `advisor1`, open **Second-tier review** and approve it with final points.
4. Log back in as `student1` and open **My evaluation** to see the updated bonus and ranking.
5. Log in as `admin`, open **Score management** and change a base score or record a deduction.
6. Open **Rankings** and export the class sheet. Open **Evaluation rules** to show category configuration.

## Scoring rules

```text
Total score = base score + sum(approved application final points) − sum(deduction record points)
```

- Base score is managed by an advisor of the student's class or by an administrator and must be between 0 and 100.
- Only applications in `APPROVED` status count toward the bonus total.
- A second-tier approval records a `finalPoints` value that can differ from the student's requested points, but cannot exceed the category maximum.
- Deductions use categories of type `DEDUCTION`.
- Class rankings use enabled students in the class; major rankings use enabled students in all classes of the major.
- Equal totals receive the same competition rank (1, 1, 3, …).
- Category weights are not used; the project uses the additive formula above.

## Role and data scope summary

| Capability | Student | Class rep | Advisor | Admin |
|---|---:|---:|---:|---:|
| View own applications | ✅ | — | — | ✅ (application detail) |
| Create / edit returned applications | ✅ | — | — | — |
| First-tier review | — | ✅ own class | — | — |
| Second-tier review / batch review | — | — | ✅ assigned classes | — |
| View own evaluation | ✅ | — | — | — |
| Enter base scores / deductions | — | — | ✅ assigned classes | ✅ all |
| View class rankings / export class sheet | — | — | ✅ assigned classes | ✅ all |
| View major rankings | — | — | — | ✅ |
| Export individual reports | ✅ own | — | ✅ assigned classes | ✅ all |
| Manage majors, classes, users | — | — | — | ✅ |
| Manage evaluation rules | — | — | — | ✅ |

Advisors can view major rankings only through the administrator account. This is an intentional privacy restriction: major rankings aggregate students across classes that an individual advisor may not advise.

## API overview

All endpoints except `POST /api/auth/login` require a valid `Authorization: Bearer <token>` header.

| Area | Method and path |
|---|---|
| Authentication | `POST /api/auth/login`, `GET /api/auth/me`, `PUT /api/auth/password` |
| Student applications | `GET /api/applications/my`, `POST /api/applications`, `GET /api/applications/{id}`, `PUT /api/applications/{id}`, `DELETE /api/applications/{id}/attachments/{attachmentId}` |
| First-tier review | `GET /api/reviews/first`, `POST /api/reviews/{id}/first` |
| Second-tier review | `GET /api/reviews/second`, `POST /api/reviews/{id}/second`, `POST /api/reviews/batch/second` |
| Categories (active list) | `GET /api/categories` |
| Scores and deductions | `GET /api/scores/classes`, `GET /api/scores/students?classId=`, `GET /api/scores/my`, `GET /api/scores/student/{studentId}`, `PUT /api/scores/base/{studentId}`, `POST /api/deductions`, `PUT /api/deductions/{id}`, `DELETE /api/deductions/{id}` |
| Rankings | `GET /api/rankings/class/{classId}`, `GET /api/rankings/major/{majorId}` |
| Exports | `GET /api/exports/classes/{classId}`, `GET /api/exports/students/{studentId}` |
| Attachments | `GET /api/attachments/{id}/download` |
| Statistics | `GET /api/stats/overview` |
| Admin organisation | `GET/POST/PUT/DELETE /api/admin/majors`, `GET/POST/PUT/DELETE /api/admin/classes` |
| Admin users | `GET/POST/PUT /api/admin/users`, `GET /api/admin/users/{id}` |
| Admin categories | `GET/POST/PUT /api/admin/categories` |

## Security and edge-case handling

- **Authentication:** JWT bearer tokens, BCrypt password hashing, disabled accounts are rejected by the JWT filter.
- **Authorisation:** `@PreAuthorize` role checks at controllers plus service-level resource-scope checks for every class, student and application.
- **Data isolation:** students see only their own applications and score; class representatives only their own class; advisors only assigned classes; major rankings are admin-only.
- **File upload safety:** file extension allow-list, signature/magic-byte verification, 5 MB per-file limit, 3-file limit, random stored filenames, path traversal protection, authorised downloads only.
- **Duplicate submission:** an active application with the same title and category is blocked for the same student; the student row is locked while creating or resubmitting.
- **Concurrent review decisions:** applications use optimistic locking plus pessimistic row locks for state transitions; stale or duplicate decisions return `409 Conflict`.
- **Validation and errors:** Jakarta Bean Validation on request DTOs; consistent JSON error responses for validation, authorisation, conflicts and upload errors.
- **SQL safety:** all database access goes through Spring Data JPA; no dynamic SQL is built from request values.
- **Excel exports:** generated server-side with Apache POI and permission-checked before the file is created.
- **Audit trail:** every submit, resubmit, approve, reject and return action is stored in `review_history` with reviewer, comment and timestamp.

## Important design decisions and current limitations

- This is a **single-role account model**: a class representative account performs the representative role and is not also treated as an evaluated student. This avoids self-review conflicts and keeps the four-role workflow explicit.
- Evaluation data is maintained for the **current evaluation period**. Academic-term switching is not implemented because the topic requirements do not define multiple terms; adding an `evaluation_period` entity would be a straightforward extension.
- The scoring mode is the additive formula. Weighted-category mode is not implemented.
- Major rankings are admin-only for privacy.
- The default JWT secret and demo credentials are for the course demo. Replace `JWT_SECRET`, use a private password, and disable sample seeding in any real deployment.
- Email notifications and real-time updates are not implemented.
- The frontend and backend run as separate development servers in the documented quick start; the production frontend build can be hosted behind a reverse proxy that forwards `/api` to the backend.

## Documentation and process artefacts

- [Requirements](docs/requirements.md)
- [System design and architecture](docs/design.md)
- [Project plan and milestones](docs/project-plan.md)
- [Test cases](docs/test-cases.md)
- [AI Usage Log](docs/ai-usage-log.md)
- [Live defence guide](docs/defense-guide.md)
- [Day 5 instructor check sheet](docs/day5-check.md)
- [Project report — Day 5 working draft (PDF)](docs/report/CampusEval_Project_Report.pdf) · [DOCX](docs/report/CampusEval_Project_Report.docx)
- [Architecture diagram](docs/diagrams/architecture.png) ([Mermaid source](docs/diagrams/architecture.mmd))
- [ER diagram](docs/diagrams/er-diagram.png) ([Mermaid source](docs/diagrams/er-diagram.mmd))
- [Application state diagram](docs/diagrams/application-state.png) ([Mermaid source](docs/diagrams/application-state.mmd))
- [Score workflow](docs/diagrams/score-workflow.png)

## Sampling and reproducibility notes

- Sample attachment: [`sample-data/supporting-document.png`](sample-data/supporting-document.png).
- Uploaded attachments are stored under `uploads/` (ignored by Git) and are served only after an identity and scope check.
- The database script and sample data are intentionally deterministic so that the day-10 demo can be repeated from a clean checkout.
- The backend integration test suite currently contains **9 passing tests**, covering authentication, scoring, ranking ties, role isolation, both review tiers, batch approval, upload spoofing and base-score permissions.

---

This repository is an academic software-project training deliverable. Sample data and credentials are fictional and intended for demonstration only.
