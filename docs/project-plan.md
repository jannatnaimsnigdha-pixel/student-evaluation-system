# Personal Development Plan & Project Schedule

**Project:** Student Comprehensive Evaluation & Conduct Credit Management System (Topic 6)  
**Format:** Individual, 10-day intensive project  
**Repository:** `student-evaluation-system` (GitHub)  
**Reference date:** Day 4 was 17 December 2026; remaining checkpoints run through Day 10 (23 December 2026).

## 1. Objective

Deliver a complete, reproducible and defensible software product — not a prototype — while maintaining a genuine, incremental Git history and the ability to explain every part of the code during the live defence.

The product must satisfy the full Topic 6 workflow:

- four roles with data isolation;
- evaluation category and scoring-rule configuration;
- student bonus applications with attachments;
- class-representative first-tier review;
- advisor second-tier review with final points and batch actions;
- base-score and deduction management;
- automatic score calculation, class ranking and major ranking;
- Excel export;
- a live-demo-ready user interface.

## 2. Starting point and constraints

| Constraint | Impact on plan |
|---|---|
| The project topic was selected late (Day 4) | The Day 2 design-review artefacts could not be submitted on the original schedule; they are produced as a complete package in this repository and used before implementation. |
| Six course days remain | The implementation is built in vertical slices, prioritising the core workflow and rubric items first. |
| Multi-day Git history is graded | Work is split into feature-sized commits on separate working days; commit timestamps are never backdated. |
| AI tools are allowed but must be logged | An AI Usage Log is maintained and every AI-assisted change is verified by tests, API calls or browser checks. |
| Live defence is 30% of the grade | Daily practice explaining the code and preparing the defence checklist is part of the plan. |

## 3. Milestones and remaining schedule

| Day | Date | Course checkpoint | Planned / completed work |
|---|---|---|---|
| Day 4 | 17 Dec 2026 | Design Review (earlier schedule) | Requirements, ER model, workflow design, UI design, environment setup and repository initialization were started in the first working session. |
| Day 5 | 18 Dec 2026 | Mid-Term MVP & Git Check | Complete working core workflow, role-based UI, seed data, README + SQL, integration tests and first documentation pass. |
| Day 6 | 19 Dec 2026 | Mid-Term Change Request | Receive the instructor's 1–2 requirement changes; implement them across database, backend and frontend without breaking existing features; add tests and update SQL. |
| Day 7 | 20 Dec 2026 | — | Hardening and clarification work after the change request; improve empty/error states, documentation and any gaps found in the change-request review. |
| Day 8 | 21 Dec 2026 | Peer Testing (Bug Bash) | Test a classmate's system 1-on-1 and file at least 3–5 reproducible issues with screenshots on Git Issues. Continue light polish and prepare the report structure. |
| Day 9 | 22 Dec 2026 | Issue fixes | Fix and close all peer-testing issues for this system; capture before/after evidence; finalise the report, diagrams, test cases and AI Usage Log. |
| Day 10 | 23 Dec 2026 | Final Defence | 3–5 minute live demo of end-to-end workflows and edge cases; 2–3 minute code walkthrough and Q&A; rehearse one small live code adjustment. |

## 4. Definition of done for the Day 5 MVP

- [x] `database/init.sql` initialises a clean MySQL database.
- [x] Spring Boot backend starts against MySQL and seeds sample data.
- [x] Admin can maintain majors, classes, users and categories.
- [x] Student can submit, view and track bonus applications with attachments.
- [x] Class representative can complete first-tier approve, reject and return decisions.
- [x] Advisor can complete second-tier decisions, including final-point entry.
- [x] Advisor/admin can enter base scores and deductions.
- [x] Scores and rankings update correctly from approved applications.
- [x] Vue frontend exposes role-specific navigation and the core pages.
- [x] Backend integration tests pass.
- [x] README lists environment requirements, setup steps, SQL and sample accounts.
- [x] Git history contains incremental feature commits.
- [x] AI Usage Log exists and is being updated.

## 5. Git and commit plan

### Commit discipline

- Use `main`; make small commits by feature or concern.
- Commit messages use a clear prefix: `feat:`, `fix:`, `test:`, `docs:`, `chore:`.
- Each commit should leave the project in a buildable state.
- Do not backdate commits and do not use a single final-day bulk commit.
- Push at least once per working day.

### Actual commits at the time of writing

| Commit | Summary |
|---|---|
| `10b944c` | Initialize Spring Boot backend project structure |
| `bd9c035` | Implement evaluation workflow backend with RBAC and demo data |
| `0e725c7` | Add role-based Vue frontend and UI smoke scripts |
| `756f183` | Add MySQL init script and integration tests |
| *(documentation commits follow this file)* | Requirements, design, plan, test cases, AI Usage Log, report and slides |

### Remaining commit groups

