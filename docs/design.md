# System Design — CampusEval

## 1. Architectural overview

CampusEval is a three-tier web application:

- **Client:** a Vue 3 single-page application built with Element Plus and ECharts.
- **API:** a Spring Boot 4 REST API with Spring Security, Spring Web MVC, Spring Data JPA and Bean Validation.
- **Data:** MySQL 8 for relational data and a local `uploads/` directory for attachments.

![Architecture](diagrams/architecture.png)

The frontend keeps the JWT and profile in browser `localStorage` and sends `Authorization: Bearer <token>` on every protected request. Vite proxies `/api` to the backend during development. The production frontend bundle is static and uses hash routing.

### Backend layers

| Layer | Package | Responsibility |
|---|---|---|
| Web / controllers | `controller` | HTTP endpoints, `@PreAuthorize` role gates, request binding |
| Security | `security`, `config` | JWT extraction, password encoding, CORS, stateless security filter chain |
| Services | `service` | Business rules, state transitions, resource-level data scope, score/ranking logic, exports |
| Persistence | `repository`, `entity` | JPA entities and Spring Data repositories |
| Protection | `exception` | Consistent JSON error responses |
| Bootstrap | `bootstrap` | Deterministic demo data seeding |

Key service classes:

- `AuthService` — login, profile, password change.
- `UserService` — account and role-scope maintenance.
- `OrganizationService` — majors and classes.
- `CategoryService` — bonus/deduction rules.
- `ApplicationService` — creation, resubmission, attachment removal, queue listing.
- `ReviewService` — first-tier, second-tier and batch decisions.
- `ScoreService` — base scores, deductions, totals, rankings and score details.
- `StatsService` — role-scoped dashboard statistics.
- `ExportService` — Apache POI Excel generation.
- `FileStorageService` / `AttachmentService` — secure upload/download.
- `AccessScopeService` — central RBAC resource checks.

### Frontend structure

```text
frontend/src/
├── api/            # Axios instance, token handling, authenticated download
├── components/     # EChart wrapper
├── layouts/        # Sidebar + top bar + role navigation
├── pages/          # Login, Dashboard, reviews, scores, rankings, admin pages
├── router/         # Route metadata, authentication and role guards
├── stores/         # Reactive authentication store
├── styles/         # Shared design system
├── utils/          # Chart options
└── constants.js    # Labels, status tags, formatting helpers
```

Routes are protected in two layers: the Vue router checks the role before rendering, and every backend endpoint still enforces `@PreAuthorize` and service-level scope. Hiding a page in the UI is therefore never the only protection.

## 2. Technology decisions

| Decision | Rationale |
|---|---|
| Spring Boot 4.0.10 / Java 17 | Current stable stack available from Spring Initializr; matches recommended Spring Boot technology from the topic bank. |
| JWT, stateless security | Simple separation between Vue dev server and REST API; no server-side session state. |
| JPA + MySQL | Reproducible SQL-backed persistence with relationship modelling and transaction support. |
| H2 for tests | Integration tests can run on a clean machine without a MySQL service. |
| Pessimistic lock + `@Version` | Review transitions cannot be applied twice; optimistic locking adds a second safety net. |
| Local file storage | Topic bank permits local storage; no cloud dependency. |
| Apache POI | Reliable `.xlsx` generation with formatting. |
| Vue 3 + Element Plus + ECharts | Component-based UI with accessible inputs, tables and charts. |
| `database/init.sql` + Hibernate `validate` | Schema is explicit and reproducible; the application validates its entities against the script rather than relying on auto-DDL. |
| Hash routing | The static frontend works behind a simple host without a server-side SPA fallback. |

## 3. Data model

![ER diagram](diagrams/er-diagram.png)

The Mermaid source is at [er-diagram.mmd](diagrams/er-diagram.mmd). The SQL implementation is at [database/init.sql](../database/init.sql).

### 3.1 tables

| Table | Purpose | Important constraints |
|---|---|---|
| `majors` | Academic majors | unique `code`, unique `name` |
| `school_classes` | Classes belonging to a major | unique `code`, unique `(major_id, name)` |
| `users` | All four account types | unique `username`, unique `student_no`; nullable `class_id` |
| `advisor_classes` | Many-to-many advisor assignment | composite primary key `(user_id, class_id)` |
| `evaluation_categories` | Bonus and deduction rules | unique `name`; check on `type` |
| `bonus_applications` | Student bonus submissions and state | status check; version column; reviewer references |
| `application_attachments` | Local files linked to an application | FK to application |
| `review_history` | Audit trail of every workflow action | action check; reviewer reference |
| `base_scores` | One base academic score per student | unique `student_id` |
| `deduction_records` | Disciplinary deduction entries | FK to student, category and recorder |

