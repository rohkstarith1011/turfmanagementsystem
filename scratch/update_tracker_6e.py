import openpyxl

updates = {
    'P6-41': (
        'PASS',
        "Verified cancellation entry restricted strictly to eligible bookings (CONFIRMED, PENDING, RESCHEDULED) in player My Bookings table. Ineligible terminal bookings (COMPLETED, CANCELLED, NO_SHOW) and past reservations truthfully disable/hide the Cancel action. Verified with dedicated test booking BKI_6E_CANCEL in real browser. Screenshot: 27_cancellation_policy_modal.png."
    ),
    'P6-42': (
        'PASS',
        "Verified dynamic cancellation policy display sourced authoritatively from real backend contract (GET /api/cancellation-policies/facility/{facilityId}) without hardcoded values. Policy tiers (fullRefundHours: 48 / 100%, partialRefundHours: 24 / 75%, limitedRefundHours: 12 / 50%, minimum: 0%) rendered dynamically with client-side UX estimated refund preview (₹1,500.00 / 100%). Authoritative backend refund disclaimer explicitly displayed. Screenshot: 27_cancellation_policy_modal.png."
    ),
    'P6-43': (
        'PASS',
        "Verified cancellation execution through real stack (Angular -> Spring Boot PATCH /api/bookings/{bookingId}/cancel -> MySQL). Booking transitioned to CANCELLED, Cancellation record created (CAL557552) with authoritative refund amount ₹1,500.00, and payment automatically refunded in PaymentServiceImpl. UI rendered authoritative cancellation receipt card. Screenshots: 27_cancellation_policy_modal.png, 28_cancellation_confirmed_receipt.png."
    ),
    'P6-44': (
        'PASS',
        "Verified cancellation failure/idempotency handling. Repeated cancellation attempt on already CANCELLED booking truthfully rejected by backend with HTTP 400 ('Booking is already cancelled'). Direct MySQL audit confirms exactly one cancellation record persisted for BKI_6E_CANCEL without duplicate database effects or false success."
    ),
    'P6-45': (
        'PASS',
        "Verified reschedule entry permitted where backend lifecycle allows (CONFIRMED, PENDING, RESCHEDULED) and booking date/time is in the future. Terminal/past bookings truthfully disable reschedule. Verified via My Bookings table action button for dedicated booking BKI_6E_RESCHEDULE opening real reschedule modal. Screenshot: 29_reschedule_modal_availability.png."
    ),
    'P6-46': (
        'PASS',
        "Verified reschedule availability and context preservation. Destination playing area dynamically loaded preserving facility (Demo Sports Arena / FAC909967), sport (Football), and playing area (Main Football Pitch / PLA932940). Available destination slots loaded dynamically for selected date (2026-09-25) matching backend slot availability. Screenshot: 29_reschedule_modal_availability.png."
    ),
    'P6-47': (
        'PASS',
        "Verified reschedule execution via real API (POST /api/bookings/{bookingId}/reschedule). Booking BKI_6E_RESCHEDULE successfully moved to 2026-09-25 16:00-17:30 with slot dynamically provisioned/linked. Booking transitioned to RESCHEDULED state and updated in MySQL and player UI. Screenshot: 31_reschedule_success_rescheduled.png."
    ),
    'P6-48': (
        'PASS',
        "Verified reschedule conflict recovery and multi-layered validation: (1) Past-time reschedule on current date rejected with HTTP 400 ('Booking cannot be rescheduled to a past time'); (2) Cross-facility/cross-sport playing area manipulation rejected by backend; (3) SlotBlock maintenance conflict (SB_6E_MAINTENANCE on 2026-09-26 17:30-20:00) cleanly reported in UI ('Selected time range is blocked for maintenance or other reasons'). Screenshot: 30_reschedule_conflict_rejection.png."
    ),
    'P6-49': (
        'PASS',
        "Comprehensive Phase 6 player regression verified across subphases 6A through 6E on real running stack: 6A discovery (4 Bangalore facilities), 6B slot availability (19 slots on PLA932940), 6C payment processing & receipt (refunded payment record verified), 6D player teams and coaching classes (2 player teams, 2 coaching classes), and 6E cancellation/rescheduling."
    ),
    'P6-50': (
        'PASS',
        "Phase 6 Definition of Done verified on real stack (Angular port 4200 -> Spring Boot port 8080 -> MySQL port 3306). All P6-41 through P6-49 objectives verified with direct browser automation, API assertions, and MySQL database proofs. Authoritative trackers Phase_6_Objective_Tracker.xlsx, Phase_6_Status_Tracker.xlsx, and tracker.xlsx updated."
    )
}

# Update all three workbooks
for fname in ['Phase_6_Objective_Tracker.xlsx', 'Phase_6_Status_Tracker.xlsx', 'tracker.xlsx']:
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

print("All workbooks successfully updated.")
