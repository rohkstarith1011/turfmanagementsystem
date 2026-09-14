# Implementation Plan — Phase 7 Subphase 7A: Owner/Manager Foundation & Facility Management

## 1. Subphase Scope & Objectives

This plan covers **P7A-01 through P7A-10** strictly within Phase 7 Subphase 7A.
It does **NOT** implement Phase 7B (playing areas/operational availability), 7C (slot blocks/bookings), 7D (analytics), 7E (closure), or Phase 8+.

| Objective ID | Objective Title | Success Criteria |
| :--- | :--- | :--- |
| **P7A-01** | Owner E2E identity | Authenticated Owner resolves to valid `TurfOwner` profile; dashboard loads using real identity; browser login works against real app. |
| **P7A-02** | Manager E2E identity | Authenticated Manager resolves to valid `TurfManager` profile; dashboard loads using real identity; browser login works against real app. |
| **P7A-03** | Owner dashboard | Polished owner landing experience using real backend data (`GET /api/turf-owner-dashboard/{ownerId}`); metrics, facility counts, navigation, loading/error/empty states. |
| **P7A-04** | Manager dashboard | Polished manager landing experience using real backend data; operational context, assigned facility count, navigation, loading/error/empty states. |
| **P7A-05** | Owner facility list & detail | Owner sees only facilities belonging to authenticated Owner (`GET /api/facilities/owner/{ownerId}`); facility list, status badges, full facility detail modal, management actions. |
| **P7A-06** | Manager assigned-facility list & detail | Manager sees only facilities assigned to authenticated Manager (`GET /api/facilities/manager/{managerId}`); detail view; UI does NOT offer facility creation/edit (preserving backend authorization). |
| **P7A-07** | Owner facility create/update | Owner UI for creating a facility (`POST /api/facilities`) retaining `PENDING_APPROVAL` status; editing an owned facility (`PUT /api/facilities/{id}`); validation and truthful server errors. |
| **P7A-08** | Facility lifecycle visibility & authorized operations | Surface facility lifecycle (`ACTIVE`, `PENDING_APPROVAL`, `INACTIVE`, `REJECTED`); Owner can deactivate owned facility (`PATCH /api/facilities/{id}/deactivate`); approval/rejection is Admin-only. |
| **P7A-09** | Facility images | Owner and Manager image management: view images, upload file, set primary, delete image with real backend persistence. |
| **P7A-10** | Scope/security + real-stack verification | Cross-scope isolation proven (Owner/Manager cannot see/manage foreign facilities); unauthorized roles rejected; direct MySQL proofs. |

---

## 2. User Review Required

> [!IMPORTANT]
> **Owner & Manager Facility Cardinality Rule in Current Backend**:
> `FacilityServiceImpl.java` enforces that a Turf Owner can only be assigned to one facility (`existsByOwnerTurfOwnerId`) and a Turf Manager can only be assigned to one facility (`existsByManagerTurfManagerId`).
> - Primary demo accounts `demo.owner@turfmanagement.local` and `demo.manager@turfmanagement.local` already own/manage `FAC909967` (Demo Sports Arena).
> - To test facility creation (`P7A-07`) without violating this constraint or mutating existing demo facilities, we will seed a dedicated, genuine Owner & Manager pair:
>   - Owner: `owner.create.7a@turfmanagement.local` / `Password@123` (Role `ROLE_OWNER`, User ID `USR_7A_OWNER_NEW`, Profile `TFO_7A_NEW`)
>   - Manager: `manager.create.7a@turfmanagement.local` / `Password@123` (Role `ROLE_MANAGER`, User ID `USR_7A_MGR_NEW`, Profile `TFM_7A_NEW`)
> - Both sets of credentials will be verified through the real application login and reported according to Mandatory Credential Guardrails.

---

## 3. Proposed Changes

### Backend Components

#### [MODIFY] [SecurityConfig.java](file:///g:/turfmanagementsystem-1/src/main/java/com/crimsonlogic/turfmanagementsystem/config/SecurityConfig.java)
- Ensure image management endpoints (`POST /api/facilities/*/images`, `PUT /api/facilities/images/*/primary`, `DELETE /api/facilities/images/*`) permit both `OWNER` and `MANAGER` (and `ADMIN`) in HTTP request matchers, matching `FacilityImageController` annotations without weakening security.

#### [MODIFY] [FacilityServiceImpl.java](file:///g:/turfmanagementsystem-1/src/main/java/com/crimsonlogic/turfmanagementsystem/service/impl/FacilityServiceImpl.java)
- In `getFacilityById(facilityId)`: Ensure the assigned manager of a facility has read access to view their assigned facility details even if status is not `ACTIVE` (e.g. `PENDING_APPROVAL`), alongside owner and admin.
- Preserve all existing ownership, manager scoping, operating hours validation, and lifecycle checks.

---

### Frontend Components (Module-Based Angular)

#### [MODIFY] [facility.ts](file:///g:/turfmanagementsystem-1/frontend/src/app/services/facility.ts)
- Add `deactivateFacility(facilityId: string): Observable<void>` calling `PATCH /api/facilities/{facilityId}/deactivate`.

