# System Requirements — CampusEval

## 1. Purpose and scope

CampusEval is a web-based Student Comprehensive Evaluation and Conduct Credit Management System. It digitises the complete evaluation cycle for a class or major:

1. configure evaluation categories and scoring rules;
2. record base academic scores and disciplinary deductions;
3. let students submit bonus-point applications with supporting documents;
4. run a first-tier review by the class representative;
5. run a second-tier review by the assigned advisor or instructor, including final-point confirmation and batch review;
6. automatically calculate totals and rankings;
7. generate class ranking sheets and individual evaluation reports as Excel workbooks;
8. expose role-scoped dashboards and statistics.

The project is an individual 10-day software project for the Software Project Training course. The selected topic is **Topic 6: Student Comprehensive Evaluation & Conduct Credit Management System**.

## 2. Actors and roles

| Actor | Description | Scope |
|---|---|---|
| Student | An evaluated student | Own applications and own evaluation |
| Class Representative | Student representative responsible for first-tier review | One class |
| Advisor / Instructor | Faculty member responsible for second-tier review and score entry | One or more assigned classes |
| Administrator | System administrator | All majors, classes, users, categories, scores and rankings |

Each account has exactly one role. Class representative accounts are not themselves treated as evaluated students.

## 3. Business rules

| Rule | Detail |
|---|---|
| Score formula | `Total = base score + approved bonus points − deduction points` |
| Base score range | 0.00 to 100.00 |
| Bonus application points | Greater than zero and not greater than the category maximum |
| Final points | Confirmed by the advisor; greater than zero and not greater than the category maximum |
| Deduction points | Greater than zero and not greater than the category maximum |
| Ranking | Sort by total descending; ties share a competition rank (1, 1, 3, ...) |
| Ranking population | Enabled `STUDENT` accounts only |
| Application states | `PENDING_FIRST` → `PENDING_SECOND` → `APPROVED`, with `REJECTED` and `RETURNED` branches |
| Attachments | 1–3 files per application; PDF, PNG, JPG or JPEG; maximum 5 MB each |
| Review comments | Required for first-tier reject/return and second-tier reject/return |
| Duplicate submission | Active application with the same title and category for the same student is blocked |
| Duplicate review | A review decision is rejected if the application is no longer in the required state |
| Category references | Category type cannot change while applications or deductions reference it |
| Class representative limit | A class may have only one active class representative |
| Role changes | A student with evaluation data cannot be changed to another role |
| Deletion safety | Majors and classes cannot be deleted while referenced by classes or users |

## 4. Functional requirements

### 4.1 Authentication and account security

| ID | Requirement |
|---|---|
| FR-AUTH-01 | The system shall authenticate users with username and password. |
| FR-AUTH-02 | Passwords shall be stored as BCrypt hashes. |
| FR-AUTH-03 | Disabled accounts shall not be able to sign in. |
| FR-AUTH-04 | A successful login shall return a signed JWT and the authenticated user profile. |
| FR-AUTH-05 | The JWT shall expire after a configurable period. |
| FR-AUTH-06 | Authenticated users shall be able to change their own password. |
| FR-AUTH-07 | Every protected request shall resolve the current user from the JWT and enforce role and data-scope rules. |

### 4.2 Organisation and user management

| ID | Requirement |
|---|---|
| FR-ORG-01 | Administrators shall create, update and delete majors with unique code and name. |
| FR-ORG-02 | Administrators shall create, update and delete classes linked to a major. |
| FR-ORG-03 | Administrators shall create and update user accounts with role, class scope, student number, email, enabled state and password. |
| FR-ORG-04 | Student and class representative accounts shall be linked to a class. |
| FR-ORG-05 | Advisor accounts shall be linked to one or more classes through an assignment table. |
| FR-ORG-06 | Only one active class representative per class shall be allowed. |
| FR-ORG-07 | Administrators shall not disable their own account or change their own role. |
| FR-ORG-08 | The last active administrator shall not be disabled or demoted. |
| FR-ORG-09 | Changing a student's role shall be blocked when evaluation data already exists. |

