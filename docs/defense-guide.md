# Live Defence Guide

This guide is for the student's individual Day 10 defence: a 5–8 minute live defence consisting of a 3–5 minute demo and a 2–3 minute code walkthrough/Q&A.

The marks for this section depend on being able to explain the code, not on reading from this file. Use this guide to rehearse and to check gaps in understanding.

## 1. Suggested demo script (about 5 minutes)

| Time | Action | What to say |
|---|---|---|
| 0:00–0:30 | Open `http://127.0.0.1:5173` and show the login page. | “CampusEval supports four roles: student, class representative, advisor and administrator. Every protected API call uses a JWT, and every service method checks the user's data scope.” |
| 0:30–1:20 | Sign in as `student1`. Show the dashboard, My applications and My evaluation. | “The student sees only their own applications. The evaluation is itemised: base score plus approved bonus minus deductions, with class and major rank.” |
| 1:20–2:00 | Open a returned application (`student3` has a seeded returned example) and point out the comment, attachments and edit/resubmit button. | “A returned application can be edited by its owner. Resubmitting moves it back to first-tier review and clears the current review fields while preserving history.” |
| 2:00–2:45 | Sign in as `rep1`. Open First-tier review and review a pending application. | “The class representative sees only their own class. Reject and return require a comment. The approve/reject/return decision is stored in review history.” |
| 2:45–3:45 | Sign in as `advisor1`. Open Second-tier review, confirm final points, and demonstrate batch selection. | “The advisor can adjust the final points, subject to the category maximum. Batch approve uses the requested points; the whole batch is validated before anything changes.” |
| 3:45–4:30 | Sign in as `admin`. Open Score management, change a base score or add a deduction, then open Rankings and export the class sheet. | “Totals update immediately. Rankings use competition ranking: equal totals share a rank. The export is generated server-side with Apache POI after an authorisation check.” |
| 4:30–5:00 | Show an edge case: try a cross-class review or open another student's application directly, or upload a fake `.png`. | “The backend rejects it; hiding UI buttons alone is not the security control.” |

### Demo credentials

All seeded accounts: password `Password@123`.

Useful accounts:

- `admin`
- `advisor1` (CS 2023 Class 1 and Class 2)
- `advisor2` (BA 2023 Class 1)
- `rep1` (CS 2023 Class 1)
- `student1` (CS 2023 Class 1)
- `student3` (has a returned application)
- `student9` (BA 2023 Class 1)

A sample attachment for a manual submission is at `sample-data/supporting-document.png`.

## 2. Live edge cases to rehearse

| Edge case | How to show it | Expected response |
|---|---|---|
| Unauthorised cross-class review | Use `rep1`'s token against an application from another class, or try the same action via a copied API request | `403 Forbidden` |
| Duplicate submission | Submit the same title in the same category for the same student | `409 Conflict` |
| Missing/invalid attachment | Submit with an empty or spoofed `.png` | `400 Bad Request` |
| Missing review comment | Choose Reject or Return without text | `400 Bad Request` |
| Duplicate review decision | Review an application that has already left the pending state | `409 Conflict` |
| Second-tier points over maximum | Enter a value greater than the category maximum | `400 Bad Request` |
| Student sees another student's score | Request another student's score endpoint with a student token | `403 Forbidden` |
| Unauthenticated restricted endpoint | Call an API without an `Authorization` header | `401 Unauthorized` |

## 3. Code walkthrough map

The instructor may open any file. Be ready to explain these paths.

| Topic | Files to know |
|---|---|
| Security filter chain and CORS | `config/SecurityConfig.java` |
| JWT generation and parsing | `security/JwtService.java`, `security/JwtAuthenticationFilter.java` |
| Login and password checks | `service/AuthService.java`, `controller/AuthController.java` |
| Role-based resource rules | `service/AccessScopeService.java` |
| Current authenticated user | `service/CurrentUserService.java` |
| Application create/resubmit | `service/ApplicationService.java`, `controller/ApplicationController.java` |
| First/second-tier decisions | `service/ReviewService.java`, `controller/ReviewController.java` |
| Score and ranking calculation | `service/ScoreService.java` |
| Excel exports | `service/ExportService.java` |
| File storage validation | `service/FileStorageService.java`, `service/AttachmentService.java` |
| Schema | `database/init.sql`, entity classes under `entity/` |
| Automated tests | `src/test/java/.../EvaluationWorkflowIntegrationTest.java` |
| UI role guards | `frontend/src/router/index.js` |
| JWT handling in the browser | `frontend/src/api/http.js`, `frontend/src/stores/auth.js` |
| Review UI and batch UI | `frontend/src/pages/ReviewQueue.vue` |
| Student application form and UI | `frontend/src/pages/StudentApplications.vue` |

### Three explanations that must be fluent

1. **Why role checks exist in two layers.**  
   `@PreAuthorize` is a controller-level role gate. `AccessScopeService` checks the specific student, class or application. The service check is essential because a controller role gate cannot know whether this particular class representative belongs to the student's class.

