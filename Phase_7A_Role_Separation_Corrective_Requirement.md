# Phase 7A Corrective Requirement — Role Identity & Player Operation Separation

## 1. Purpose

Fix the role-separation defect discovered during manual Phase 7A acceptance testing.

Observed defect:
- Logging in as `demo.owner@turfmanagement.local` displays a **Player Profile** with a Player ID.
- The Owner account exposes player navigation such as Find Turfs, My Bookings, Teams, Coaches and player Profile.
- Owner/Manager accounts can reach player-facing booking/checkout/payment flows.
- The same defect must be checked for every application role: ADMIN, OWNER, MANAGER, COACH and PLAYER.

This is a targeted corrective run for Phase 7A. Do not restart Phase 7A and do not implement unrelated Phase 7B+ functionality.

## 2. Non-Negotiable Intended Behaviour

### 2.1 Role-specific identity/profile

When an authenticated user is operating as:

| Role | Profile UI must show | Profile identifier |
|---|---|---|
| PLAYER | Player Profile | Player ID |
| OWNER | Owner Profile / Turf Owner Profile | Turf Owner ID |
| MANAGER | Manager Profile / Turf Manager Profile | Turf Manager ID |
| COACH | Coach Profile | Coach ID |
| ADMIN | Admin Profile | Admin ID/profile identifier supported by the current domain |

The Profile navigation item must resolve to the correct role-specific profile. It must never display a Player Profile simply because a Player entity happens to exist for the same User ID.

For the standard Phase 7A demo accounts, Owner and Manager must NOT be Player users unless the existing application/domain explicitly and intentionally supports multi-role accounts. If the current demo accounts were accidentally seeded with PLAYER, correct the user-role/profile data rather than hiding the problem in Angular.

### 2.2 Player UI must be role-gated

PLAYER-only player-facing navigation/features must not be shown to OWNER, MANAGER, COACH or ADMIN unless that role is explicitly and intentionally supported for that exact operation.

At minimum, audit and correct:
- Find Turfs / player discovery
- player booking selection flow
- flexible player booking flow
- My Bookings as a player
- Teams/player team operations
- Coaches/player coaching discovery/registration
- player checkout/payment initiation
- player-only profile
- player-specific reviews/rating actions
- player AI/recommendation UI, if present

Do not simply hide menu items. Direct URL navigation must also be blocked by Angular route guards, and backend authorization/business rules must independently prevent unauthorized player actions.

### 2.3 Owner/Manager operational functionality must remain intact

Do NOT blindly remove OWNER/MANAGER access from all booking/payment endpoints.

Owners/Managers may legitimately need facility-scoped operational visibility/management. Preserve legitimate operational APIs and actions where the current business model requires them.

The correction must distinguish:
- PLAYER acting as a player/customer
from
- OWNER/MANAGER acting operationally on facilities/bookings.

Player booking creation and player checkout/payment initiation must require an authenticated PLAYER identity (or another explicitly documented role that the existing business model proves is intentionally allowed). Do not grant player privileges merely because the user owns/manages a facility.

### 2.4 Backend is authoritative

Audit the complete authorization chain:
JWT claims -> Spring Security roles -> Controller annotations/matchers -> service-layer identity/business checks -> repositories/profile lookup.

If backend code currently permits an OWNER/MANAGER to perform a player-only operation, fix it at the appropriate backend layer. Do not rely only on Angular `*ngIf` or route guards.

### 2.5 Existing demo identity data

Inspect the database seed/data and current role mappings before deleting anything.

The Phase 7A manual defect showed:
- `demo.owner@turfmanagement.local` was resolving as OWNER + PLAYER and had Player profile `PLY552830`.
- `demo.manager@turfmanagement.local` was reported as MANAGER + PLAYER.

Determine whether these PLAYER role/profile records were accidental test contamination. If so, correct them cleanly so the demo Owner is an Owner and the demo Manager is a Manager.