### 4.3 Evaluation categories and rules

| ID | Requirement |
|---|---|
| FR-CAT-01 | Administrators shall create and update categories with name, type, default points, maximum points, active state, description and sort order. |
| FR-CAT-02 | Category type shall be `BONUS` or `DEDUCTION`. |
| FR-CAT-03 | Default points shall not exceed maximum points. |
| FR-CAT-04 | Category names shall be unique. |
| FR-CAT-05 | Inactive categories shall not accept new applications or deductions. |
| FR-CAT-06 | A category's type shall not be changed while it has existing references. |
| FR-CAT-07 | Authenticated users shall be able to read the active category list. |

### 4.4 Student bonus applications

| ID | Requirement |
|---|---|
| FR-APP-01 | Students shall create applications by selecting an active bonus category, title, description and requested points. |
| FR-APP-02 | An application shall include 1–3 supporting attachments. |
| FR-APP-03 | The system shall validate attachment extension, magic-byte signature, size and count. |
| FR-APP-04 | Stored attachment filenames shall be randomised; the original name shall be displayed separately. |
| FR-APP-05 | Students shall be able to list their own applications and view their application detail. |
| FR-APP-06 | Students shall be able to edit and resubmit applications in `RETURNED` state. |
| FR-APP-07 | Students shall be able to remove an attachment only while the application is `RETURNED`, and the last attachment shall not be removed. |
| FR-APP-08 | An active duplicate with the same title and category for the same student shall be blocked. |
| FR-APP-09 | Students shall not access another student's application or evaluation. |

### 4.5 First-tier review

| ID | Requirement |
|---|---|
| FR-REV1-01 | The class representative of a class shall see only applications submitted by students in that class. |
| FR-REV1-02 | The class representative shall approve, reject or return applications in `PENDING_FIRST` state. |
| FR-REV1-03 | Rejection and return shall require a comment. |
| FR-REV1-04 | Approval shall move the application to `PENDING_SECOND`. |
| FR-REV1-05 | A returned application shall move to `RETURNED` and be editable by its student. |
| FR-REV1-06 | Review actions shall be stored in `review_history`. |
| FR-REV1-07 | A class representative shall not review another class. |

### 4.6 Second-tier review and batch actions

| ID | Requirement |
|---|---|
| FR-REV2-01 | An advisor shall see only applications from assigned classes. |
| FR-REV2-02 | The advisor shall approve, reject or return applications in `PENDING_SECOND` state. |
| FR-REV2-03 | Approval shall require final points greater than zero and not greater than the category maximum. |
| FR-REV2-04 | Final points may differ from the student's requested points. |
| FR-REV2-05 | Rejection and return shall require a comment. |
| FR-REV2-06 | The advisor shall be able to batch approve, batch reject or batch return selected applications. |
| FR-REV2-07 | Batch approval shall use each application's requested points. |
| FR-REV2-08 | Batch review shall be all-or-nothing. |
| FR-REV2-09 | Review actions shall be stored in `review_history` with reviewer, comment and timestamp. |

### 4.7 Base scores, deductions and totals

| ID | Requirement |
|---|---|
| FR-SC-01 | An administrator or an advisor assigned to the student's class shall enter or update a base score. |
| FR-SC-02 | The base score shall be between 0 and 100. |
| FR-SC-03 | An administrator or assigned advisor shall add, update and delete deduction records using active deduction categories. |
| FR-SC-04 | Each deduction shall include points, a category and a reason. |
| FR-SC-05 | The system shall automatically calculate the total using the configured formula. |
| FR-SC-06 | Pending, rejected and returned applications shall not add bonus points. |
| FR-SC-07 | A student's itemised evaluation shall list approved bonus items and deductions. |
| FR-SC-08 | A student shall see only their own evaluation unless they are an administrator or an assigned advisor. |

### 4.8 Rankings, statistics and exports

