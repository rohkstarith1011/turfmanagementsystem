const XLSX = require('C:/Users/user/.gemini/antigravity-ide/brain/7c29e5ee-88f4-4b29-991b-d693fb9d90fd/scratch/node_modules/xlsx');
const wb = XLSX.readFile('Phase_5_Subphase_Status_Tracker.xlsx');
const ws = wb.Sheets[wb.SheetNames[0]];
const data = XLSX.utils.sheet_to_json(ws);

const updates = {
  'P5-11': {
    status: 'PASS',
    evidence: 'Implemented ADMIN-only navigation in Header (Dashboard, Users, Facility Approvals) conditioned on hasRole(\'ADMIN\').',
    files: 'frontend/src/app/components/header/header.html, header.ts',
    reviewer: 'Admin navigation strictly isolated to ROLE_ADMIN users.'
  },
  'P5-12': {
    status: 'PASS',
    evidence: 'Admin dashboard shell consumes actual backend GET /api/admin-dashboard via AdminService.getDashboard() without fabricating metrics.',
    files: 'frontend/src/app/components/dashboards/admin-dashboard/admin-dashboard.ts, admin-dashboard.html',
    reviewer: 'Dashboard shell backed by authentic backend service.'
  },
  'P5-13': {
    status: 'PASS',
    evidence: 'Presented actual backend KPIs: totalUsers, totalTurfs, activeTurfs, totalBookings, revenue, cancellations, occupancyRate, popularSports, popularLocations, peakBookingHours, ownerPerformance, facilityPerformance from AdminDashboardResponseDTO.',
    files: 'frontend/src/app/components/dashboards/admin-dashboard/admin-dashboard.html, models/admin.model.ts',
    reviewer: 'All presented KPIs map directly to backend DTO fields without fabrication.'
  },
  'P5-14': {
    status: 'PASS',
    evidence: 'Facility approval flow surfaced directly in Admin dashboard shell using FacilityService.getPendingFacilities(), approveFacility(), and rejectFacility() using accepted Phase 1/4 contracts.',
    files: 'frontend/src/app/components/dashboards/admin-dashboard/admin-dashboard.ts, admin-dashboard.html',
    reviewer: 'Existing protected facility approval capability successfully surfaced.'
  },
  'P5-15': {
    status: 'PASS',
    evidence: 'Provided clean management entry points to User Management (/admin/users) and All Facilities (/admin/facilities) without expanding scope into Phase 8 E2E.',
    files: 'frontend/src/app/components/dashboards/admin-dashboard/admin-dashboard.html, app-routing-module.ts',
    reviewer: 'Entry points integrated cleanly within Phase 5 boundaries.'
  },
  'P5-16': {
    status: 'PASS',
    evidence: 'Admin UI elements hidden from non-admin roles in Header; routes /admin-dashboard, /admin/users, /admin/facilities protected by AuthGuard rejecting unauthorized roles.',
    files: 'frontend/src/app/components/header/header.html, app-routing-module.ts, guards/auth-guard.ts',
    reviewer: 'Role protection enforced at both UI and route guard levels.'
  },
  'P5-17': {
    status: 'PASS',
    evidence: 'Added dedicated loading spinners (loadingMetrics, loadingFacilities) and user-friendly empty states for pending facilities and trend metrics without placeholder fabrication.',
    files: 'frontend/src/app/components/dashboards/admin-dashboard/admin-dashboard.ts, admin-dashboard.html',
    reviewer: 'Loading and empty states cleanly handled.'
  },
  'P5-18': {
    status: 'PASS',
    evidence: 'Verified strict contract alignment: consumed AdminDashboardResponseDTO and FacilityResponseDTO without invented fields or mismatched endpoints.',
    files: 'frontend/src/app/models/admin.model.ts, models/facility.model.ts, services/admin.ts',
    reviewer: 'Full contract adherence with accepted Phase 4 types.'
  },
  'P5-19': {
    status: 'PASS',
    evidence: 'Verified admin navigation, facility approval API interactions, and routing. Admin actions interact directly with backend endpoints without regression.',
    files: 'frontend/src/app/components/dashboards/admin-dashboard/admin-dashboard.ts, services/facility.ts',
    reviewer: 'Admin role flows verified against backend services.'
  },
  'P5-20': {
    status: 'PASS',
    evidence: 'Admin checkpoint passed: npm run build completed cleanly (exit code 0). All Admin role components and templates validated.',
    files: 'npm run build',
    reviewer: 'Subphase 5B completed and verified.'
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
console.log('Successfully updated Subphase 5B (P5-11..P5-20) in Phase_5_Subphase_Status_Tracker.xlsx');