#### [MODIFY] [facility-list.html](file:///g:/turfmanagementsystem-1/frontend/src/app/components/facilities/facility-list/facility-list.html) & [facility-list.ts](file:///g:/turfmanagementsystem-1/frontend/src/app/components/facilities/facility-list/facility-list.ts)
- Guard "Add New Facility" button with `*ngIf="authService.hasRole('OWNER')"`.
- Add "View Details" button to each facility card, opening a comprehensive Facility Detail Modal showing:
  - Facility Name, Status badge (`ACTIVE`, `PENDING_APPROVAL`, `INACTIVE`, `REJECTED`)
  - Location, Address, Locality, City, State
  - Capacity, Base Price, Opening & Closing Hours, Facility Rules, Rating
  - Assigned Turf Manager & Turf Owner IDs
- For Owner:
  - Add "Edit Facility" button opening an Edit Facility Modal or form.
  - Add "Deactivate Facility" button with confirmation alert.
- For Manager:
  - Ensure facility create/edit/deactivate actions are strictly absent from the UI.

#### [MODIFY] [facility-create.html](file:///g:/turfmanagementsystem-1/frontend/src/app/components/facilities/facility-create/facility-create.html) & [facility-create.ts](file:///g:/turfmanagementsystem-1/frontend/src/app/components/facilities/facility-create/facility-create.ts)
- Add support for editing an existing facility when `facilityId` is provided (edit mode), fetching existing details and submitting via `PUT /api/facilities/{id}`.
- Pre-populate owner ID automatically from authenticated user's `turfOwnerId`.
- Provide truthful error banners for server validation responses (e.g. operating hours conflict, already assigned owner).

#### [MODIFY] [owner-dashboard.html](file:///g:/turfmanagementsystem-1/frontend/src/app/components/dashboards/owner-dashboard/owner-dashboard.html) & [owner-dashboard.ts](file:///g:/turfmanagementsystem-1/frontend/src/app/components/dashboards/owner-dashboard/owner-dashboard.ts)
- Add "View Details" action in the "My Facilities Status" table.
- Verify display of all real backend metrics (bookings today, revenue, occupancy rate, popular sports, peak hours).

#### [MODIFY] [manager-dashboard.html](file:///g:/turfmanagementsystem-1/frontend/src/app/components/dashboards/manager-dashboard/manager-dashboard.html) & [manager-dashboard.ts](file:///g:/turfmanagementsystem-1/frontend/src/app/components/dashboards/manager-dashboard/manager-dashboard.ts)
- Add "View Details" action in the "Assigned Facilities" table.
- Ensure only assigned facilities are visible and no unauthorized facility create/edit actions appear.

---

### Database Seeding & Verification Scripts

#### [NEW] [scratch/seed_phase_7_7a_data.sql](file:///g:/turfmanagementsystem-1/scratch/seed_phase_7_7a_data.sql)
- Seed dedicated owner `owner.create.7a@turfmanagement.local` and manager `manager.create.7a@turfmanagement.local` for facility creation testing.
- Ensure existing facilities `FAC909967`, `FAC_KORAMANGALA_01`, `FAC_HSR_01`, `FAC_WHITEFIELD_01` are intact with active statuses.

#### [NEW] [scratch/verify_phase_7_7a_real_stack.js](file:///g:/turfmanagementsystem-1/scratch/verify_phase_7_7a_real_stack.js)
- Automated CDP Chrome script to execute the 10 real-stack verification scenarios:
  1. Owner login (`demo.owner@turfmanagement.local`) → Owner Dashboard → My Facilities.
  2. Manager login (`demo.manager@turfmanagement.local`) → Manager Dashboard → Assigned Facilities.
  3. Owner facility detail view & edit facility (`PUT /api/facilities/FAC909967`).
  4. Facility deactivation test (`PATCH /api/facilities/.../deactivate`).
  5. Dedicated owner facility create (`POST /api/facilities`) → verify `PENDING_APPROVAL` status.
  6. Facility image upload (`POST /api/facilities/{id}/images`), set primary, delete.
  7. Cross-scope authorization negative tests:
     - Owner 1 attempting to view/edit Owner 2's facility (`FAC_KORAMANGALA_01`) → rejected with HTTP 403.
     - Manager attempting to create/update facility → rejected by backend with HTTP 403.
     - Manager attempting to access unassigned facility → rejected.
     - Player attempting to access Owner/Manager dashboard routes → rejected by `AuthGuard`.
  8. Direct MySQL persistence checks for all mutations.
  9. Capture screenshots:
     - `32_owner_dashboard.png`
     - `33_owner_facilities_detail.png`
     - `34_facility_create_pending.png`
     - `35_facility_images_management.png`
     - `36_manager_dashboard_assigned.png`
     - `37_cross_scope_authorization_rejection.png`

#### [NEW] [Phase_7_Objective_Tracker.xlsx](file:///g:/turfmanagementsystem-1/Phase_7_Objective_Tracker.xlsx)
- Initialize tracker with P7A-01 through P7A-10.
- Update at runtime with status and concrete evidence.

---

## 4. Verification Plan

### Automated Real-Stack Browser & API Test
- Command: `node scratch/verify_phase_7_7a_real_stack.js`
- Verifies:
  - Real Chrome browser navigation on port 4200.
  - Real Spring Boot REST APIs on port 8080.
  - Direct MySQL verification on port 3306.

### Manual / Direct MySQL Audit
- Query `facility`, `turf_owner`, `turf_manager`, `facility_image` to confirm authoritative state and cross-scope isolation.
