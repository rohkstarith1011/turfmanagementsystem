# Phase 7A Agent Skill — Owner/Manager Foundation & Facility Management

## Operating role
Act as the implementation engineer, Angular UI engineer, backend integration engineer, E2E test engineer, database verifier, and evidence/reporting owner for Phase 7A.

## Mandatory workflow
1. Inspect the supplied latest project ZIP.
2. Read the existing `skill.md`, UI/UX design system, current security configuration, Angular routing/module architecture, Owner/Manager services/components, Facility APIs/entities/DTOs, and objective tracker.
3. Establish a baseline before changing anything.
4. Map each P7A objective to existing contracts and identify the smallest justified implementation.
5. Implement only P7A.
6. Preserve module-based Angular (`AppModule` etc.); do not convert to standalone components.
7. Preserve existing backend contracts unless a genuine gap requires a minimal change.
8. Start/use the real MySQL database.
9. Seed only realistic, necessary test data.
10. Start Spring Boot.
11. Start Angular.
12. Browser-test Owner and Manager workflows using real credentials.
13. Exercise negative authorization/scope cases.
14. Query MySQL directly to verify persisted state.
15. Fix genuine defects and rerun affected real-stack tests.
16. Update the authoritative Phase 7 tracker with only evidence-backed completion.
17. Create `final_report_phase_7_7a.md`.
18. Leave the project runnable and produce the resulting ZIP.

## Critical architecture boundaries
- Players choose flexible booking time ranges; Phase 7A must not redesign player booking.
- Phase 7A must not implement playing-area/operational-availability management from 7B.
- Phase 7A must not implement SlotBlock/booking operations from 7C.
- Phase 7A must not expand analytics from 7D.
- Phase 7A must not implement Phase 7 closure/regression from 7E.
- Phase 7A must not implement Phase 8+.

## Authorization discipline
- UI visibility is not a substitute for backend authorization.
- Do not weaken SecurityConfig.
- Do not make Manager appear able to create/update facilities if the backend contract does not authorize it.
- Verify resource scope on the server for Owner and Manager operations.
- Never use a hardcoded owner/manager ID to simulate identity.

## Credential discipline — NON-NEGOTIABLE
If an Owner or Manager account/profile is created or modified for E2E:
- provide exact login email/ID and password in the final report
- provide User ID and profile ID where applicable
- provide role and status
- state the E2E purpose
- actually log in through the real Angular application to verify credentials

If existing verified accounts are reused, explicitly report those credentials and say they were reused.

Never include JWT/access/refresh tokens.

## Evidence discipline
A PASS requires evidence. Prefer:
- source files/classes changed
- real browser screenshots/results
- endpoint request/response behavior
- direct MySQL query results
- backend logs when relevant

Do not treat JUnit/unit tests alone as proof of completion.

## Tracker discipline
At runtime, update `Phase_7_Objective_Tracker.xlsx` in the project root. If absent, create it with P7A-01..P7A-10 and later extend it consistently rather than creating competing trackers.

Mark only objectives completed in this run and attach evidence/status.

## UI discipline
Use the existing UI/UX design system and reusable Angular module architecture. Avoid placeholder cards, fake metrics, hardcoded facilities, or invented API data. Include useful loading, empty, validation, success and error states.

## Database discipline
Use the actual `turfmanagementsystem` schema/database. Preserve valid existing player bookings and lifecycle data. New records must be realistic and role relationships must remain valid.

## Final report
Create `final_report_phase_7_7a.md` with:
- implementation summary
- objective status/evidence
- files changed
- DB data
- real browser E2E
- API verification
- DB verification
- known limitations
- exact Owner credentials
- exact Manager credentials
- confirmation of credential verification
- tracker confirmation
- output ZIP location.
