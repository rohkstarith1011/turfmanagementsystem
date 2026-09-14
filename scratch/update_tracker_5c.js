const XLSX = require('C:/Users/user/.gemini/antigravity-ide/brain/7c29e5ee-88f4-4b29-991b-d693fb9d90fd/scratch/node_modules/xlsx');
const wb = XLSX.readFile('Phase_5_Subphase_Status_Tracker.xlsx');
const ws = wb.Sheets[wb.SheetNames[0]];
const data = XLSX.utils.sheet_to_json(ws);

const updates = {
  'P5-21': {
    status: 'PASS',
    evidence: 'Implemented OWNER-only navigation in Header (Dashboard, My Facilities, Add Facility) guarded by hasRole(\'OWNER\').',
    files: 'frontend/src/app/components/header/header.html, header.ts',
    reviewer: 'Owner navigation isolated and mapped to authenticated owner scope.'
  },
  'P5-22': {
    status: 'PASS',
    evidence: 'Owner dashboard shell consumes authentic backend GET /api/turf-owner-dashboard/{ownerId} via TurfOwnerService.getDashboard() without metric fabrication.',
    files: 'frontend/src/app/components/dashboards/owner-dashboard/owner-dashboard.ts, services/turf-owner.ts',
    reviewer: 'Dashboard shell backed by authenticated owner profile resolution.'
  },
  'P5-23': {
    status: 'PASS',
    evidence: 'Surfaced actual backend owner metrics: todayBookings, upcomingBookings, occupancyRate, revenue, cancellationRate, customerRating, popularSports, and peakHours from TurfOwnerDashboardResponseDTO.',
    files: 'frontend/src/app/components/dashboards/owner-dashboard/owner-dashboard.html, models/owner.model.ts',
    reviewer: 'All displayed owner KPIs sourced directly from backend contract.'
  },
  'P5-24': {
    status: 'PASS',
    evidence: 'Surfaced owner facility summary table with status badges (ACTIVE, PENDING_APPROVAL, REJECTED, INACTIVE) via FacilityService.getFacilitiesByOwner(ownerId).',
    files: 'frontend/src/app/components/dashboards/owner-dashboard/owner-dashboard.html, services/facility.ts',
    reviewer: 'Owner-scoped facility status rendering verified.'
  },
  'P5-25': {
    status: 'PASS',
    evidence: 'Provided clean entry points for facility creation (/facilities/create), slot management (/facilities/:id/slots), image management (/facilities/:id/images), and AI pricing simulation without exceeding Phase 5 scope.',
    files: 'frontend/src/app/components/dashboards/owner-dashboard/owner-dashboard.html, app-routing-module.ts',
    reviewer: 'Owner management entry points established.'
  },
  'P5-26': {
    status: 'PASS',
    evidence: 'Implemented MANAGER-only navigation in Header (Operations, Assigned Facilities) guarded by hasRole(\'MANAGER\').',
    files: 'frontend/src/app/components/header/header.html, header.ts',
    reviewer: 'Manager navigation isolated from Owner navigation.'
  },
  'P5-27': {
    status: 'PASS',
    evidence: 'Created Manager operational dashboard shell backed by TurfManagerService.getManagerByUserId() and FacilityService.getFacilitiesByManager(managerId).',
    files: 'frontend/src/app/components/dashboards/manager-dashboard/manager-dashboard.ts, manager-dashboard.html',
    reviewer: 'Manager operational shell built using manager assignment scope.'
  },
  'P5-28': {
    status: 'PASS',
    evidence: 'Surfaced manager operational entry points for daily operations: slot management (/facilities/:id/slots), photo management (/facilities/:id/images), and AI demand forecasting.',
    files: 'frontend/src/app/components/dashboards/manager-dashboard/manager-dashboard.html',
    reviewer: 'Daily operational entry points surfaced cleanly without full Phase 7 E2E workflows.'
  },
  'P5-29': {
    status: 'PASS',
    evidence: 'Enforced Owner and Manager separation: Navigation strictly partitions owner and manager links; routes /owner-dashboard and /facilities/create require ROLE_OWNER, whereas /manager-dashboard requires ROLE_MANAGER; backend validates distinct identity/assignment scopes.',
    files: 'frontend/src/app/components/header/header.html, app-routing-module.ts, guards/auth-guard.ts',
    reviewer: 'Strict Owner vs Manager isolation verified at UI, route guard, and backend levels.'
  },
  'P5-30': {
    status: 'PASS',
    evidence: 'Owner/Manager checkpoint passed: npm run build completed with exit code 0. Distinct Owner and Manager dashboards and navigation verified.',
    files: 'npm run build',
    reviewer: 'Subphase 5C completed and verified.'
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
console.log('Successfully updated Subphase 5C (P5-21..P5-30) in Phase_5_Subphase_Status_Tracker.xlsx');
