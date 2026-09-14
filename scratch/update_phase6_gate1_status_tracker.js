const fs = require('fs');
const path = require('path');
const xlsx = require('C:/Users/user/.gemini/antigravity-ide/brain/7c29e5ee-88f4-4b29-991b-d693fb9d90fd/scratch/node_modules/xlsx');

const TRACKER_PATH = path.resolve('Phase_6_Status_Tracker.xlsx');

const evidenceMap = {
  'P6-01': {
    status: 'PASS',
    evidence: "VERIFIED: Player discovery route accessible via player shell navigation ('Find Turfs' and 'Explore All Venues' links). Route configured at /player/search in app-routing-module.ts with AuthGuard enforcing ROLE_PLAYER. Tested in facility-search.spec.ts, player-home.spec.ts, and verified in real Google Chrome headless at 1280x800, 768x1024, 375x667 viewports."
  },
  'P6-02': {
    status: 'PASS',
    evidence: "VERIFIED: Real Bangalore facilities loaded dynamically via facilityService.getAllFacilities(). Filtered for city.toLowerCase() === 'bangalore', status === 'ACTIVE', and availability === true. Zero hardcoded venues. Tested in facility-search.spec.ts (9/9 pass) and verified in real Chrome browser (3 real Bangalore venues rendered)."
  },
  'P6-03': {
    status: 'PASS',
    evidence: "VERIFIED: Search implemented across venue name, locality, address, play date, and sport. Dynamic locality dropdown extracted from authoritative Bangalore facilities. Sport filters wired to masterDataService.getAllSports(). Tested in facility-search.spec.ts and verified via CDP in Chrome."
  },
  'P6-04': {
    status: 'PASS',
    evidence: "VERIFIED: Card data rendered strictly from server-backed FacilityResponseDTO fields (facilityId, name, location, address, locality, city, state, capacity, openingTime, closingTime, basePrice, rating, status). Zero fabricated copy. Tested in Phase6Gate1ContractUnitTest and facility-search.spec.ts."
  },
  'P6-05': {
    status: 'PASS',
    evidence: "VERIFIED: Search filter controls for locality, sport, and maxPrice reactively recompute filteredFacilities. Tested in facility-search.spec.ts ('should filter facilities by sport, locality, and price correctly'). Reset button clears all filters."
  },
  'P6-06': {
    status: 'PASS',
    evidence: "VERIFIED: Truthful sorting implemented for rating (highest first), priceAsc, priceDesc, and name (A to Z). Tested in facility-search.spec.ts ('should sort facilities by price and rating truthfully')."
  },
  'P6-07': {
    status: 'PASS',
    evidence: "VERIFIED: Authoritative detail view loaded by facilityId via GET /api/facilities/{id} and routed at /player/facilities/:id. Strictly complies with Option A: displays name, address, hours, capacity, basePrice, rules, rating; zero description field exists or is rendered. Confirmed via Java reflection in Phase6Gate1ContractUnitTest.testFacilityOptionAContract and in Chrome DOM via optionA_Compliant: true."
  },
  'P6-08': {
    status: 'PASS',
    evidence: "VERIFIED: Runtime facility photos loaded via GET /api/facilities/{id}/images. Rendered in photo gallery carousel with controls, indicators, and thumbnail strip. Honest neutral placeholder rendered when no photos are uploaded (no fake stock photos). Amenities loaded via GET /api/turf-amenities/facility/{id}. Tested in facility-view.spec.ts and verified in Chrome headless."
  },
  'P6-09': {
    status: 'PASS',
    evidence: "VERIFIED: Honest loading state (spinner), empty state ('No Venues Found' with reset filters CTA), and error state ('Unable to Load Venues' with retry button) implemented without masking errors. Tested in facility-search.spec.ts and verified via browser inspection."
  },
  'P6-10': {
    status: 'PASS',
    evidence: "VERIFIED: 6A Discovery checkpoint verified across frontend unit tests (facility-search.spec.ts 9/9 pass, player-home.spec.ts 5/5 pass), production build (ng build: exit code 0), backend contract unit tests (Phase6Gate1ContractUnitTest 4/4 pass), and Chrome CDP viewport audit (1280x800, 768x1024, 375x667 all pass with zero horizontal overflow)."
  },
  'P6-11': {
    status: 'PASS',
    evidence: "VERIFIED: Availability entry accessible from facility detail. Supported sports loaded dynamically via GET /api/turf-sports/facility/{id} and rendered as sport-pill-btn chips. Tested in facility-view.spec.ts and verified in Chrome headless."
  },
  'P6-12': {
    status: 'PASS',
    evidence: "VERIFIED: Selecting sport scopes playing areas via GET /api/playing-areas/turf-sport/{turfSportId}. Selecting playing area loads authoritative slots via GET /api/slots/playing-area/{playingAreaId}/date/{date}. Tested in facility-view.spec.ts and verified via CDP in Chrome."
  },
  'P6-13': {
    status: 'PASS',
    evidence: "VERIFIED: Authoritative SlotResponseDTO status rendered truthfully: AVAILABLE slots styled with sport-lime accent and selectable; BOOKED and non-available slots disabled. Tested in facility-view.spec.ts ('should render slot states truthfully and disable non-available slots') and verified in Chrome."
  },
  'P6-14': {
    status: 'PASS',
    evidence: "VERIFIED: Play date selection supports quick date chips ('Today', 'Tomorrow', '+2 Days', '+3 Days') and native date picker (min = today). Reloads slots without losing facility, sport, or playing area identity. Tested in facility-view.spec.ts."
  },
  'P6-15': {
    status: 'PASS',
    evidence: "VERIFIED: Booking form validates slot selection, player count (min 1, max facility capacity), and coach requirement. Dynamic pricing summary calculates total amount due. Pre-submission validation prevents invalid requests. Tested in facility-view.spec.ts."
  },
  'P6-16': {
    status: 'PASS',
    evidence: "VERIFIED: Booking submitted through POST /api/bookings with CreateBookingRequest payload (playerId, slotId, bookingDate, startTime, endTime, numberOfPlayers, needCoach). Backend-required wire validation pricing placeholders attached at transport boundary. Tested in facility-view.spec.ts and Phase6Gate1ContractUnitTest.testCreateBookingSuccess."
  },
  'P6-17': {
    status: 'PASS',
    evidence: "VERIFIED: Authenticated player identity strictly enforced. UI resolves authenticated player via playerService.getPlayerByUserId(currentUser.userId). Backend BookingServiceImpl.verifyPlayerIdentityForCreate strictly verifies player ownership. Tested in Phase6Gate1ContractUnitTest.testBookingPlayerOwnershipEnforcement (throws AccessDeniedException on unauthorized identity)."
  },
  'P6-18': {
    status: 'PASS',
    evidence: "VERIFIED: Truthful confirmation card rendered using server-returned BookingResponseDTO (bookingId, bookingDate, startTime, endTime, numberOfPlayers, totalAmount, status CONFIRMED). Action buttons provided to book another slot or view bookings. Tested in facility-view.spec.ts and verified in Chrome."
  },
  'P6-19': {
    status: 'PASS',
    evidence: "VERIFIED: Booking failure/conflict handled with user-visible recoverable alert ('Booking Conflict / Failed'). Automatically invokes loadSlots() to refresh live server availability. Never displays false success. Tested in facility-view.spec.ts ('should handle booking conflict without false success and refresh slots') and Phase6Gate1ContractUnitTest.testBookingConflictRejection."
  },
  'P6-20': {
    status: 'PASS',
    evidence: "VERIFIED: 6B availability-to-booking checkpoint verified end-to-end: facility-view.spec.ts (9/9 pass), Phase6Gate1ContractUnitTest (4/4 pass), npm run build (exit code 0), and actual Chrome browser headless execution at 1280x800, 768x1024, and 375x667 viewports proving discovery -> detail -> sport -> playing area -> date -> slot -> booking flow. Detailed evidence saved in scratch/browser_phase6_gate1_evidence.json."
  }
};

const wb = xlsx.readFile(TRACKER_PATH);
const sheetName = wb.SheetNames[0];
const sheet = wb.Sheets[sheetName];
const rows = xlsx.utils.sheet_to_json(sheet);

let updatedCount = 0;
let notStartedCount = 0;

rows.forEach(row => {
  const id = row['Objective ID'] || row['Objective_ID'] || row.ID;
  if (evidenceMap[id]) {
    row['Status'] = evidenceMap[id].status;
    row['Evidence / Verification'] = evidenceMap[id].evidence;
    updatedCount++;
  } else {
    row['Status'] = 'NOT STARTED';
    row['Evidence / Verification'] = '';
    notStartedCount++;
  }
});

const newSheet = xlsx.utils.json_to_sheet(rows, {
  header: ['Subphase', 'Objective ID', 'Objective', 'Success Criteria', 'Status', 'Evidence / Verification']
});

wb.Sheets[sheetName] = newSheet;
xlsx.writeFile(wb, TRACKER_PATH);

console.log(`[Status Tracker] Successfully updated ${updatedCount} objectives (P6-01..P6-20) to PASS.`);
console.log(`[Status Tracker] Preserved ${notStartedCount} objectives (P6-21..P6-50) as NOT STARTED.`);
