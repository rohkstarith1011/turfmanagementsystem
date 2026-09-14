# Phase 6 6E — Cancellation, Reschedule & Regression Closure
## Requirements

This package is the authoritative execution specification for Phase 6 6E of the Turf Management System.


## Non-negotiable execution rules

1. This is real development against the provided project. Inspect the existing code before changing it.
2. Use the existing Spring Boot backend, Angular/TypeScript frontend, and real MySQL `turfmanagementsystem` database.
3. The agent is responsible for running the application, creating realistic DB data where needed, testing it, and fixing defects discovered during testing.
4. Do not create mock HTTP servers, fake APIs, browser response interception, hardcoded business datasets, fake booking/payment responses, or in-memory substitutes for MySQL.
5. Unit tests with mocks are allowed, but they are not real E2E evidence. Real E2E must be Angular → Spring Boot → MySQL.
6. The agent may insert realistic development/demo records into the actual DB when necessary. Never drop or reset the database destructively. Do not delete existing confirmed business records just to make tests pass. Prefer isolated test records.
7. Inspect existing entities, repositories, services, controllers, DTOs, validation, security, database relationships, and UI/UX before altering contracts.
8. Preserve the existing backend architecture and business rules wherever possible. Make the minimum justified changes needed for the phase.
9. Use the locked UI/UX design system already present in the project. Keep its palette and professional sporty visual language consistent through Phases 6–12. Do not clone Playo.
10. Do not add fields/tables merely for presentation convenience when existing authoritative backend data already supports the requirement.
11. Do not hardcode IDs, prices, facility names, sports, availability, booking statuses, or confirmation states into the frontend.
12. Backend is authoritative for authorization, availability, validation, pricing, lifecycle state, and persistence.
13. Record evidence for every completed objective. If an objective cannot be proven, mark it PARTIAL, FAIL, or NOT VERIFIED instead of overclaiming.
14. Keep unrelated file changes out of the implementation.
15. At the end, produce the required report and updated tracker in the project.



## Subphase-specific mission

Complete cancellation and rescheduling, then perform full Phase 6 regression and closure.

Cancellation must use real backend eligibility/policy/state.

Rescheduling must use the same flexible time-range philosophy established in 6B where the backend lifecycle supports it. The player should select a valid destination date/time range from real availability rather than being forced into an invented fixed-slot UI.

Validate conflicts, SlotBlocks, occupied periods, invalid ranges and partial-failure recovery.

Then perform regression across all Phase 6 workflows and produce a defensible Definition of Done.

Do not start Phase 7.


## Objective scope

- **P6-41 — Cancellation entry:** Player can initiate cancellation only for an eligible booking through the UI.
- **P6-42 — Cancellation policy display:** Any cancellation/refund information shown is sourced from the real backend contract and is not hardcoded.
- **P6-43 — Cancellation execution:** Player can cancel an eligible booking through the real API and see the authoritative resulting state.
- **P6-44 — Cancellation failure/idempotency:** Repeated/invalid cancellation attempts are handled safely without duplicate effects or false success.
- **P6-45 — Reschedule entry:** Player can initiate rescheduling where the existing backend lifecycle permits it.
- **P6-46 — Reschedule availability:** Reschedule destination slots are loaded from real availability and preserve facility/resource relationships.
- **P6-47 — Reschedule execution:** Player can reschedule through the real API and see the authoritative new booking/slot state.
- **P6-48 — Reschedule conflict/recovery:** Invalid, occupied, blocked or conflicting destinations are rejected visibly without partial false success.
- **P6-49 — Player E2E regression:** All completed Phase 6 player workflows pass focused regression, build and contract/security checks.
- **P6-50 — Phase 6 Definition of Done:** P6-01..P6-49 are defensibly PASS, evidence is recorded, cumulative tracker is correct, and Phase 7 is not started.

## Completion standard

Do the work, run the real application, exercise the real database, verify the UI in a real browser, fix issues found, and only then update the tracker.

The subphase is not considered complete merely because code compiles or unit tests pass.
