# Test Cases

## 1. Test environment

| Item | Value |
|---|---|
| Backend | Spring Boot 4.0.10, Java 17, MySQL 8.4.9 |
| Test database | H2 2.4.240 in MySQL compatibility mode |
| Frontend | Vue 3.5, Vite 8, Element Plus 2.14 |
| Browsers | Microsoft Edge (Playwright Core headless checks) |
| API base URL | `http://127.0.0.1:8080` |
| Frontend base URL | `http://127.0.0.1:5173` |
| Demo password | `Password@123` for all seeded accounts |

## 2. Automated backend tests

Command: `./mvnw test`

Result on 18 December 2026: **9 tests run, 0 failures, 0 errors, 0 skipped.**

| ID | Test method | Scenario | Expected | Status |
|---|---|---|---|---|
| BE-01 | `contextLoads` | Spring context loads with H2 test profile | Application context starts | Pass |
| BE-02 | `loginReturnsTokenAndRejectsWrongPassword` | Correct login and wrong-password login | 200 with token and profile; 401 for wrong password | Pass |
| BE-03 | `scoreIsBasePlusApprovedBonusMinusDeductions` | Base 80 + approved 5 − deductions 2 | Total 83.00; class rank returned | Pass |
| BE-04 | `rankingUsesCompetitionRanksForEqualTotals` | Two students at 80 and one at 70 | Ranks 1, 1, 3 | Pass |
| BE-05 | `roleScopeIsEnforcedOnScoresAndAdministration` | Student/advisor attempts on blocked resources | 403 for forbidden calls; 200 for admin | Pass |
| BE-06 | `firstAndSecondTierReviewWorkflowWithEdgeCases` | Out-of-scope rep, missing comment, valid approvals, duplicate decision | 403 / 400 / 200 / 409 as appropriate; student score reflects final points | Pass |
| BE-07 | `advisorBatchApprovalUsesRequestedPoints` | Two pending-second applications batch approved | Both approved; final points equal requested points | Pass |
| BE-08 | `attachmentContentMustMatchItsExtension` | `.png` file containing non-image text | 400 Bad Request | Pass |
| BE-09 | `adminCanUpdateBaseScoreForAssignedClass` | Advisor updates own-class base score; other-class advisor tries | 200 for assigned class; 403 for other class | Pass |

### Additional API checks performed manually

| Check | Result |
|---|---|
| Admin login and `/api/auth/me` | Pass |
| Admin list of classes and majors | Pass |
| Admin `/api/stats/overview` | Pass |
| Student `/api/applications/my` and `/api/scores/my` | Pass |
| Class representative `/api/reviews/first?status=PENDING_FIRST` | Pass |
| Advisor `/api/reviews/second?status=PENDING_SECOND` | Pass |
| Student cannot call `/api/admin/users`, `/api/rankings/class/{id}` or another student's score | Pass (403) |
| Class representative cannot open another class's application | Pass (403) |
| Advisor cannot open an application from an unassigned class | Pass (403) |
| Attachment download with ownership check | Pass |
| Class ranking `.xlsx` export and individual report `.xlsx` export | Pass; workbooks opened and parsed with openpyxl |
| Clean `database/init.sql` setup followed by first startup and seeding | Pass |

## 3. Browser smoke and end-to-end checks

Commands (both servers running and Edge installed):

```bash
cd frontend
npm run test:ui
npm run test:e2e
```

Result on 18 December 2026: both scripts completed with **no browser console errors**.

| ID | Scenario | Expected | Result |
|---|---|---|---|
| UI-01 | Admin signs in and views dashboard | Dashboard cards and charts load | Pass |
| UI-02 | Admin opens user accounts | 18 seeded accounts listed | Pass |
| UI-03 | Admin opens evaluation rules | Six seeded categories listed | Pass |
| UI-04 | Admin opens score management and a student detail dialog | Scores, deductions and approved bonus items display | Pass |
| UI-05 | Admin opens class rankings | Class ranking rows display with all score columns | Pass |
| UI-06 | Advisor signs in and opens second-tier queue | Zero or more pending applications in assigned classes display | Pass |
| UI-07 | Class representative opens first-tier queue and review dialog | Pending application, attachment, history and decision form display | Pass |
| UI-08 | Student signs in, opens applications and new-application dialog | Current applications and form display | Pass |
| UI-09 | Student opens personal evaluation | Score equation, rank and bonus/deduction tables display | Pass |
| UI-10 | End-to-end: student creates application with a real PNG upload; class rep approves; advisor approves; student sees approved | Application moves through both review tiers and ends approved | Pass |
| UI-11 | Student edits the seeded returned application, adds a valid attachment and resubmits | Status returns to `PENDING_FIRST`; new attachment is accepted | Pass |