Do not destroy a genuinely required Player account/profile. Use the database relationships and current application intent to make the decision.

## 3. Scope

### In scope
- Angular authentication/role resolution
- Angular navigation/header role visibility
- Profile route/component/template/service logic
- Owner/Manager/Coach/Admin/Player profile resolution
- Angular route guards
- Player-facing route protection
- Spring Security configuration relevant to player actions
- Controller authorization relevant to player actions
- Service-layer identity/role checks relevant to player actions
- UserRole / profile linkage and accidental role contamination
- Demo/test account seed data required for correct role separation
- Real-stack verification
- MySQL verification
- Phase_7_Objective_Tracker.xlsx evidence update
- Final corrective report

### Out of scope
- Phase 7B playing-area/operational availability features
- Phase 7C slot blocking/booking operations expansion
- Phase 7D analytics expansion
- Phase 7E closure work except regression evidence directly required by this correction
- Phase 8+ feature development
- Whole-application validation framework belonging to Phase 10

## 4. Required Investigation

Before changing code:
1. Inspect current Angular AuthService/auth model/JWT role extraction.
2. Inspect all role-based navbar/header/profile routing.
3. Inspect the current Profile component and how it chooses Player profile data.
4. Inspect route guards and every player-facing route.
5. Inspect SecurityConfig matchers for bookings, payments, teams, coaching, reviews and other player actions.
6. Inspect controllers and service implementations for player identity/business authorization.
7. Inspect UserRole, User, Player, TurfOwner, TurfManager, Coach, Admin relationships.
8. Inspect current seed/demo SQL and actual DB state.
9. Identify whether Owner/Manager PLAYER roles are accidental or intentional. In the Phase 7A demo scenario they appear accidental and must be corrected unless source-of-truth domain evidence proves otherwise.

Do not patch only the visible screenshot.

## 5. Required Implementation

### 5.1 Profile resolution
Implement role-correct profile resolution using the authenticated identity and existing domain services.

The Profile tab must dynamically resolve:
- PLAYER -> Player profile
- OWNER -> TurfOwner profile
- MANAGER -> TurfManager profile
- COACH -> Coach profile
- ADMIN -> Admin profile

Do not hardcode `/player/profile` as the universal Profile destination.

If the application has no existing role-specific profile page for a role, implement the minimum role-correct profile view needed to satisfy this requirement using existing authoritative fields. Do not invent unsupported database fields.

### 5.2 Navigation
Make the navigation role-specific.

PLAYER-only navigation must not appear for Owner/Manager/Coach/Admin.

Owner navigation should expose Owner-relevant functions.
Manager navigation should expose Manager-relevant functions.
Coach navigation should expose Coach-relevant functions.
Admin navigation should expose Admin-relevant functions.
Player navigation should expose player functions.

Avoid duplicate or contradictory navigation entries.

### 5.3 Route guards
Audit all player-facing Angular routes.

A non-PLAYER must not gain access merely by typing a player URL.

Test direct navigation for Owner and Manager at minimum.

### 5.4 Backend player-action authorization
Trace and correct player actions at backend level.

At minimum verify:
- booking creation
- player booking lookup
- player booking cancellation/reschedule where applicable
- payment initiation/creation for a player's checkout
- team membership/player team operations
- coaching-class player registration
- player review/rating creation
- other explicitly player-only endpoints discovered during audit

Preserve facility-scoped Owner/Manager operational access where justified by the existing business model.

### 5.5 Demo identity cleanup
Correct accidental role contamination in real DB/seed data.

For standard Phase 7A demo accounts:
- `demo.owner@turfmanagement.local` -> intended Owner identity, not Player
- `demo.manager@turfmanagement.local` -> intended Manager identity, not Player

Do not leave a Player entity linked to those accounts merely to make the old UI work.

If dedicated 7A creation-test Owner/Manager accounts were also contaminated with PLAYER, correct them too.

