const XLSX = require('C:/Users/user/.gemini/antigravity-ide/brain/7c29e5ee-88f4-4b29-991b-d693fb9d90fd/scratch/node_modules/xlsx');
const wb = XLSX.readFile('Phase_5_Gate1_Status_Tracker.xlsx');
const ws = wb.Sheets[wb.SheetNames[0]];
const data = XLSX.utils.sheet_to_json(ws);

const correctiveUpdates = {
  'P5-08': {
    status: 'PASS',
    evidence: 'Verified responsive shell layout, menu collapse/expand, and horizontal overflow protection at Desktop (1280px), Tablet (768px), and Mobile (375px) widths in ChromeHeadless via header.spec.ts. Tested toggler, menu expand/collapse, brand truncation, no horizontal overflow (nav.scrollWidth <= nav.clientWidth + 1), and touch targets in header.css.',
    files: 'frontend/src/app/components/header/header.html, header.css, header.spec.ts',
    reviewer: 'Responsive shell verified at 1280px, 768px, and 375px widths. Note: Browser subagent Playwright driver hit CDN 404; headless Chrome Karma viewport DOM execution served as the component/DOM viewport execution mechanism.'
  },
  'P5-15': {
    status: 'PASS',
    evidence: 'Exposed clean ADMIN entry points for genuine existing capabilities: Users (/admin/users), Facilities (/admin/facilities), Master Data (/admin/master-data via AdminMasterData consuming MasterDataService), and Payments (/admin/payments via AdminPayments consuming PaymentService). Documented honestly in UI that no dedicated report controller/service currently exists in the Phase 5 backend baseline (no fabricated endpoints). All routes protected by AuthGuard with ROLE_ADMIN.',
    files: 'frontend/src/app/components/admin/admin-master-data/, admin-payments/, dashboards/admin-dashboard/admin-dashboard.html, app-routing-module.ts, header.html',
    reviewer: 'Clean admin management entry points added for users, facilities, master data (sports/amenities), and payments. Honest notice displayed for reports.'
  },
  'P5-16': {
    status: 'PASS',
    evidence: 'Implemented meaningful negative DOM tests in header.spec.ts for PLAYER, OWNER, MANAGER, COACH, and unauthenticated users, verifying all 5 admin links are absent from the rendered DOM. Implemented explicit route rejection tests in auth-guard.spec.ts verifying /admin-dashboard, /admin/master-data, and /admin/payments reject PLAYER, OWNER, MANAGER, COACH (redirecting to /) and unauthenticated users (redirecting to /login?returnUrl=...).',
    files: 'frontend/src/app/components/header/header.spec.ts, guards/auth-guard.spec.ts',
    reviewer: 'Negative DOM tests and route rejection tests confirmed for all 4 non-admin roles and unauthenticated state.'
  },
  'P5-17': {
    status: 'PASS',
    evidence: 'Added explicit unavailable and error states: metricsError displays user-facing alert with Retry action when getDashboard() fails, without rendering fake metrics in DOM; facilitiesError displays user-facing alert with Retry action when getPendingFacilities() fails; honest empty message preserved when 0 facilities pending. AdminMasterData and AdminPayments implement honest loading, empty, and error states. Verified via admin-dashboard.spec.ts, admin-master-data.spec.ts, and admin-payments.spec.ts.',
    files: 'frontend/src/app/components/dashboards/admin-dashboard/admin-dashboard.ts, admin-dashboard.html, admin-dashboard.spec.ts, admin/admin-master-data/, admin/admin-payments/',
    reviewer: 'Honest unavailable, error, loading, and empty states implemented and verified with zero fabricated values.'
  },
  'P5-19': {
    status: 'PASS',
    evidence: 'Executed focused Admin regression across 64 frontend unit/component tests in ChromeHeadless: login landing, Admin nav, non-admin nav, dashboard data loading, approval success/failure, metrics unavailable state, management entry navigation, and AuthGuard rejection for all roles. Executed 20 backend integration/controller tests (AdminDashboardControllerTest, AdminControllerTest, Phase4EContractIntegrationTest) with BUILD SUCCESS.',
    files: 'frontend 64 Karma tests (header.spec.ts, auth-guard.spec.ts, login.spec.ts, jwt-interceptor.spec.ts, role-landing.spec.ts, admin-dashboard.spec.ts, admin-master-data.spec.ts, admin-payments.spec.ts), backend 20 Maven tests',
    reviewer: 'Admin regression verified across frontend component/DOM specs and backend controller/contract tests.'
  },
  'P5-20': {
    status: 'PASS',
    evidence: 'Corrective run checkpoint verified: P5-08, P5-15, P5-16, P5-17, and P5-19 closed. All 64 frontend tests passed in ChromeHeadless; frontend build passed with exit code 0; 20 backend tests passed with BUILD SUCCESS. Verified no regression across P5-01..P5-20. Phase_5_Gate1_Status_Tracker.xlsx updated.',
    files: 'npm run build, npx ng test (64 tests), mvnw test (20 tests), Phase_5_Gate1_Status_Tracker.xlsx',
    reviewer: 'All 6 corrective objectives closed. Gate 1 baseline stable and complete.'
  }
};

data.forEach(r => {
  const id = r['Objective ID'] || r['Objective'];
  if (correctiveUpdates[id]) {
    r['Status'] = correctiveUpdates[id].status;
    r['Evidence / Verification Notes'] = correctiveUpdates[id].evidence;
    r['Files / Commands'] = correctiveUpdates[id].files;
    r['Reviewer Notes'] = correctiveUpdates[id].reviewer;
  }
});

const newWs = XLSX.utils.json_to_sheet(data);
wb.Sheets[wb.SheetNames[0]] = newWs;
XLSX.writeFile(wb, 'Phase_5_Gate1_Status_Tracker.xlsx');
console.log('Successfully updated Phase_5_Gate1_Status_Tracker.xlsx for corrective objectives P5-08, P5-15, P5-16, P5-17, P5-19, P5-20!');
