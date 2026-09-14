import openpyxl

wb = openpyxl.load_workbook('tracker.xlsx')
ws = wb['Phase 66B Objectives']

updates = {
    'P6-14': (
        'PASS',
        'Quick date chips and datepicker enforce minimum date today ([min]=todayDateStr). Authoritative backend validation ensures requested start datetime is strictly not in past (LocalDateTime.of(date, time).isBefore(now())). Tomorrow and future dates cleanly supported.'
    ),
    'P6-15': (
        'PASS',
        'Flexible time range picker dynamically filters out past times for today (only future start times available in dropdown). Authoritative duration-based pricing (₹1,800.00 for 1.5 hrs). Validated via facility-view.spec.ts (11/11 tests pass).'
    ),
    'P6-19': (
        'PASS',
        'Double-booking, SlotBlock, operating hours, and past-time validation strictly enforced. Backend rejects past start time with HTTP 400 ("Booking date and start time cannot be in the past"). UI detects past time tampering, shows warning, and disables CTA button (verified in 11_past_time_ui_rejection.png).'
    ),
    'P6-20': (
        'PASS',
        'Full real-stack checkpoint verified: Angular -> Spring Boot -> MySQL. 9/9 backend unit tests PASS (Phase6Subphase6BTest), 11/11 Angular tests PASS (facility-view.spec.ts), 4/4 past-time regression browser tests PASS. Direct MySQL verification confirmed past rejection and future booking BKI242708 (today 21:00) and BKI938351 (tomorrow 06:00).'
    )
}

for row in range(2, ws.max_row + 1):
    obj_id = ws.cell(row=row, column=2).value
    if obj_id in updates:
        status, evidence = updates[obj_id]
        ws.cell(row=row, column=5).value = status
        ws.cell(row=row, column=6).value = evidence

wb.save('tracker.xlsx')
print('Successfully updated tracker.xlsx with past time regression fix evidence')
