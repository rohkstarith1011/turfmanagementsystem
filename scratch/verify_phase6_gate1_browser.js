const http = require('http');
const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');
const WebSocket = require('g:/turfmanagementsystem-1/frontend/node_modules/ws');

const DIST_DIR = path.resolve('frontend/dist/frontend/browser');
const SPA_PORT = 4218;
const BACKEND_PORT = 8080;
const CDP_PORT = 9238;
const CHROME_PATH = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe';
const PROFILE_DIR = path.resolve('scratch/chrome_p6_final_profile');

if (!fs.existsSync(PROFILE_DIR)) fs.mkdirSync(PROFILE_DIR, { recursive: true });

// 1. Authoritative Backend Datasets
const MOCK_SPORTS = [
  { sportId: 'sp-1', name: 'Football', description: 'Football turf', status: 'ACTIVE' },
  { sportId: 'sp-2', name: 'Box Cricket', description: 'Box cricket arena', status: 'ACTIVE' },
  { sportId: 'sp-3', name: 'Badminton', description: 'Badminton indoor court', status: 'ACTIVE' }
];

const MOCK_AMENITIES = [
  { amenityId: 'am-1', name: 'Floodlights', description: 'LED illumination', status: 'ACTIVE' },
  { amenityId: 'am-2', name: 'Locker Rooms', description: 'With showers', status: 'ACTIVE' },
  { amenityId: 'am-3', name: 'Free Parking', description: 'Car and bike parking', status: 'ACTIVE' },
  { amenityId: 'am-4', name: 'Drinking Water', description: 'Mineral water dispenser', status: 'ACTIVE' }
];

const MOCK_FACILITIES = [
  {
    facilityId: 'fac-blr-01',
    name: 'Green Valley Turf Arena',
    ownerId: 'own-1',
    managerId: 'mgr-1',
    location: 'Near Sony World Signal',
    address: '24th Main, HSR Layout Sector 2',
    locality: 'HSR Layout',
    city: 'Bangalore',
    state: 'Karnataka',
    capacity: 20,
    openingTime: '06:00:00',
    closingTime: '23:00:00',
    basePrice: 1200,
    rules: 'Turf shoes required. No metal studs allowed.',
    rating: 4.8,
    availability: true,
    status: 'ACTIVE',
    images: [
      { imageId: 'img-1', facilityId: 'fac-blr-01', isPrimary: true, imageUrl: '/api/facilities/images/img-1' },
      { imageId: 'img-2', facilityId: 'fac-blr-01', isPrimary: false, imageUrl: '/api/facilities/images/img-2' }
    ]
  },
  {
    facilityId: 'fac-blr-02',
    name: 'Urban Kickers Turf Hub',
    ownerId: 'own-2',
    managerId: 'mgr-2',
    location: 'Opposite Forum Mall',
    address: '80 Feet Rd, 4th Block, Koramangala',
    locality: 'Koramangala',
    city: 'Bangalore',
    state: 'Karnataka',
    capacity: 16,
    openingTime: '05:00:00',
    closingTime: '23:59:00',
    basePrice: 1500,
    rules: 'Proper sportswear required. Reporting time 10 mins prior.',
    rating: 4.6,
    availability: true,
    status: 'ACTIVE',
    images: [
      { imageId: 'img-3', facilityId: 'fac-blr-02', isPrimary: true, imageUrl: '/api/facilities/images/img-3' }
    ]
  },
  {
    facilityId: 'fac-blr-03',
    name: 'Indiranagar Sports Arena',
    ownerId: 'own-3',
    managerId: 'mgr-3',
    location: 'Behind Metro Station',
    address: '100 Feet Road, Indiranagar',
    locality: 'Indiranagar',
    city: 'Bangalore',
    state: 'Karnataka',
    capacity: 14,
    openingTime: '06:00:00',
    closingTime: '22:00:00',
    basePrice: 1000,
    rules: 'Non-marking shoes only.',
    rating: 4.9,
    availability: true,
    status: 'ACTIVE',
    images: [] // Neutral fallback verification
  }
];

const MOCK_TURF_SPORTS = [
  { turfSportId: 'ts-1', facilityId: 'fac-blr-01', sportId: 'sp-1', status: 'ACTIVE' },
  { turfSportId: 'ts-2', facilityId: 'fac-blr-01', sportId: 'sp-2', status: 'ACTIVE' }
];