| ID | Requirement |
|---|---|
| FR-RK-01 | The system shall produce a class ranking for a selected class. |
| FR-RK-02 | The system shall produce a major ranking for a selected major. |
| FR-RK-03 | Equal totals shall receive the same rank and the next rank shall skip. |
| FR-RK-04 | An administrator or assigned advisor shall view class rankings. |
| FR-RK-05 | Only an administrator shall view major rankings. |
| FR-RK-06 | The system shall show role-scoped overview statistics and charts. |
| FR-RK-07 | Authorised users shall export a class ranking sheet as `.xlsx`. |
| FR-RK-08 | Authorised users shall export an individual evaluation report as `.xlsx`. |
| FR-RK-09 | The individual report shall include summary, approved bonus items and deductions. |

### 4.9 Audit and demonstration data

| ID | Requirement |
|---|---|
| FR-AUD-01 | Application submissions, resubmissions, approvals, rejections and returns shall be recorded in review history. |
| FR-SEED-01 | A fresh database shall receive demo majors, classes, users, categories, scores, deductions and applications. |
| FR-SEED-02 | The demo dataset shall include every workflow status and at least one class/major ranking example. |

## 5. Permission matrix

| Capability | Student | Class Representative | Advisor | Administrator |
|---|---:|---:|---:|---:|
| Sign in / change own password | ✅ | ✅ | ✅ | ✅ |
| Read active categories | ✅ | ✅ | ✅ | ✅ |
| Create application | ✅ own | — | — | — |
| View application | ✅ own | ✅ own class | ✅ assigned classes | ✅ detail |
| First-tier decision | — | ✅ own class | — | — |
| Second-tier decision / batch | — | — | ✅ assigned classes | — |
| Enter base score / deductions | — | — | ✅ assigned classes | ✅ all |
| View individual evaluation | ✅ own | — | ✅ assigned classes | ✅ all |
| Class ranking / class export | — | — | ✅ assigned classes | ✅ all |
| Major ranking | — | — | — | ✅ |
| Individual report export | ✅ own | — | ✅ assigned classes | ✅ all |
| Manage majors / classes / users / rules | — | — | — | ✅ |

## 6. Workflow specifications

### 6.1 Bonus application lifecycle

```text
Student submits
      ↓
PENDING_FIRST
  ├─ class rep approves → PENDING_SECOND
  ├─ class rep rejects  → REJECTED
  └─ class rep returns  → RETURNED
                            └─ student edits/resubmits → PENDING_FIRST

PENDING_SECOND
  ├─ advisor approves → APPROVED (final points recorded)
  ├─ advisor rejects  → REJECTED
  └─ advisor returns  → RETURNED
                          └─ student edits/resubmits → PENDING_FIRST
```

A detailed state diagram is available at [application-state.png](diagrams/application-state.png).

### 6.2 Review history

Each action records:

- the application;
- the reviewer (or the student for submission/resubmission);
- the action type (`SUBMIT`, `RESUBMIT`, `FIRST_APPROVE`, `FIRST_REJECT`, `FIRST_RETURN`, `SECOND_APPROVE`, `SECOND_REJECT`, `SECOND_RETURN`);
- an optional comment;
- a timestamp.

### 6.3 Score and ranking calculation

1. For each enabled student, start with the base score (or zero when not entered).
2. Add final points from all `APPROVED` applications.
3. Subtract all recorded deduction points.
4. Round to two decimal places using half-up rounding.
5. Sort descending by total, then ascending by student number.
6. Assign competition ranks; equal totals share the same rank.

The detailed score workflow is at [score-workflow.png](diagrams/score-workflow.png).

## 7. Input validation and edge cases

