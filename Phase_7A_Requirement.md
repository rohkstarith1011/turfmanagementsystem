# Phase 7A — Owner/Manager Foundation & Facility Management
## Implementation Requirements

### 1. Scope
Implement ONLY Phase 7A of the Turf Management System.

Phase 7A scope:
- Owner E2E identity/login
- Manager E2E identity/login
- Owner dashboard
- Manager dashboard
- Owner facility list and facility detail
- Manager assigned-facility list and facility detail
- Owner facility create/update/lifecycle operations supported by the existing backend contract
- Facility image management where applicable
- Owner/Manager authorization and facility-scope enforcement
- Real Angular -> Spring Boot -> MySQL verification

Do NOT implement Phase 7B (playing-area/operational availability), 7C (slot blocking/booking operations), 7D (analytics expansion), 7E (full regression/closure), or any Phase 8+ functionality.

### 2. Source-of-truth architecture
Before changing code, inspect the supplied latest project ZIP and use the existing architecture/contracts as authoritative.

Relevant existing contracts include:
- Owner dashboard: GET /api/turf-owner-dashboard/{ownerId}
- Owner profile lookup: GET /api/turf-owners/user/{userId}
- Manager profile lookup: GET /api/turf-managers/user/{userId}
- Owner facility scope: GET /api/facilities/owner/{ownerId}
- Manager facility scope: GET /api/facilities/manager/{managerId}
- Facility detail: GET /api/facilities/{facilityId}
- Facility create: POST /api/facilities
- Facility update: PUT /api/facilities/{facilityId}
- Facility deactivate: PATCH /api/facilities/{facilityId}/deactivate
- Facility images: existing /api/facilities/{facilityId}/images endpoints
- Existing role-protected Angular routes and AuthGuard must be preserved.

Do not invent duplicate APIs when an existing backend contract already supports the requirement. Modify backend only where the real contract is missing or where authorization/data integrity requires it.

### 3. Objective breakdown

#### P7A-01 — Owner E2E identity
- Resolve the authenticated Owner to a valid TurfOwner profile.
- Owner dashboard must load using the authenticated identity rather than a hardcoded owner ID.
- Verify the Owner account is ACTIVE and has the OWNER role.
- Browser login must work against the real application.

#### P7A-02 — Manager E2E identity
- Resolve the authenticated Manager to a valid TurfManager profile.
- Manager dashboard must load using the authenticated identity rather than a hardcoded manager ID.
- Verify the Manager account is ACTIVE and has the MANAGER role.
- Browser login must work against the real application.

#### P7A-03 — Owner dashboard
Provide a polished owner landing/dashboard experience using real backend data.
At minimum:
- owner identity/context
- owned facility count/list
- useful existing dashboard metrics already supported by the backend
- navigation to facility management
- clear loading/error/empty states
- responsive UI consistent with the project's UI/UX design system.

Do not expand this into Phase 7D analytics.

#### P7A-04 — Manager dashboard
Provide a polished manager operational landing/dashboard using real backend data.
At minimum:
- manager identity/context
- assigned facility count/list
- operational status/context
- navigation to assigned-facility management
- clear loading/error/empty states
- responsive UI.

Do not implement Phase 7C booking/block operations here.

#### P7A-05 — Owner facility list and detail
Owner must see only facilities belonging to the authenticated Owner.
Provide:
- facility list
- status
- key facility information
- facility detail view
- clear empty/error states
- navigation to applicable facility management actions.

Do not expose unrelated facilities.

#### P7A-06 — Manager assigned-facility list and detail
Manager must see only facilities assigned to the authenticated Manager.
Provide:
- assigned facility list
- status
- key facility information
- facility detail
- clear empty/error states.

Manager UI must NOT imply permissions that the backend does not grant. In particular, existing backend security permits facility POST/PUT to OWNER/ADMIN, not MANAGER. Do not give Manager a fake facility-create/edit workflow.

#### P7A-07 — Owner facility create/update
Implement or complete the Owner UI for:
- creating a facility using the existing FacilityRequestDTO contract
- editing an owned facility
- validation and truthful server errors
- preservation of backend lifecycle rules
- success feedback and refreshed authoritative data.

Do not bypass approval/lifecycle rules. A newly created facility must retain the backend's authoritative status (for example PENDING_APPROVAL where applicable).

#### P7A-08 — Facility lifecycle visibility and authorized operations
Surface facility lifecycle/status correctly:
- ACTIVE
- PENDING_APPROVAL
- REJECTED
- INACTIVE
or whatever statuses are actually supported by the current source.

Owner may perform only lifecycle operations actually authorized by the backend. Do not add an Owner approval/rejection UI if approval/rejection is ADMIN-only.

