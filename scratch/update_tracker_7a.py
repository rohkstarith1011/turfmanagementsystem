import openpyxl

updates = {
    'P7A-01': (
        'PASS',
        "Authenticated Owner (demo.owner@turfmanagement.local / Password@123) resolved to valid TurfOwner profile (TFO531750, User ID USR638876). Owner account is ACTIVE with ROLE_OWNER. Real browser login redirected to /owner-dashboard with authenticated JWT stored in localStorage. Screenshot: 32_owner_dashboard.png."
    ),
    'P7A-02': (
        'PASS',
        "Authenticated Manager (demo.manager@turfmanagement.local / Password@123) resolved to valid TurfManager profile (TFM487104, User ID USR659332). Manager account is ACTIVE with ROLE_MANAGER. Real browser login redirected to /manager-dashboard with authenticated JWT stored in localStorage. Screenshot: 36_manager_dashboard_assigned.png."
    ),
    'P7A-03': (
        'PASS',
        "Owner dashboard verified on real running stack with genuine backend data: My Facilities count (1), Total Revenue ($13,500.00), Today's Bookings, Customer Rating, and quick facilities overview table rendering Demo Sports Arena (FAC909967, ACTIVE) with management action links (Slots, Photos, AI Pricing). Screenshot: 32_owner_dashboard.png."
    ),
    'P7A-04': (
        'PASS',
        "Manager operational dashboard verified on real running stack with genuine backend data: Manager ID TFM487104, operational status ACTIVE, operational scope 'Slot & Turf Operations', and assigned facilities table rendering Demo Sports Arena (FAC909967, ACTIVE) with operational action links (Manage Slots, Photos, Demand AI). Screenshot: 36_manager_dashboard_assigned.png."
    ),
    'P7A-05': (
        'PASS',
        "Owner facility management view verified on real stack (/facilities): displays owned facility Demo Sports Arena (FAC909967) with 'Add New Facility' button enabled, Edit and Deactivate actions enabled. Detail modal verified displaying complete metadata: address, locality, operating hours (06:00:00 to 23:00:00), capacity (20), base price ($1,200.00), rules, rating (5.0), and assigned manager (TFM487104). Screenshot: 33_owner_facilities_detail.png."
    ),
    'P7A-06': (
        'PASS',
        "Manager assigned-facility view verified strictly read-only for metadata: /facilities displays assigned facility Demo Sports Arena under 'Assigned Facilities' heading. Verified 'Add New Facility' button is hidden, 'Edit' action is absent, and 'Deactivate' action is absent. View Details modal and operational actions (Slots, Photos) preserved. Screenshot: 36_manager_dashboard_assigned.png."
    ),
    'P7A-07': (
        'PASS',
        "Owner facility creation verified using dedicated test Owner (owner.create.7a@turfmanagement.local / TFO_7A_NEW) and Manager TFM_7A_NEW. Submitted valid FacilityRequestDTO via Angular /facilities/create: Arena 7A Premier Hub, capacity 25, base price 1500, hours 06:00 to 23:00. Facility created (FAC441429, HTTP 201). MySQL verified: status = 'PENDING_APPROVAL', availability = 0. Screenshot: 34_facility_create_pending.png."
    ),
    'P7A-08': (
        'PASS',
        "Facility lifecycle updates and deactivation verified: PUT /api/facilities/FAC441429 updated capacity to 35 and base_price to 1850 (verified in MySQL). Activated in DB and tested Owner deactivation workflow via Angular /facilities. Action triggered PATCH /api/facilities/FAC441429/deactivate. MySQL verified status changed to INACTIVE and availability changed to 0."
    ),
    'P7A-09': (
        'PASS',
        "Facility image management verified using real multipart upload (POST /api/facilities/FAC441429/images). Uploaded 2 images. Set primary image via PUT /api/facilities/images/{id}/primary (verified MySQL is_primary=1). Deleted image via DELETE /api/facilities/images/{id} (HTTP 204 No Content, purged from MySQL). Screenshot: 35_facility_images_management.png."
    ),
    'P7A-10': (
        'PASS',
        "Security boundaries and cross-scope prevention verified: Cross-owner update attempt rejected with HTTP 403; Cross-owner deactivation attempt rejected with HTTP 403; Manager facility create attempt rejected with HTTP 403; Manager facility update attempt rejected with HTTP 403; Manager deactivation attempt rejected with HTTP 403; Unauthenticated access to protected facility endpoints rejected with HTTP 401. Screenshot: 37_cross_scope_authorization_rejection.png."
    )
}

fname = 'Phase_7_Objective_Tracker.xlsx'
wb = openpyxl.load_workbook(fname)
sheet = wb.active
updated_count = 0
for row in sheet.iter_rows(min_row=2):
    obj_id = row[1].value
    if obj_id in updates:
        status, evidence = updates[obj_id]
        row[4].value = status
        row[5].value = evidence
        updated_count += 1
        print(f"[{fname}] Updated {obj_id} -> {status}")
wb.save(fname)
print(f"Saved {fname} ({updated_count} objectives updated).")