### 5.6 No security by UI hiding alone
Every protected player action must have both:
- correct frontend role gating/route guard
- authoritative backend authorization/business validation

## 6. Real-Stack Verification Matrix

Use the real application stack:
Angular -> Spring Boot -> MySQL.

No JUnit is required as the acceptance gate.

### Owner
Login with the verified Phase 7A Owner credentials.
Verify:
1. Header identifies the user as Owner.
2. Profile opens Owner/Turf Owner profile, showing Turf Owner ID, not Player ID.
3. Player navigation is absent.
4. Direct `/player/profile` is blocked.
5. Direct player booking flow is blocked.
6. Owner facility management still works.
7. Owner facility-scoped operational functionality still works where intended.
8. Backend rejects a player-only booking/payment action if attempted directly.

### Manager
Verify:
1. Header identifies Manager.
2. Profile opens Manager/Turf Manager profile, showing Turf Manager ID.
3. Player navigation is absent.
4. Direct player routes are blocked.
5. Player booking/checkout cannot be initiated as Manager.
6. Assigned-facility operational functionality remains available.
7. Cross-scope restrictions remain intact.

### Player
Verify:
1. Player still sees Player Profile + Player ID.
2. Player can discover/book using the existing flexible booking flow.
3. Player checkout/payment flow still works.
4. Player-specific operations remain functional.

### Coach
Verify:
1. Coach sees Coach identity/profile.
2. Coach does not receive Owner/Manager or Player-only navigation unless explicitly justified.
3. Player booking/checkout is not exposed.

### Admin
Verify:
1. Admin sees Admin identity/profile.
2. Admin does not accidentally resolve to Player Profile.
3. Admin retains legitimate administrative operations.
4. Admin does not get customer/player navigation unless explicitly intended by the existing product design.

### Database
Verify actual rows/relationships for:
- user
- user_role
- player
- turf_owner
- turf_manager
- coach
- admin
- relevant foreign keys/profile links

Prove that standard Owner/Manager demo identities are not incorrectly mapped to Player.

## 7. Credentials Reporting

The final report MUST provide exact working credentials for every role/account created or reused for verification:
- login email/ID
- password
- role
- user ID
- profile ID
- status
- E2E purpose
- confirmation that credentials were tested through real Angular -> Spring Boot -> MySQL

Never report JWT/access/refresh tokens.

## 8. Tracker Requirement

Locate the authoritative `Phase_7_Objective_Tracker.xlsx` in the project.

Update it at runtime:
- mark only objectives actually completed by this corrective run
- include concrete evidence/status
- do not mark unrelated objectives complete
- preserve prior valid evidence
- leave the modified tracker in the project so it is included in the resulting ZIP

## 9. Completion Criteria

The correction is PASS only when:
- Owner Profile is Owner/Turf Owner profile with Turf Owner ID.
- Manager Profile is Manager/Turf Manager profile with Turf Manager ID.
- Coach Profile is Coach profile.
- Admin Profile is Admin profile.
- Player Profile remains Player profile.
- Player navigation is absent from non-Player roles.
- Player routes are blocked for non-Player roles.
- Player booking/checkout/payment initiation cannot be performed by Owner/Manager/Coach/Admin merely because they can authenticate.
- Legitimate Owner/Manager operational facility functionality remains intact.
- Backend independently enforces player-only actions.
- Real DB identity mappings are correct.
- Real Angular -> Spring Boot -> MySQL verification passes.
- Tracker is updated with evidence.
- Final report contains verified credentials and test evidence.

If a defect cannot be fixed without changing a broader business rule, stop and report the exact conflict rather than inventing a new rule.

## 10. Deliverables

Produce:
1. Updated project source.
2. Updated `Phase_7_Objective_Tracker.xlsx`.
3. `final_report_phase_7a_role_separation.md`.
4. Verification evidence/screenshots/logs where supported.
5. Final ZIP containing the corrected project and evidence.
