const XLSX = require('C:/Users/user/.gemini/antigravity-ide/brain/7c29e5ee-88f4-4b29-991b-d693fb9d90fd/scratch/node_modules/xlsx');
const wb = XLSX.readFile('Phase_5_Subphase_Status_Tracker.xlsx');
const ws = wb.Sheets[wb.SheetNames[0]];
const data = XLSX.utils.sheet_to_json(ws);

const updates = {
  'P5-31': {
    status: 'PASS',
    evidence: 'Implemented PLAYER-only navigation in Header (Home, Find Turfs, My Bookings, Teams, Coaches) and a presentable PlayerHome landing experience.',
    files: 'frontend/src/app/components/header/header.html, components/dashboards/player-home/player-home.html',
    reviewer: 'Player navigation and landing shell cleanly separated and operational.'
  },
  'P5-32': {
    status: 'PASS',
    evidence: 'PlayerHome surfaces authenticated player profile context: user initial avatar, name, email address, role badge, and account active indicator.',
    files: 'frontend/src/app/components/dashboards/player-home/player-home.ts, player-home.html',
    reviewer: 'Role-appropriate player account context provided without fake user IDs.'
  },
  'P5-33': {
    status: 'PASS',
    evidence: 'Surfaced turf discovery entry point via primary search bar with query parameter forwarding and Explore Turfs card linking to /player/search.',
    files: 'frontend/src/app/components/dashboards/player-home/player-home.ts, player-home.html',
    reviewer: 'Turf discovery navigation entry point operational.'
  },
  'P5-34': {
    status: 'PASS',
    evidence: 'Provided dedicated My Bookings entry point in Player navigation and dashboard card linking to /player/bookings for booking history oversight.',
    files: 'frontend/src/app/components/dashboards/player-home/player-home.html, app-routing-module.ts',
    reviewer: 'Booking history entry point cleanly integrated.'
  },
  'P5-35': {
    status: 'PASS',
    evidence: 'Provided navigation entry points for Team Management (/teams) and Coaching Programs (/coaches) without pulling forward Phase 6 full E2E journeys.',
    files: 'frontend/src/app/components/dashboards/player-home/player-home.html, app-routing-module.ts',
    reviewer: 'Team and coaching capability entry points surfaced.'
  },
  'P5-36': {
    status: 'PASS',
    evidence: 'Implemented COACH-only navigation in Header (Dashboard, Coaching Classes) and created presentable CoachDashboard shell.',
    files: 'frontend/src/app/components/header/header.html, dashboards/coach-dashboard/coach-dashboard.ts, coach-dashboard.html',
    reviewer: 'Coach navigation and role dashboard shell established.'
  },
  'P5-37': {
    status: 'PASS',
    evidence: 'Surfaced coach profile, specialization, and coaching classes via Coach service methods (getAllCoaches, getCoachingClassesByCoach, getAllCoachingClasses) linking to class details.',
    files: 'frontend/src/app/components/dashboards/coach-dashboard/coach-dashboard.ts, coach-dashboard.html, services/coach/coach.ts',
    reviewer: 'Coach capabilities surfaced using authentic backend contracts.'
  },
  'P5-38': {
    status: 'PASS',
    evidence: 'Verified Player/Coach isolation: Neither Player nor Coach can see Admin, Owner, or Manager navigation items; AuthGuard rejects unauthorized attempts to access management routes.',
    files: 'frontend/src/app/components/header/header.html, app-routing-module.ts, guards/auth-guard.ts',
    reviewer: 'Strict role isolation enforced for Player and Coach users.'
  },
  'P5-39': {
    status: 'PASS',
    evidence: 'Player and Coach shells adhere to shared layout standards, typography, spacing, responsive grid, and mobile collapse behavior.',
    files: 'frontend/src/app/components/dashboards/player-home/player-home.html, dashboards/coach-dashboard/coach-dashboard.html',
    reviewer: 'Usability and visual consistency verified across user roles.'
  },
  'P5-40': {
    status: 'PASS',
    evidence: 'Player/Coach checkpoint passed: npm run build completed with exit code 0. Clean compilation of Player and Coach shells and navigation.',
    files: 'npm run build',
    reviewer: 'Subphase 5D completed and verified.'
  }
};

data.forEach(r => {
  const id = r['Objective ID'];
  if (updates[id]) {
    r['Status'] = updates[id].status;
    r['Evidence / Verification Notes'] = updates[id].evidence;
    r['Files / Commands'] = updates[id].files;
    r['Reviewer Notes'] = updates[id].reviewer;
  }
});

const newWs = XLSX.utils.json_to_sheet(data);
wb.Sheets[wb.SheetNames[0]] = newWs;
XLSX.writeFile(wb, 'Phase_5_Subphase_Status_Tracker.xlsx');
console.log('Successfully updated Subphase 5D (P5-31..P5-40) in Phase_5_Subphase_Status_Tracker.xlsx');