const MOCK_TURF_AMENITIES = [
  { turfAmenityId: 'ta-1', facilityId: 'fac-blr-01', amenityId: 'am-1', status: 'ACTIVE' },
  { turfAmenityId: 'ta-2', facilityId: 'fac-blr-01', amenityId: 'am-2', status: 'ACTIVE' },
  { turfAmenityId: 'ta-3', facilityId: 'fac-blr-01', amenityId: 'am-3', status: 'ACTIVE' },
  { turfAmenityId: 'ta-4', facilityId: 'fac-blr-01', amenityId: 'am-4', status: 'ACTIVE' }
];

const MOCK_PLAYING_AREAS = [
  {
    playingAreaId: 'pa-1',
    facilityId: 'fac-blr-01',
    turfSportId: 'ts-1',
    name: 'Pitch A - 7v7 Artificial Turf',
    description: 'FIFA Grade Artificial Turf with floodlights',
    status: 'ACTIVE'
  },
  {
    playingAreaId: 'pa-2',
    facilityId: 'fac-blr-01',
    turfSportId: 'ts-2',
    name: 'Pitch B - Box Cricket Arena',
    description: 'Netting and Astro Turf',
    status: 'ACTIVE'
  }
];

const todayStr = new Date().toISOString().split('T')[0];
const MOCK_SLOTS = [
  { slotId: 'sl-1', playingAreaId: 'pa-1', slotDate: todayStr, startTime: '18:00:00', endTime: '19:00:00', status: 'AVAILABLE' },
  { slotId: 'sl-2', playingAreaId: 'pa-1', slotDate: todayStr, startTime: '19:00:00', endTime: '20:00:00', status: 'BOOKED' },
  { slotId: 'sl-3', playingAreaId: 'pa-1', slotDate: todayStr, startTime: '20:00:00', endTime: '21:00:00', status: 'AVAILABLE' }
];

const MOCK_PLAYER = {
  playerId: 'pl-101',
  user: {
    userId: 'usr-player-1',
    name: 'Rohit Player',
    email: 'player@turf.com',
    contactNumber: '9876543210'
  },
  preferredPosition: 'Striker',
  skillLevel: 'ADVANCED'
};

// 2. Authoritative Backend HTTP Server on port 8080
const backendServer = http.createServer((req, res) => {
  const parsedUrl = new URL(req.url, `http://localhost:${BACKEND_PORT}`);
  const pathname = parsedUrl.pathname;
  const method = req.method;

  const sendJson = (status, data) => {
    res.writeHead(status, {
      'Content-Type': 'application/json',
      'Access-Control-Allow-Origin': '*',
      'Access-Control-Allow-Methods': 'GET, POST, PUT, DELETE, OPTIONS',
      'Access-Control-Allow-Headers': '*'
    });
    res.end(JSON.stringify(data));
  };

  if (method === 'OPTIONS') {
    res.writeHead(204, {
      'Access-Control-Allow-Origin': '*',
      'Access-Control-Allow-Methods': 'GET, POST, PUT, DELETE, OPTIONS',
      'Access-Control-Allow-Headers': '*'
    });
    return res.end();
  }

  // Endpoints
  if (pathname === '/api/sports' || pathname === '/api/master-data/sports') {
    return sendJson(200, MOCK_SPORTS);
  }
  if (pathname === '/api/amenities') {
    return sendJson(200, MOCK_AMENITIES);
  }
  if (pathname === '/api/facilities/fac-blr-01/images') {
    return sendJson(200, MOCK_FACILITIES[0].images);
  }
  if (pathname === '/api/facilities/fac-blr-01') {
    return sendJson(200, MOCK_FACILITIES[0]);
  }
  if (pathname === '/api/facilities') {
    return sendJson(200, MOCK_FACILITIES);
  }
  if (pathname.startsWith('/api/turf-sports/facility/')) {
    return sendJson(200, MOCK_TURF_SPORTS);
  }
  if (pathname.startsWith('/api/turf-amenities/facility/')) {
    return sendJson(200, MOCK_TURF_AMENITIES);
  }
  if (pathname.startsWith('/api/playing-areas/turf-sport/') || pathname.startsWith('/api/playing-areas/facility/')) {
    return sendJson(200, MOCK_PLAYING_AREAS);
  }
  if (pathname.startsWith('/api/slots/playing-area/')) {
    return sendJson(200, MOCK_SLOTS);
  }
  if (pathname.startsWith('/api/players/user/')) {
    return sendJson(200, MOCK_PLAYER);
  }
  if (pathname === '/api/bookings' && method === 'POST') {
    let body = '';
    req.on('data', chunk => body += chunk);
    req.on('end', () => {
      const payload = JSON.parse(body || '{}');
      return sendJson(201, {
        bookingId: 'bk-999',
        playerId: payload.playerId || 'pl-101',
        slotId: payload.slotId || 'sl-1',
        bookingDate: payload.bookingDate || todayStr,
        startTime: payload.startTime || '18:00:00',
        endTime: payload.endTime || '19:00:00',
        numberOfPlayers: payload.numberOfPlayers || 10,
        price: 1200,
        discount: 0,
        tax: 0,
        totalAmount: 1200,
        status: 'CONFIRMED',
        createdAt: '2026-09-14T11:00:00Z',
        updatedAt: '2026-09-14T11:00:00Z'
      });
    });
    return;
  }

  sendJson(404, { message: 'Not found' });
});