2. **How duplicate submissions and duplicate reviews are prevented.**  
   The application checks for an active application with the same title and category and locks the student row during create/resubmit. Review transitions lock the application row, check the current status, add the history row, and increment the `@Version` column. A second reviewer sees `409 Conflict`.

3. **How the total and ranking are calculated.**  
   Totals are base score plus final points of approved applications minus deductions. Ranking reads enabled students in the class or major, sorts by total descending and student number, and assigns the same competition rank to equal totals. See `ScoreService.compute()` and `ScoreService.rankStudents()`.

## 4. Likely Q&A

**Why JWT instead of server sessions?**  
For a separated Vue frontend and REST backend, JWT keeps the API stateless. The browser stores the token and sends it in the Authorization header. The JWT filter reloads the user and checks `enabled` on every request.

**Why both `@PreAuthorize` and service checks?**  
`@PreAuthorize` answers “does this role have access to this endpoint?”. The service check answers “is this particular record within this user's class or ownership scope?”. Both are necessary.

**How does the advisor know which classes they can access?**  
The `advisor_classes` join table maps users to classes. `AccessScopeService.isAdvisorFor()` checks the student's class against that set.

**Why are class representatives not evaluated students?**  
Topic 6 defines four distinct roles, and the project uses one role per account to keep the review workflow explicit. A class representative reviewing their own application would create a conflict of interest. Dual-role accounts would require additional conflict-of-interest rules.

**Why is major ranking admin-only?**  
A major ranking contains students from classes that an individual advisor may not be assigned to. Keeping it admin-only preserves the advisor's class scope. Students can still see their own major rank privately.

**What happens if a review is submitted twice?**  
The second transaction sees a different status (or a version conflict), and the service returns 409. The response is consistent and no history entry is added twice.

**What happens when a category is deactivated?**  
It disappears from new application/deduction selectors. Existing applications remain readable and reviewable. The category type cannot be changed while records reference it.

**Why use `@Version` and pessimistic locks?**  
The lock serialises the state transition at the database row; `@Version` adds a second guard against stale entity updates. The UI receives a 409 on stale writes rather than silently overwriting another decision.

**How are uploads protected?**  
Extension allow-list, magic-byte check, 5 MB per file, maximum three files, random stored names, path traversal protection, and an ownership/scope check before download.

**What is the database schema?**  
Ten tables: majors, school_classes, users, advisor_classes, evaluation_categories, bonus_applications, application_attachments, review_history, base_scores and deduction_records. The ER diagram is in `docs/diagrams/er-diagram.png`.

**Why are totals allowed to be negative if deductions exceed base + bonus?**  
The specified formula is literal, and the project does not silently clamp values. A negative total would be visible and explainable in the itemised breakdown.

**What did AI do, and what did you verify?**  
Refer to `docs/ai-usage-log.md`. Be specific about at least two AI-introduced bugs and the tests or browser checks that caught them.

## 5. Live micro-modification exercises

The defence may include a small code edit without AI. Practise these on a branch.

### A. Change the maximum base score from 100 to 105

Files:
- `src/main/java/com/campus/evaluation/dto/BaseScoreRequest.java`
- `src/main/java/com/campus/evaluation/service/ScoreService.java`
- `frontend/src/pages/ScoreManagement.vue`
- update the corresponding test expectation and docs.

### B. Allow four attachments instead of three

Files:
- `src/main/resources/application.yml` (`app.upload.max-files`)
- `frontend/src/pages/StudentApplications.vue` (maximum count check and tip text)

### C. Change the score formula to give approved points a different display/order

Practice locating the logic in `ScoreService.compute()` before changing any code.

### D. Make a rejected application editable by the student

Would require changes in `ApplicationService.resubmit()`, `ReviewService.firstReview()`, the Vue status rules, tests and the requirements document. Being able to list these impact points is as important as the edit.

### E. Add a new category as admin

No code is required. Use Evaluation rules → Add category. This demonstrates the data-driven rule configuration.

## 6. Pre-defence checklist

- [ ] Reset the database to a clean seeded state for a predictable demo.
- [ ] Confirm MySQL, backend and frontend are running.
- [ ] Sign in as each of the four roles once.
- [ ] Run `./mvnw test` and confirm all tests pass.
- [ ] Open the sample attachment ready for upload.
- [ ] Have the review queue and student application pages ready in tabs (or browser profiles).
- [ ] Read `docs/ai-usage-log.md` and be ready to describe two bugs and fixes.
- [ ] Rehearse the 5-minute demo with a timer.
- [ ] Rehearse one live code edit and revert it on a branch.
- [ ] Keep the README and this guide open for credentials and file paths.

## 7. Things that must still be updated before submission

The following items are intentionally deferred until the instructor announces them or the peer-testing session happens:

- the Day 6 change request implementation and verification evidence;
- the Day 8 peer-testing issue log and links;
- the Day 9 fixes and evidence;
- final report and presentation slides;
- final AI Usage Log review and addition of the change-request and peer-testing sections.

Do not claim these are complete before the evidence exists.