### 3.2 Relationship notes

- A major has many classes; a class belongs to one major.
- Students and class representatives are linked to a class through `users.class_id`.
- Advisors are linked through `advisor_classes`, allowing multiple advisors and multiple classes.
- An application belongs to one student and one category.
- Attachments and review history belong to one application and cascade on deletion in the SQL script.
- A base score is one-to-one with a student.
- Deduction records reference a student, a deduction category and the user who recorded it.

### 3.3 Enum-like values

`role`, `evaluation_categories.type`, `bonus_applications.status` and `review_history.action` are `VARCHAR` columns with check constraints. JPA maps them as `@Enumerated(EnumType.STRING)` with `@JdbcTypeCode(SqlTypes.VARCHAR)`, so the schema and Java model use the same string values and remain readable in SQL.

## 4. Application state machine

![Application state diagram](diagrams/application-state.png)

The Mermaid source is at [application-state.mmd](diagrams/application-state.mmd).

### 4.1 State transitions

| Current state | Action | Actor | New state | Comment |
|---|---|---|---|---|
| — | Submit | Student | `PENDING_FIRST` | Requires at least one valid attachment |
| `PENDING_FIRST` | First-tier approve | Class rep, same class | `PENDING_SECOND` | Reviewer and time stored |
| `PENDING_FIRST` | First-tier reject | Class rep, same class | `REJECTED` | Comment required |
| `PENDING_FIRST` | First-tier return | Class rep, same class | `RETURNED` | Comment required |
| `PENDING_SECOND` | Second-tier approve | Advisor, assigned class | `APPROVED` | `finalPoints` required |
| `PENDING_SECOND` | Second-tier reject | Advisor, assigned class | `REJECTED` | Comment required |
| `PENDING_SECOND` | Second-tier return | Advisor, assigned class | `RETURNED` | Comment required |
| `RETURNED` | Returned-application update | Student owner | `PENDING_FIRST` | Review fields cleared; resubmission history added |
| `RETURNED` | Remove attachment | Student owner | `RETURNED` | At least one attachment must remain |

### 4.2 State consistency rules

- `ApplicationService` locks the student row while creating or resubmitting and locks the application row while changing state.
- `@Version` prevents overwriting an application changed by another transaction.
- A second decision on a stale state returns `409 Conflict`.
- Batch decisions validate every selected application before applying any change. The operation runs in one transaction and is all-or-nothing.
- The review history stores all prior comments even after a resubmission clears current reviewer fields.

## 5. Score and ranking design

![Score workflow](diagrams/score-workflow.png)

### 5.1 Calculation

```text
baseScore        = base_scores.score or 0 if missing
approvedBonus    = sum(bonus_applications.final_points where status = APPROVED)
deductionTotal   = sum(deduction_records.points)
totalScore       = baseScore + approvedBonus - deductionTotal
```

Values are normalised to two decimal places using `HALF_UP`.

### 5.2 Ranking

- Class ranking population: enabled `STUDENT` users whose `class_id` matches the selected class.
- Major ranking population: enabled `STUDENT` users whose class belongs to the selected major.
- Sort order: total descending, student number ascending, then id.
- Competition ranking: equal totals get the same rank and the following rank skips (1, 1, 3, …).
- Base scores, bonus totals and deduction totals are batch-loaded for a whole population rather than queried one student at a time.

### 5.3 Student breakdown

`GET /api/scores/my` returns:

- base, approved bonus, deduction and total;
- class and major rank plus population sizes;
- approved bonus items with category, requested points and final points;
- deduction items with category, points, reason, recorder and timestamp.

### 5.4 Scope decision

Major rankings are admin-only. An advisor only sees the classes assigned to them; allowing a major ranking would expose students from classes the advisor is not responsible for. Students still see their own major rank inside their private evaluation.

## 6. API design

The API is JSON over HTTPS in production. Authentication uses a bearer JWT. Validation failures and business errors use a consistent structure:

```json
{
  "timestamp": "2026-12-18T01:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "fieldErrors": {
    "username": "must not be blank"
  }
}
```

### 6.1 Endpoint groups

