# Skill — Phase 7A Role Separation Corrective Run

## Mission
Independently repair and verify the Phase 7A role identity and player-operation separation defect.

## Operating principles
- Treat the current Phase 7A project ZIP as source of truth.
- Inspect before modifying.
- Fix root cause in both frontend and backend where required.
- Do not hide backend authorization defects with Angular `*ngIf`.
- Do not blindly remove legitimate Owner/Manager operational access.
- Keep the existing flexible player booking model intact.
- Do not implement Phase 7B+.
- No JUnit acceptance gate; use real Angular + Spring Boot + MySQL.
- Do not mutate unrelated demo data.
- Do not create duplicate test accounts if valid accounts already exist.
- Never expose JWT/access/refresh tokens.

## Required execution sequence

### Step 1 — Baseline
Inspect:
- Angular auth service, role extraction, route configuration, guards
- navbar/header
- profile component/service/templates
- player routes
- booking/payment/team/coaching/review routes
- Spring Security
- relevant controllers/services
- User/UserRole/profile entities and repositories
- seed SQL
- actual DB

Record the root causes.

### Step 2 — Role identity
Ensure each role resolves to its own profile type and identifier:
PLAYER -> Player
OWNER -> TurfOwner
MANAGER -> TurfManager
COACH -> Coach
ADMIN -> Admin

Do not hardcode Player profile for the generic Profile tab.

### Step 3 — Role navigation
Make the navbar role-specific. Player-facing customer operations must disappear from non-Player roles.

### Step 4 — Route protection
Audit and fix every player-facing Angular route. Verify direct URL access is denied for Owner and Manager.

### Step 5 — Backend authorization
Audit the complete backend path for player-only operations. Fix authorization/service identity checks where Owner/Manager/Coach/Admin can perform player actions.

Preserve legitimate facility-scoped operational access.

### Step 6 — Data correction
Correct accidental PLAYER role mappings and Player profile links for standard Owner/Manager demo accounts, after proving from source/data that they are accidental.

### Step 7 — Build
Compile backend and frontend. Fix only defects caused by this correction or necessary to restore the intended contract.

### Step 8 — Real-stack verification
Start MySQL, Spring Boot and Angular. Execute the role matrix from the requirement.

Capture useful evidence.

### Step 9 — DB verification
Query actual role/profile mappings and mutated rows. Confirm no accidental Player profile remains attached to standard Owner/Manager accounts.

### Step 10 — Tracker
Update `Phase_7_Objective_Tracker.xlsx` with only evidence-backed status for objectives affected by this correction.

### Step 11 — Final report
Create `final_report_phase_7a_role_separation.md` containing:
- root cause
- files changed
- DB/data changes
- frontend changes
- backend authorization changes
- role-by-role verification
- failed-before/fixed-after evidence
- exact credentials
- DB evidence
- remaining issues, if any
- explicit PASS/BLOCK conclusion

## Definition of done
Do not claim PASS until the visible Profile identity, navigation, route guard, backend authorization and database identity mappings all agree for Owner, Manager, Player, Coach and Admin.