| Day | Planned commits |
|---|---|
| Day 6 | `feat: implement Day 6 change request (database/backend/frontend)` and companion tests/docs |
| Day 7 | `docs: ...`, `fix: ...`, `test: ...` for hardening |
| Day 8 | `docs: add peer-testing issue log and evidence` and fixes to the peer's issues |
| Day 9 | `fix: close peer-testing issues`, `docs: finalize project report`, `docs: prepare defence slides` |
| Day 10 | Any final rehearsal corrections; tag release if useful |

## 6. Personal development plan

### Technical skills to strengthen

| Skill | Practice in this project |
|---|---|
| Spring Security with JWT and method security | Stateless filter chain, BCrypt, `@PreAuthorize`, role and scope checks |
| Transaction and concurrency design | Row locks, `@Version`, duplicate-submission blocking, all-or-nothing batch review |
| Relational modelling | Normalised engine, organisation and evaluation schema, join table and audit history |
| Spring Data JPA | Entity graphs, batch queries, derived queries and repository boundaries |
| Vue 3 and Element Plus | Router guards, composition API, dialogs, file uploads, charts, responsive layout |
| Apache POI | Formatted class and individual Excel workbooks |
| Testing | H2 integration tests, API smoke checks, Playwright browser smoke and end-to-end tests |
| Database operations | MySQL portable setup, schema initialisation, reset and seed verification |

### Engineering habits

- Requirements and state transitions are documented before they become code.
- New behaviour is tested through the API or a browser flow, not just compiled.
- UI changes are inspected in a real browser and screenshots are kept as evidence.
- Errors are handled consistently and security checks exist at both controller and service layers.
- AI assistance is recorded honestly, including AI mistakes and how they were caught.

### Code-mastery plan

1. Re-read each backend layer with the design document open.
2. Be able to explain, without notes:
   - the JWT flow and what is stored in the browser;
   - why a class representative cannot review another class;
   - why a returned application resets first-tier and second-tier fields;
   - how duplicate submissions and duplicate reviews are prevented;
   - how total score and competition ranks are calculated;
   - how file uploads are validated and downloaded safely;
   - the all-or-nothing behaviour of batch review.
3. Run the UI end-to-end flow weekly until the Day 10 rehearsal.
4. Practise the three live edge cases likely to be requested:
   - unauthorised cross-class review;
   - duplicate application title;
   - a `.png` file with invalid content.
5. Practise one small live code change on a branch (for example, changing a validation limit).

## 7. Peer-testing plan (Day 8)

- Pair with a classmate before the session and exchange repository URLs and running instructions.
- File **3–5** issues on the classmate's Git Issues, each containing:
  - short title;
  - environment and preconditions;
  - exact steps to reproduce;
  - expected result;
  - actual result;
  - screenshot or attachment;
  - severity and reproducible?
- Use a standard bug-report format to avoid ambiguity.
- Record the issue URLs and status in `docs/peer-testing-log.md` (created after the session).
- After issues are filed against this system, fix them on Day 9 and reference each issue number in the commit message.

## 8. Change-request plan (Day 6)

The instructor's change is not yet known. The following extension points are already in place:

- database schema is centralised and maintained separately;
- DTOs separate API contracts from entities;
- frontend pages consume the API through a small axios wrapper;
- scoring and state transitions live in services rather than controllers;
- categories and rules are database-driven;
- init SQL and a deterministic seeder allow quick schema changes.

When the change is announced:

1. Write it down verbatim and restate the affected workflows.
2. Identify database, backend, frontend and test impacts.
3. Update `database/init.sql`, entities/repositories/services/controllers/DTOs, Vue API calls and screens.
4. Add or update test cases and run the full backend and browser suites.
5. Commit in small units on Day 6 and document how the change was verified.
6. Do not mark this section complete until the change is fully implemented and pushed.

## 9. Risk register

| Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|
| Change request introduces new domain rules | High | High | Keep services and schema centralised; start change work immediately; add tests before UI polish |
| Peer-testing partner unavailable | Medium | Medium | Arrange the pairing early; use Git Issues asynchronously if the live session is limited |
| Lab machine has no MySQL/Node | Medium | Medium | README + SQL, portable tooling, Maven wrapper and H2 test profile |
| Defence questions expose shallow understanding | Medium | High | Daily code walkthrough, preparation notes and live rehearsal |
| Last-minute merge or bulk commit | Low | High | Daily pushes, small commits and documented commit plan |
| AI-generated code not understood | Medium | High | Read and verify every module; log specific issues; practice explaining code without notes |
| UI regression after change request | Medium | Medium | Browser smoke script and end-to-end test after every significant change |

## 10. Daily routine

1. Pull latest work.
2. Complete one vertical feature or fix.
3. Run backend tests.
4. Run browser smoke or a targeted API check.
5. Commit and push with a clear message.
6. Update the AI Usage Log and, when applicable, the detailed test cases or report draft.
7. Record blockers and the next day's first task.

## 11. Communication and instructor checkpoints

- On Day 6, share the change request with the development assistant immediately so the implementation can be planned.
- On Day 8, provide the classmate's repository/topic and run the peer-testing session.
- Before Day 10, rehearse the exact demonstration path in `README.md` on a clean database.
- Ask for help early if environment setup fails; do not wait until the final day.