| Group | Endpoints |
|---|---|
| Auth | `POST /api/auth/login`, `GET /api/auth/me`, `PUT /api/auth/password` |
| Student applications | `GET /api/applications/my`, `POST /api/applications`, `GET /api/applications/{id}`, `PUT /api/applications/{id}`, `DELETE /api/applications/{id}/attachments/{attachmentId}` |
| First-tier | `GET /api/reviews/first`, `POST /api/reviews/{id}/first` |
| Second-tier | `GET /api/reviews/second`, `POST /api/reviews/{id}/second`, `POST /api/reviews/batch/second` |
| Categories | `GET /api/categories`, admin CRUD under `/api/admin/categories` |
| Scores and deductions | `GET /api/scores/classes`, `GET /api/scores/students?classId=`, `GET /api/scores/my`, `GET /api/scores/student/{studentId}`, `PUT /api/scores/base/{studentId}`, `POST /api/deductions`, `PUT /api/deductions/{id}`, `DELETE /api/deductions/{id}` |
| Rankings | `GET /api/rankings/class/{classId}`, `GET /api/rankings/major/{majorId}` |
| Exports | `GET /api/exports/classes/{classId}`, `GET /api/exports/students/{studentId}` |
| Attachments | `GET /api/attachments/{id}/download` |
| Stats | `GET /api/stats/overview` |
| Admin | `/api/admin/majors`, `/api/admin/classes`, `/api/admin/users` |

### 6.2 Authorisation pattern

Each controller method has a coarse role gate:

```java
@GetMapping("/reviews/first")
@PreAuthorize("hasRole('CLASS_REP')")
public List<ApplicationSummaryDto> firstQueue(...) {
    return applicationService.listForFirstReview(status);
}
```

The service then checks resource scope, for example:

```java
accessScopeService.assertCanReviewFirst(actor, application.getStudent());
```

This is what prevents a class representative in class A from reviewing an application from class B even if they know the application ID.

## 7. Security design

### 7.1 Authentication

- Passwords are encoded with `BCryptPasswordEncoder`.
- Login returns a signed HMAC JWT with subject, role and expiry.
- `JwtAuthenticationFilter` loads the current user from the database, rejects disabled accounts and sets the SecurityContext with a `ROLE_<role>` authority.
- There is no session; the API is stateless.
- `UserDetailsServiceAutoConfiguration` is excluded because the project uses its own login endpoint and JWT flow.

### 7.2 Authorisation and data isolation

| Actor | Enforced rule |
|---|---|
| Student | Only self for applications and evaluation |
| Class rep | Only students whose `class_id` equals the representative's class |
| Advisor | Only students whose class is in the advisor's advised class set |
| Admin | All resources |

`AccessScopeService` is the single place where these rules are expressed. Controllers and services use it consistently.

### 7.3 File uploads

`FileStorageService`:

- accepts only PDF, PNG, JPG and JPEG;
- checks the magic bytes for each extension;
- enforces a 5 MB per-file limit and 3-file limit;
- removes directory components from the original name;
- generates a random stored filename;
- rejects paths outside the configured upload directory during download;
- deletes orphaned files when validation or saving fails.

`AttachmentService` checks access through the owning application before returning a file. Downloads set a UTF-8 `Content-Disposition` header with the original filename.

### 7.4 Other protections

- Bean Validation on JSON request DTOs; explicit service validation for multipart form fields.
- Parameterised JPA queries only.
- Role-change, self-disable and last-admin protection in `UserService`.
- Unique constraints on usernames, student numbers, major codes/names, class codes and category names.
- `409 Conflict` for duplicate active applications, duplicate class representatives and stale review decisions.
- CORS is restricted to configured origins.
- The default JWT secret is a development placeholder; `JWT_SECRET` must be overridden for real deployments.

## 8. Transactions, concurrency and consistency

- Services that change data are `@Transactional`.
- `ApplicationService` and `ReviewService` use `findByIdForUpdate` (pessimistic lock) for workflow transitions.
- Creating or resubmitting an application locks the student row; this serialises duplicate-title checks.
- `bonus_applications.version` is a JPA `@Version` column. An optimistic locking failure maps to `409`.
- Batch review validates the complete selection before applying changes; a failure leaves all selected applications untouched.
- Unique constraints provide database-level protection against duplicate usernames and student numbers.
- File-system writes are best-effort cleaned up if the database operation fails.

## 9. Error handling

`GlobalExceptionHandler` maps:

| Exception | HTTP status |
|---|---|
| `BusinessException` | its declared `HttpStatus` |
| `MethodArgumentNotValidException` | 400 with field errors |
| Constraint violations | 400 |
| Malformed JSON / missing parameters | 400 |
| Invalid multipart request | 400 |
| File too large | 413 |
| `AccessDeniedException` | 403 |
| Data integrity violation | 409 |
| Optimistic locking failure | 409 |
| Unexpected exception | 500 with a generic message |

Security exceptions return JSON from `RestAuthenticationEntryPoint` (401) and `RestAccessDeniedHandler` (403).

## 10. Frontend design

### 10.1 Navigation by role

| Role | Navigation |
|---|---|
| Admin | Dashboard, Majors, Classes, User accounts, Evaluation rules, Score management, Rankings |
| Advisor | Dashboard, Second-tier review, Score management, Rankings |
| Class rep | Dashboard, First-tier review |
| Student | Dashboard, My applications, My evaluation |

The router meta `roles` and the backend both protect these routes.

### 10.2 UI states

- `PENDING_FIRST`, `PENDING_SECOND`, `APPROVED`, `REJECTED`, `RETURNED` are shown as colour-coded tags.
- Tables support filtering, empty states, loading indicators and confirmation dialogs.
- Dialogs show review history and attachments so a reviewer can decide without leaving the queue.
- Student application dialogs show returned comments and allow attachment removal/addition.
- Score management uses a class selector and a student drill-down with base-score editing, deduction CRUD and export.

### 10.3 Browser verification

`frontend/scripts/ui-smoke.mjs` signs in as all four roles, captures the main routes and opens key dialogs with Playwright Core against Microsoft Edge. `frontend/scripts/e2e-workflow.mjs` creates a real application through the form, uploads the sample PNG, approves it as a class representative, approves it as an advisor and verifies the student sees the approved status.

## 11. Excel export design

- **Class ranking workbook:** title row, metadata row, header row, columns for rank, student number, name, class, major, base, bonus, deductions and total. Auto-filter and frozen header are enabled.
- **Individual report workbook:** three sheets — Evaluation Summary, Approved Bonus Items and Deductions. The summary includes the score equation and class/major rank.
- Both exports are generated on the server with Apache POI; authorization is enforced before generation.
- Export files are returned as `.xlsx` with a UTF-8 filename.

## 12. Configuration and data seeding

`application.yml` contains:

- datasource URL, username and password overridable by environment variables;
- JWT secret and expiration;
- upload directory and limits;
- CORS allowed origins;
- seed enable/disable switch.

`SeedDataInitializer` runs only when `app.seed.enabled=true` and `users` is empty. It creates two majors, three classes, 18 accounts, six categories, base scores, deductions and 16 applications across all statuses. The sample attachment is stored under both `src/main/resources/seed/` and `sample-data/`.

## 13. Deployment and reproducibility

1. Run `database/init.sql` in MySQL 8.
2. Start the Spring Boot backend. Hibernate validates the schema; no automatic DDL is used.
3. Start the Vue frontend with `npm run dev` or build it with `npm run build`.

The application is intentionally simple to run for a classroom demo: no external queue, cache, cloud storage or third-party search service is required.

## 14. Testing strategy

| Level | Coverage |
|---|---|
| Context test | Spring context starts with the H2 test profile |
| Integration tests | Authentication, score formula, ranking ties, role isolation, both review tiers, batch approval, upload signature check, base-score scope |
| API smoke tests | Login, stats, queues, rankings, attachments, exports |
| Browser smoke tests | All four role dashboards, main pages and key dialogs |
| Browser end-to-end | Student create → class rep approve → advisor approve → student sees approved |

Tests use H2, while the manual and browser checks exercise the MySQL-backed application.

## 15. Extension points and limitations

- **Term management:** adding an `evaluation_period` entity and a period filter to applications, base scores, deductions and rankings would enable multiple academic years.
- **Weighted scoring:** a scoring-strategy interface could replace or extend the current additive calculator.
- **Notifications:** status-change events could feed an email or in-app notification service.
- **Bulk import:** base scores and deductions could be imported from Excel using the same POI dependency.
- **Deployment:** the current setup runs API and SPA as two processes; a reverse-proxy or static-resource packaging step could produce one origin.
- **Single-role accounts:** class representatives are not also evaluated students. Supporting dual-role accounts would require separate role assignments and conflict-of-interest rules.
