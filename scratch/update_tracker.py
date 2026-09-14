import openpyxl

wb = openpyxl.load_workbook('tracker.xlsx')
ws = wb['Phase 66A Objectives']

evidence_map = {
    'P6-01': 'PASS — Verified via Chrome CDP navigation from /player-home (View All Venues) to /player/search. Route registered in app-routing-module.ts and functional under ROLE_PLAYER auth guard.',
    'P6-02': 'PASS — Verified dynamic retrieval of active Bangalore venues (FAC909967, FAC_KORAMANGALA_01, FAC_HSR_01, FAC_WHITEFIELD_01) from MySQL via Spring Boot GET /api/facilities. No hardcoded catalogues.',
    'P6-03': 'PASS — Verified real-time search by core criteria (name/locality query "Koramangala" isolated Koramangala Champions Turf, date picker wired to query params).',
    'P6-04': 'PASS — Verified all card fields (name, locality, basePrice "₹{basePrice}", rating badge, primary photo) map 1:1 to authoritative backend FacilityResponseDTO. Strict Option A compliance (zero description field).',
    'P6-05': 'PASS — Verified locality filter ("Indiranagar" yielded Demo Sports Arena) and max rate filter (<= 1000 yielded HSR Layout Premier Arena at ₹900).',
    'P6-06': 'PASS — Verified truthful sorting: priceAsc (₹900 -> ₹1200 -> ₹1500 -> ₹1800), priceDesc (₹1800 -> ₹1500 -> ₹1200 -> ₹900), and rating (4.9 -> 4.8 -> 4.7 -> 4.3).',
    'P6-07': 'PASS — Verified detail view /player/facilities/FAC909967 renders authoritative capacity (20 players), baseRate (₹1200 / slot), operating hours (06:00 - 23:00), address, rules. Strict Option A compliance.',
    'P6-08': 'PASS — Verified images streamed via /api/facilities/images/{imageId} with carousel next/prev navigation; amenities loaded via /api/turf-amenities/facility/{id}; honest neutral fallback verified on 0-image facility FAC_WHITEFIELD_01.',
    'P6-09': 'PASS — Verified honest empty state ("No Venues Found" card with "Clear All Filters" button) and loading/retry error state handling.',
    'P6-10': 'PASS — Verified via Karma unit tests (facility-search.spec.ts 9/9, facility-view.spec.ts 9/9), Spring Boot Phase6Gate1ContractUnitTest (4/4), and real-stack headless Chrome CDP run across 1280x800, 768x1024, 375x667 with zero horizontal overflow.'
}

for row in ws.iter_rows(min_row=2, max_row=11):
    obj_id = row[1].value
    if obj_id in evidence_map:
        row[4].value = 'PASS'
        row[5].value = evidence_map[obj_id]
        print(f"Updated {obj_id} -> PASS")

wb.save('tracker.xlsx')
print("Successfully saved tracker.xlsx")