Verify that unauthorized users cannot perform Owner-only mutations.

#### P7A-09 — Facility images
Where applicable, provide Owner/Manager image management using the existing FacilityImage API:
- view images
- upload
- set primary
- delete where authorized
- truthful errors
- no invented image categories/metadata unsupported by the model.

Do not make image management a separate new backend architecture.

#### P7A-10 — Scope/security + real-stack verification
Prove:
- Owner cannot see/manage another Owner's facilities through normal UI/API manipulation.
- Manager cannot see/manage facilities outside their assigned scope.
- Player/Admin/other roles cannot access Owner/Manager-only UI routes.
- Direct API attempts to cross scopes return the appropriate authorization/business error.
- Verification uses real Angular -> Spring Boot -> MySQL.
- Direct MySQL checks confirm persisted ownership/assignment/status changes.

### 4. Important authorization rule
Frontend hiding is NOT security.

Every sensitive facility mutation and scoped retrieval must be protected by backend authorization/business validation. Do not rely solely on Angular route guards or hidden buttons.

Do not weaken SecurityConfig just to make E2E tests pass.

### 5. E2E credentials — MANDATORY
If this subphase creates, seeds, or modifies any user/profile required for browser testing, the FINAL REPORT MUST explicitly provide working credentials for every such identity:

OWNER
- Role
- User ID
- Owner Profile ID
- Email / Login ID
- Password
- Account status
- E2E purpose

MANAGER
- Role
- User ID
- Manager Profile ID
- Email / Login ID
- Password
- Account status
- E2E purpose

If existing verified demo accounts are reused, report the exact credentials and state that they were reused.

The agent MUST verify each reported credential by logging into the real Angular application against the running Spring Boot/MySQL stack.

Never report JWTs, access tokens, refresh tokens, or other authentication secrets.

### 6. Test data
Prefer existing valid demo Owner/Manager accounts and facilities when suitable.

If additional data is needed:
- create realistic records
- preserve existing confirmed/completed player bookings
- do not convert users between roles
- do not create fake Manager profiles for testing
- keep ownership and manager assignment relationships valid
- use deterministic IDs where the project convention supports them.

If a new Owner/Manager identity is created, it must be a genuine role/profile relationship and must be browser-verified.

### 7. UI/UX
Use the existing module-based Angular architecture. Do NOT convert components to standalone.

Use the project's existing UI/UX design system:
- sporty, professional facility-management experience
- reusable components
- responsive desktop/tablet/mobile behavior
- polished loading, empty, success and error states
- real backend data only
- no hardcoded facility lists or fake metrics.

### 8. Verification discipline
No large JUnit suite is required as a completion gate.

Authoritative evidence:
1. Real browser login/workflow
2. Direct API behavior where useful
3. Direct MySQL verification
4. Browser/network/backend logs where useful

Every claimed PASS needs evidence.

Minimum real-browser scenarios:
- Owner login -> Owner dashboard -> My Facilities -> facility detail
- Owner create facility -> verify returned status -> verify DB
- Owner update owned facility -> verify UI and DB
- Owner image operation if test data/files are available
- Manager login -> Manager dashboard -> Assigned Facilities -> facility detail
- Manager sees only assigned facilities
- Manager cannot access Owner-only create/update mutation
- cross-scope access attempt is rejected
- unauthorized role route access is rejected.

### 9. Objective tracker — MANDATORY
At runtime, locate the authoritative Phase_7_Objective_Tracker.xlsx in the project directory.

If it does not yet exist, create the authoritative tracker in the project root using the P7A-01 through P7A-10 objectives above as the initial Phase 7 objective structure.

During this run:
- update ONLY objectives actually completed and verified in this run
- include status and evidence
- do not mark PASS merely because code exists
- leave the modified tracker inside the project so it is included in the resulting ZIP.

Do not create a competing tracker with a different objective definition.

### 10. Final report — MANDATORY
Create:
`final_report_phase_7_7a.md`

Include:
- scope and implementation summary
- objective-by-objective P7A-01..P7A-10 status
- exact files/components changed
- backend changes, if any
- frontend changes
- DB records created/used
- real browser E2E results
- direct API verification
- direct MySQL verification
- known limitations/issues
- Owner E2E credentials
- Manager E2E credentials
- confirmation that reported credentials were browser-verified
- tracker update confirmation
- exact output/ZIP location.

Do not overclaim.

### 11. Completion rule
Phase 7A is complete only when the implemented objectives are backed by real-stack evidence and the project remains runnable.

If a discovered issue belongs to 7B/7C/7D/7E or later, document it and stop rather than silently implementing it.