## 4. Manual and acceptance test cases

These cases cover workflows not all of which are exercised by the committed scripts. They are the planned manual regression list for Day 9 before submission.

| ID | Module | Steps | Expected | Status |
|---|---|---|---|---|
| TC-01 | Auth | Add a disabled user as admin; try to sign in | Sign-in rejected with 401 | Pending manual |
| TC-02 | Auth | Change own password with correct and incorrect current password | Correct current password succeeds; incorrect returns 400 | Pending manual |
| TC-03 | Admin users | Create a student with a duplicate username | 409 Conflict | Covered by constraint / pending manual UI check |
| TC-04 | Admin users | Try to create a second active class representative for the same class | 409 Conflict | Pending manual |
| TC-05 | Admin users | Try to disable the signed-in administrator | 400/409 guard message | Pending manual |
| TC-06 | Admin majors | Delete a major that has classes | 409 with clear message | Pending manual |
| TC-07 | Admin classes | Delete a class with students | 409 with clear message | Pending manual |
| TC-08 | Admin rules | Change a category type after applications reference it | 409 Conflict | Pending manual |
| TC-09 | Student applications | Submit with no attachment | 400 with clear validation message | Pending manual |
| TC-10 | Student applications | Submit a `.pdf` that is not a PDF | 400 with signature mismatch message | Pending manual |
| TC-11 | Student applications | Submit duplicate title in the same category | 409 Conflict | Pending manual |
| TC-12 | Student applications | Open a returned application, add a file, resubmit | Status returns to `PENDING_FIRST`; history shows resubmission | Pass (browser flow) |
| TC-13 | First-tier | Reject without a comment | 400; status unchanged | Automated API case |
| TC-14 | First-tier | Return with a comment | Status `RETURNED`; student can edit | Automated API case / pending manual |
| TC-15 | Second-tier | Approve with final points above category maximum | 400; status unchanged | Pending manual |
| TC-16 | Second-tier | Select multiple pending-second applications and batch approve | All selected approved; each final equals requested | Automated API case |
| TC-17 | Second-tier | Batch reject or return with an empty comment | Validation error; no changes | Pending manual |
| TC-18 | Scores | Enter base score 100 and then 100.01 | 100 accepted; 100.01 rejected | Pending manual |
| TC-19 | Scores | Add/update/delete a deduction | Total and category list update accordingly | Pending manual |
| TC-20 | Rankings | Switch between class and major scopes | Rankings recalculate for selected population | Pending manual |
| TC-21 | Rankings | Create two students with the same total | Both receive the same rank; next rank skips | Automated API case |
| TC-22 | Exports | Download class sheet and individual report | Valid `.xlsx` files open with expected sheets and values | Pass via API and openpyxl |
| TC-23 | Attachments | Download an attachment as owner, class rep, advisor and admin | All authorised roles succeed | Smoke-tested for class rep |
| TC-24 | Attachments | Try to download an application attachment after signing in as an unrelated student | 403 Forbidden | Pending manual |
| TC-25 | Security | Call a restricted API without a token | 401 | Pending manual |
| TC-26 | Security | Call `/api/admin/users` as a student | 403 | Automated API case |
| TC-27 | UI | Check narrow window layout for tables and dialogs | No overlapping columns; actions reachable | Pending manual |

## 5. Test data

All test data is seeded automatically. The demo dataset contains 18 accounts, 6 categories, 12 base scores, 4 deduction records and 16 bonus applications across the five statuses.

Sample supporting file: [`sample-data/supporting-document.png`](../sample-data/supporting-document.png).

Expected seeded totals for a quick sanity check:

| Student | Base | Approved bonus | Deductions | Total |
|---|---:|---:|---:|---:|
| `student1` | 88.50 | 8.00 | 0.00 | 96.50 |
| `student2` | 84.00 | 3.00 | 0.00 | 87.00 |
| `student5` | 86.00 | 10.00 | 1.50 | 94.50 |
| `student7` | 90.00 | 0.00 | 5.00 | 85.00 |
| `student9` | 89.00 | 4.00 | 0.00 | 93.00 |
| `student11` | 92.50 | 4.00 | 0.00 | 96.50 |
| `student12` | 80.00 | 0.00 | 3.00 | 77.00 |

Class 1 (`CS 2023 Class 1`) ranking at seed time: `student1` 96.50, `student3` 88.50, `student2` 87.00, `student4` 82.50.

## 6. Defect history

The AI-assisted implementation defects and their fixes are recorded in [ai-usage-log.md](ai-usage-log.md). Peer-testing issues filed against this repository on Day 8 will be tracked on GitHub Issues and referenced in the final report.
