# Day 5 Check — What to Show the Instructor

**Purpose:** a short progress conversation before the Day 5 MVP / Git checkpoint.  
**Running app:** http://127.0.0.1:5173  
**Repository:** https://github.com/jannatnaimsnigdha-pixel/student-evaluation-system

## 30-second answer

> “I selected Topic 6, the Student Comprehensive Evaluation and Conduct Credit Management System. I have a working full-stack baseline: Spring Boot, Vue 3 and MySQL. It has four roles with data isolation, student bonus applications with attachments, first-tier and second-tier review, optional final points, base scores and deductions, automatic totals, class and major rankings, and Excel exports. The MySQL schema, demo accounts, README, tests and design documents are in the repository. I am now waiting for the Day 6 change request and will use the remaining days for peer testing, fixes, the final report and the defence.”

## Show in this order (about 4–5 minutes)

1. **Open the GitHub repository** and show the commit history.
   - Multiple meaningful feature commits are already pushed.
   - Open the repository directly: https://github.com/jannatnaimsnigdha-pixel/student-evaluation-system
   - If GitHub's "My contributions" search shows 0 repositories, use **My repositories** in the left sidebar or the direct URL above. Contribution search can lag for a brand-new repository.
   - Do not claim a long multi-day history yet: the implementation was completed after midnight on 18 December. Say honestly that the project started on Day 4 and the remaining daily commits will follow on Days 6–10.
2. **Open the README and `database/init.sql`.**
   - Show prerequisites, setup steps, sample accounts and the database script.
3. **Log in as `student1`** (password `Password@123`).
   - Show the student dashboard, **My applications** and **My evaluation**.
   - One sentence: “The student sees only their own records; the evaluation shows base + approved bonus − deductions and the class/major rank.”
4. **Log in as `rep1`**.
   - Open **First-tier review**, open a pending application and show the attachment, history and decision form.
   - Do **not** have to submit a decision unless the instructor asks; if asked, approve it with a short comment.
5. **Log in as `advisor1`**.
   - Open **Second-tier review**. Show that this role can confirm final points and select rows for batch action.
6. **Log in as `admin`**.
   - Open **Score management**, then **Rankings** and click **Export class sheet**.
   - One sentence: “Totals recalculate from the same business rules, and the Excel file is generated securely on the server.”
7. **Show the evidence files** in the repository:
   - `docs/requirements.md`
   - `docs/design.md`
   - `docs/diagrams/` (ER, state workflow, score workflow, architecture)
   - `docs/screenshots/`
   - `docs/test-cases.md`
   - `docs/ai-usage-log.md`
8. If the instructor has time, run the backend tests:
   - `mvnw.cmd test` — currently 9 passing tests.

## Best page to have open for switching accounts

Keep two browser profiles/windows open: one normal window and one InPrivate/Incognito window. Log one into `student1` and the other into the next role. Alternatively, use the sign-out menu on the top-right.

## Useful quick facts

| Fact | Value |
|---|---|
| Demo accounts | 18 (4 role types) |
| Seeded applications | 16, across all five statuses |
| Database tables | 10 |
| Backend integration tests | 9 passing |
| Browser smoke/e2e flows | Passed, no console errors |
| Seeded classes | CS 2023 Class 1, CS 2023 Class 2, BA 2023 Class 1 |

## If asked “what is not done yet?”

Say clearly:

- **Day 6 change request:** not received yet; the architecture is ready for DB + backend + frontend changes.
- **Day 8 peer testing:** pairing and GitHub issues are still ahead.
- **Final report/slides:** a working draft report exists; the final report and slides will be completed after the change request and peer-testing fixes.
- **Live defence practice:** in progress; the 30% code-mastery mark depends on being able to explain the code live.

Do not claim that the change request, peer testing or final defence are complete.

## One important honesty point

The commit dates are real. Do not let anyone change or fake them. The project currently has a series of meaningful commits from this working session; multi-day history must come from continuing work on the remaining actual days. This is the same rule recorded in the AI Usage Log.

## Before you walk into the check

- [ ] Double-click `start-local-dev.cmd` in the project workspace (or confirm the app is already open).
- [ ] Confirm http://127.0.0.1:5173 loads.
- [ ] Log in as `student1` once to verify the database is seeded.
- [ ] Have the GitHub repository open in a second tab.
- [ ] Have `sample-data/supporting-document.png` ready in case you want to create an application live.
- [ ] Read the 30-second answer above aloud once.