| Case | Expected behaviour |
|---|---|
| Wrong password | `401 Unauthorized`, generic message |
| Disabled account | Cannot sign in; existing token is rejected by the JWT filter |
| Missing required form field | `400 Bad Request` with field errors |
| Requested points above category maximum | `400 Bad Request` |
| Requested points equal to zero or negative | `400 Bad Request` |
| Reject/return without comment | `400 Bad Request` |
| Second-tier approval above category maximum | `400 Bad Request` |
| No attachment on a new application | `400 Bad Request` |
| More than 3 attachments | `400 Bad Request` |
| File larger than 5 MB | `400 Bad Request` |
| `.png` file whose content is not a PNG | `400 Bad Request` |
| Duplicate active application title/category | `409 Conflict` |
| Review by the wrong role or class | `403 Forbidden` |
| Review on a stale status | `409 Conflict` |
| Simultaneous decisions | Row lock plus `@Version`; later decision returns `409` |
| Delete major with classes | `409 Conflict` |
| Delete class with users or advisors | `409 Conflict` |
| Duplicate class representative for a class | `409 Conflict` |
| Demote or disable the last active administrator | `409 Conflict` |
| Change a student role with evaluation data | `409 Conflict` |
| Inactive category selected for a new record | `400 Bad Request` |
| Score tie | Same rank; next rank skips |
| Student without a base score | Included with zero base; displayed as “Not entered” |
| Deductions greater than base + bonus | Negative total is allowed by the literal formula |

## 8. Non-functional requirements

| Area | Requirement |
|---|---|
| Security | JWT authentication, BCrypt, server-side role and scope checks, file validation, no raw SQL from request values |
| Reliability | Transactional workflow actions, optimistic locking, row locking for state transitions |
| Usability | Clear role-based navigation, status tags, inline errors, review history, responsive layout |
| Maintainability | Layered backend, typed DTOs, central exception handler, reusable Vue components, Mermaid/PlantUML diagram sources |
| Testability | H2 integration tests independent of local MySQL; browser smoke tests; deterministic seed data |
| Reproducibility | `database/init.sql`, Maven wrapper, npm lock file, README setup steps and sample accounts |
| Performance | Ranking and score calculations batch-fetch data; suitable for class/major sized datasets |
| Observability | Structured application logs, review-history audit trail |
| Portability | Java 17, MySQL 8, Node 20+; browser SPA with hash routing |
| Documentation | Requirements, design, ERD, workflow diagrams, test cases, AI usage log and defence guide |

## 9. Assumptions and out of scope

### Assumptions

- A class belongs to exactly one major.
- A student belongs to exactly one class.
- A class representative belongs to exactly one class.
- An advisor may be assigned to multiple classes.
- Each account uses one of the four roles.
- Only evaluated students are accounts with role `STUDENT`.

### Out of scope for this version

- Real payment or financial processing.
- Email or SMS notifications.
- Multi-term or multi-year academic period management.
- Weighted category mode.
- Real-time co-editing, live chat or websocket updates.
- Integration with an external student information system.
- Production-grade deployment automation and external secret storage.

## 10. Traceability to the course rubric

| Rubric dimension | How this project addresses it |
|---|---|
| System completeness and engineering quality (30%) | End-to-end workflows, RBAC, validation, error handling, Excel export, UI, reproducible README + SQL |
| Process milestones, Git and peer testing (25%) | Incremental commit history, design and planning artefacts, AI usage log; peer-testing record to be added after Day 8 |
| Mid-term change request response (15%) | Layered architecture and central domain model are ready for a DB + backend + frontend extension; actual change to be recorded after the Day 6 announcement |
| Live defence and code mastery (30%) | Reviewer checklist, API flow maps, transaction and security notes, explicit design decisions and limitations |

## 11. Acceptance summary

The system is considered complete for the course when:

- a clean database can be initialised with `database/init.sql`;
- the backend starts and seeds the demo dataset;
- all four roles can sign in and see their role-specific navigation;
- a student can submit, edit/return, resubmit and view an application;
- a class representative and advisor can complete both review tiers, including batch actions;
- base scores and deductions update totals and rankings correctly;
- a class ranking and individual report can be exported as `.xlsx`;
- unauthorised cross-class, cross-student and admin-only requests are rejected;
- backend integration tests and documented smoke tests pass.
