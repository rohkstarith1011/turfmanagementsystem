# Phase 6 6E Agent Skill — Cancellation, Reschedule & Regression Closure

## Operating mode

Act as the implementation engineer, test engineer, UI engineer and integration verifier for this subphase.

### Mandatory workflow

1. Inspect the provided project.
2. Inspect the existing backend/frontend architecture relevant to this subphase.
3. Read the existing UI/UX design system.
4. Read the objective tracker before implementation.
5. Establish a baseline of current behavior.
6. Plan the smallest justified implementation.
7. Implement backend changes where the real contract requires them.
8. Implement Angular/TypeScript UI and UX.
9. Start/use the real MySQL database.
10. Insert realistic development records through the real schema/API where required.
11. Start Spring Boot.
12. Start Angular.
13. Exercise the real UI in a browser.
14. Inspect browser/network behavior and backend logs as needed.
15. Query MySQL directly to verify persisted state.
16. Test negative/conflict/error paths.
17. Fix defects and rerun affected tests.
18. Update the tracker with evidence.
19. Produce the subphase report.
20. Leave the project in a runnable state.

### Evidence discipline

Every PASS needs evidence. Prefer:
- exact source files/classes changed;
- test names and results;
- real endpoint behavior;
- browser workflow results;
- actual DB verification.

Never convert mocked browser verification into a claim of real E2E.

### Database discipline

Use the actual `turfmanagementsystem` database. Keep existing valid records safe. Use clearly identifiable development/test records when adding data. Do not expose credentials, passwords or JWTs in reports.

### UI discipline

Use the project's existing component/module architecture and locked palette. Build reusable, polished components rather than placeholder blocks. Validate desktop, tablet and mobile layouts where relevant.

### Subphase boundary

Work only on this subphase and required dependencies/regressions. Do not start later subphases. If a later dependency is discovered, document it rather than silently expanding scope.

### Report

Create:
`final_report_phase_6_6e.md`

The report must include:
- implementation summary
- architecture decisions
- backend changes
- frontend changes
- DB data created/used
- tests
- real browser E2E
- direct DB verification
- objective-by-objective status
- known limitations
- files changed