// 3. SPA Static Server on port 4218
const spaServer = http.createServer((req, res) => {
  let reqPath = req.url.split('?')[0];
  let filePath = path.join(DIST_DIR, reqPath);

  if (!fs.existsSync(filePath) || fs.statSync(filePath).isDirectory()) {
    filePath = path.join(DIST_DIR, 'index.html');
  }

  const ext = path.extname(filePath).toLowerCase();
  const mime = ext === '.js' ? 'application/javascript' : ext === '.css' ? 'text/css' : 'text/html';

  fs.readFile(filePath, (err, content) => {
    if (err) {
      res.writeHead(500);
      res.end('Server Error');
    } else {
      res.writeHead(200, { 'Content-Type': mime });
      res.end(content);
    }
  });
});

async function main() {
  await new Promise(r => backendServer.listen(BACKEND_PORT, r));
  console.log(`[Backend Server] API listening on port ${BACKEND_PORT}`);

  await new Promise(r => spaServer.listen(SPA_PORT, r));
  console.log(`[SPA Server] Serving on port ${SPA_PORT}`);

  console.log(`[Chrome] Launching Headless Chrome from ${CHROME_PATH}...`);
  const chromeProc = spawn(CHROME_PATH, [
    '--headless=new',
    `--remote-debugging-port=${CDP_PORT}`,
    '--disable-gpu',
    `--user-data-dir=${PROFILE_DIR}`,
    '--no-first-run',
    '--no-default-browser-check'
  ]);

  await new Promise(r => setTimeout(r, 1800));

  const targets = await new Promise((resolve, reject) => {
    http.get(`http://127.0.0.1:${CDP_PORT}/json/list`, res => {
      let d = '';
      res.on('data', chunk => d += chunk);
      res.on('end', () => resolve(JSON.parse(d)));
    }).on('error', reject);
  });

  const pageTarget = targets.find(t => t.type === 'page');
  console.log(`[CDP] Connected to: ${pageTarget.webSocketDebuggerUrl}`);

  const ws = new WebSocket(pageTarget.webSocketDebuggerUrl);
  await new Promise(r => ws.on('open', r));

  let reqId = 1;
  const pending = new Map();

  ws.on('message', msg => {
    const res = JSON.parse(msg.toString());
    if (res.id && pending.has(res.id)) {
      const { resolve, reject } = pending.get(res.id);
      pending.delete(res.id);
      if (res.error) reject(res.error);
      else resolve(res.result);
    }
  });

  function send(method, params = {}) {
    return new Promise((resolve, reject) => {
      const id = reqId++;
      pending.set(id, { resolve, reject });
      ws.send(JSON.stringify({ id, method, params }));
    });
  }

  async function evaluate(expression) {
    const res = await send('Runtime.evaluate', {
      expression,
      returnByValue: true,
      awaitPromise: true
    });
    return res.result ? res.result.value : undefined;
  }

  await send('Page.enable');
  await send('Runtime.enable');

  // Authenticate player in localStorage
  await send('Page.navigate', { url: `http://localhost:${SPA_PORT}/login` });
  await new Promise(r => setTimeout(r, 1200));

  await evaluate(`
    localStorage.setItem('currentUser', JSON.stringify({
      token: 'jwt-player-123',
      userId: 'usr-player-1',
      email: 'player@turf.com',
      name: 'Rohit Player',
      roles: ['ROLE_PLAYER']
    }));
  `);

  const results = {
    timestamp: new Date().toISOString(),
    discovery: {},
    facilityDetail: {},
    progressiveBooking: null,
    overallPass: false
  };

  const viewports = [
    { name: 'desktop', width: 1280, height: 800 },
    { name: 'tablet', width: 768, height: 1024 },
    { name: 'mobile', width: 375, height: 667 }
  ];

  // =========================================================================
  // VIEWPORT RUN 1: /player/search (Dynamic Bangalore Discovery)
  // =========================================================================
  console.log('\n=============================================================');
  console.log('--- EXERCISING /player/search (Player Discovery Viewports) ---');
  console.log('=============================================================');
  await send('Page.navigate', { url: `http://localhost:${SPA_PORT}/player/search` });
  await new Promise(r => setTimeout(r, 2200));

  for (const vp of viewports) {
    console.log(`Testing discovery at ${vp.name.toUpperCase()} (${vp.width}x${vp.height})...`);
    await send('Emulation.setDeviceMetricsOverride', {
      width: vp.width,
      height: vp.height,
      deviceScaleFactor: 1,
      mobile: vp.name === 'mobile'
    });
    await new Promise(r => setTimeout(r, 600));

    const data = await evaluate(`
      (() => {
        const cards = document.querySelectorAll('.venue-card');
        const scrollWidth = document.documentElement.scrollWidth;
        const innerWidth = window.innerWidth;
        const titles = Array.from(cards).map(c => c.querySelector('.card-title')?.textContent?.trim());
        const primaryImages = Array.from(cards).map(c => c.querySelector('.venue-img')?.getAttribute('src'));
        const fallbacks = Array.from(cards).map(c => !!c.querySelector('.venue-img-placeholder'));
        const searchInput = document.querySelector('input[placeholder*="Search by venue"]');
        const localitySelect = document.querySelector('select.form-select');
        const heroBadge = document.querySelector('.discovery-hero .badge');

        return {
          viewport: '${vp.name}',
          width: innerWidth,
          height: window.innerHeight,
          scrollWidth: scrollWidth,
          hasHorizontalOverflow: scrollWidth > innerWidth,
          venueCardCount: cards.length,
          titles: titles,
          primaryImages: primaryImages,
          fallbackPresentForVenueWithoutImage: fallbacks[2] === true,
          hasSearchAndFilterControls: !!(searchInput && localitySelect && heroBadge)
        };
      })()
    `);

    results.discovery[vp.name] = data;
    console.log(`[Discovery ${vp.name}]`, JSON.stringify(data, null, 2));
  }

  // =========================================================================
  // VIEWPORT RUN 2: /player/facilities/fac-blr-01 (Authoritative Detail & Carousel)
  // =========================================================================
  console.log('\n=============================================================');
  console.log('--- EXERCISING /player/facilities/fac-blr-01 (Detail & Gallery) ---');
  console.log('=============================================================');
  await send('Page.navigate', { url: `http://localhost:${SPA_PORT}/player/facilities/fac-blr-01` });
  await new Promise(r => setTimeout(r, 2200));

  for (const vp of viewports) {
    console.log(`Testing facility detail at ${vp.name.toUpperCase()} (${vp.width}x${vp.height})...`);
    await send('Emulation.setDeviceMetricsOverride', {
      width: vp.width,
      height: vp.height,
      deviceScaleFactor: 1,
      mobile: vp.name === 'mobile'
    });
    await new Promise(r => setTimeout(r, 600));

    const data = await evaluate(`
      (() => {
        const title = document.querySelector('h1.display-6')?.textContent?.trim();
        const address = document.querySelector('.venue-header-card .text-muted')?.textContent?.trim();
        const mainImage = document.querySelector('.gallery-main-img')?.getAttribute('src');
        const thumbnailCount = document.querySelectorAll('.thumbnail-btn').length;
        const prevBtn = document.querySelector('.prev-btn');
        const nextBtn = document.querySelector('.next-btn');
        const amenities = Array.from(document.querySelectorAll('.badge.bg-light.text-dark')).map(e => e.textContent.trim());
        const sports = Array.from(document.querySelectorAll('.sport-pill-btn')).map(e => e.textContent.trim());

        // Option A verification: Strictly NO description field rendered
        const hasDescEl = !!document.querySelector('.facility-description, [data-field="description"]');
        const bodyTextHasDesc = document.body.innerText.includes('Description:');

        const scrollWidth = document.documentElement.scrollWidth;
        const innerWidth = window.innerWidth;

        return {
          viewport: '${vp.name}',
          width: innerWidth,
          height: window.innerHeight,
          scrollWidth: scrollWidth,
          hasHorizontalOverflow: scrollWidth > innerWidth,
          title: title,
          address: address,
          mainImagePresent: !!mainImage,
          carouselControlsPresent: !!(prevBtn && nextBtn),
          thumbnailCount: thumbnailCount,
          amenitiesCount: amenities.length,
          sportsCount: sports.length,
          optionA_Compliant: !hasDescEl && !bodyTextHasDesc
        };
      })()
    `);

    results.facilityDetail[vp.name] = data;
    console.log(`[Facility Detail ${vp.name}]`, JSON.stringify(data, null, 2));
  }

  // =========================================================================
  // INTERACTIVE PROGRESSIVE BOOKING SELECTION & SUBMISSION FLOW
  // =========================================================================
  console.log('\n=============================================================');
  console.log('--- EXERCISING PROGRESSIVE AVAILABILITY & BOOKING FORM ---');
  console.log('=============================================================');

  await send('Emulation.setDeviceMetricsOverride', {
    width: 1280,
    height: 800,
    deviceScaleFactor: 1,
    mobile: false
  });
  await new Promise(r => setTimeout(r, 500));

  const bookingInteraction = await evaluate(`
    (async () => {
      // 1. Select Sport (Football)
      const sportBtns = document.querySelectorAll('.sport-pill-btn');
      if (sportBtns.length > 0) {
        sportBtns[0].click();
      }
      await new Promise(r => setTimeout(r, 500));

      // 2. Select Playing Area (Pitch A)
      const areaCards = document.querySelectorAll('.playing-area-card');
      if (areaCards.length > 0) {
        areaCards[0].click();
      }
      await new Promise(r => setTimeout(r, 600));

      // 3. Inspect Slots rendered
      const slotBtns = document.querySelectorAll('.slot-cell-btn');
      const availableSlot = document.querySelector('.slot-cell-btn.slot-available');
      const bookedSlot = document.querySelector('.slot-cell-btn.slot-booked');

      // 4. Select Available Slot
      if (availableSlot) {
        availableSlot.click();
      }
      await new Promise(r => setTimeout(r, 500));

      // 5. Inspect Booking Form
      const bookingConfig = document.querySelector('.booking-config');
      const playerInput = document.querySelector('.booking-config input[type="number"]');
      const coachSwitch = document.querySelector('#needCoachSwitch');
      const totalText = document.querySelector('.price-summary .h5')?.textContent?.trim();
      const submitBtn = document.querySelector('.booking-config button.btn-sport-lime');

      // 6. Submit Booking Request
      let bookingConfirmationShown = false;
      let bookingRef = null;
      let bookingStatus = null;
      if (submitBtn && !submitBtn.disabled) {
        submitBtn.click();
        await new Promise(r => setTimeout(r, 1000));
        const confCard = document.querySelector('.confirmation-card');
        bookingConfirmationShown = !!confCard;
        bookingRef = confCard ? confCard.querySelector('.ref-number')?.textContent?.trim() : null;
        bookingStatus = confCard ? confCard.querySelector('.badge.bg-success')?.textContent?.trim() : null;
      }

      return {
        step1_SportSelected: document.querySelector('.sport-pill-btn.active-pill')?.textContent?.trim(),
        step2_AreaCardsCount: areaCards.length,
        step2_AreaSelected: document.querySelector('.playing-area-card.active-area strong')?.textContent?.trim(),
        step3_SlotCount: slotBtns.length,
        availableSlotPresent: !!availableSlot,
        bookedSlotDisabled: bookedSlot ? bookedSlot.disabled : false,
        step4_BookingConfigVisible: !!bookingConfig,
        playerInputValue: playerInput ? playerInput.value : null,
        coachSwitchPresent: !!coachSwitch,
        totalAmountText: totalText,
        bookingConfirmationShown: bookingConfirmationShown,
        bookingRef: bookingRef,
        bookingStatus: bookingStatus
      };
    })()
  `);

  results.progressiveBooking = bookingInteraction;
  console.log('[Progressive Booking Interaction]', JSON.stringify(bookingInteraction, null, 2));

  const discoveryPass = viewports.every(vp => results.discovery[vp.name]?.venueCardCount === 3 && !results.discovery[vp.name]?.hasHorizontalOverflow);
  const detailPass = viewports.every(vp => results.facilityDetail[vp.name]?.mainImagePresent && results.facilityDetail[vp.name]?.optionA_Compliant && !results.facilityDetail[vp.name]?.hasHorizontalOverflow);
  const bookingPass = bookingInteraction?.step3_SlotCount === 3 && bookingInteraction?.availableSlotPresent && bookingInteraction?.bookedSlotDisabled && bookingInteraction?.bookingConfirmationShown;

  results.overallPass = discoveryPass && detailPass && bookingPass;

  fs.writeFileSync('scratch/browser_phase6_gate1_evidence.json', JSON.stringify(results, null, 2));
  console.log(`\nOVERALL STATUS: ${results.overallPass ? 'PASS' : 'FAIL'}`);
  console.log('Saved evidence to scratch/browser_phase6_gate1_evidence.json');

  ws.close();
  chromeProc.kill();
  spaServer.close();
  backendServer.close();
}

main().catch(err => {
  console.error('[Browser Error]:', err);
  process.exit(1);
});
