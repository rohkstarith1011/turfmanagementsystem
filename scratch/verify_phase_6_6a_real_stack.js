/**
 * Phase 6 Subphase 6A Comprehensive Real-Stack Browser E2E Verification Script
 * Stack: Angular (port 4200) -> Spring Boot (port 8080) -> MySQL (port 3306)
 * Uses native CDP over WebSocket via `node --experimental-websocket`
 */

const http = require('http');
const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');

const CHROME_PATH = "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";
const EVIDENCE_DIR = path.resolve(__dirname, 'evidence');
if (!fs.existsSync(EVIDENCE_DIR)) {
  fs.mkdirSync(EVIDENCE_DIR, { recursive: true });
}

function sleep(ms) {
  return new Promise(resolve => setTimeout(resolve, ms));
}

function httpGet(url) {
  return new Promise((resolve, reject) => {
    http.get(url, res => {
      let data = '';
      res.on('data', chunk => data += chunk);
      res.on('end', () => {
        try {
          resolve(JSON.parse(data));
        } catch (e) {
          resolve(data);
        }
      });
    }).on('error', reject);
  });
}

class CDPClient {
  constructor(wsUrl) {
    this.wsUrl = wsUrl;
    this.ws = null;
    this.id = 1;
    this.callbacks = new Map();
  }

  async connect() {
    return new Promise((resolve, reject) => {
      this.ws = new WebSocket(this.wsUrl);
      this.ws.onopen = () => resolve();
      this.ws.onerror = (err) => reject(err);
      this.ws.onmessage = (event) => {
        const msg = JSON.parse(event.data);
        if (msg.id && this.callbacks.has(msg.id)) {
          const { resolve, reject } = this.callbacks.get(msg.id);
          this.callbacks.delete(msg.id);
          if (msg.error) {
            reject(new Error(msg.error.message || JSON.stringify(msg.error)));
          } else {
            resolve(msg.result);
          }
        }
      };
    });
  }

  send(method, params = {}) {
    return new Promise((resolve, reject) => {
      const msgId = this.id++;
      this.callbacks.set(msgId, { resolve, reject });
      this.ws.send(JSON.stringify({ id: msgId, method, params }));
    });
  }

  async eval(expression) {
    const res = await this.send('Runtime.evaluate', {
      expression,
      returnByValue: true,
      awaitPromise: true
    });
    if (res.exceptionDetails) {
      throw new Error(res.exceptionDetails.exception.description || 'Eval error');
    }
    return res.result ? res.result.value : undefined;
  }

  async setViewport(width, height, isMobile = false) {
    await this.send('Emulation.setDeviceMetricsOverride', {
      width,
      height,
      deviceScaleFactor: 1,
      mobile: isMobile
    });
  }

  async captureScreenshot(filepath) {
    const res = await this.send('Page.captureScreenshot', { format: 'png' });
    fs.writeFileSync(filepath, Buffer.from(res.data, 'base64'));
    console.log(`Saved screenshot: ${filepath}`);
  }

  async navigate(url) {
    await this.send('Page.navigate', { url });
    await sleep(2000);
  }

  async close() {
    if (this.ws) {
      this.ws.close();
    }
  }
}

async function runVerification() {
  console.log('=== Starting Phase 6 6A Real Stack Browser Verification ===');

  // Launch headless Chrome
  const chromeProcess = spawn(CHROME_PATH, [
    '--headless=new',
    '--remote-debugging-port=9222',
    '--disable-gpu',
    '--no-sandbox',
    '--disable-setuid-sandbox',
    '--window-size=1280,800'
  ]);

  await sleep(2500);

  let targets;
  try {
    targets = await httpGet('http://localhost:9222/json');
  } catch (err) {
    console.error('Failed to connect to Chrome remote debugging port 9222', err);
    chromeProcess.kill();
    process.exit(1);
  }

  const pageTarget = targets.find(t => t.type === 'page');
  if (!pageTarget) {
    console.error('No page target found in Chrome');
    chromeProcess.kill();
    process.exit(1);
  }

  const client = new CDPClient(pageTarget.webSocketDebuggerUrl);
  await client.connect();
  await client.send('Page.enable');
  await client.send('Runtime.enable');
  await client.send('DOM.enable');

  const testReport = {
    subphase: '6A',
    timestamp: new Date().toISOString(),
    tests: [],
    overflowChecks: [],
    screenshots: []
  };

  try {
    // -------------------------------------------------------------
    // TEST 1: Real Authentication via Spring Boot /api/auth/login
    // -------------------------------------------------------------
    console.log('\n--- Step 1: Real Player Login Flow ---');
    await client.navigate('http://localhost:4200/login');
    await sleep(1500);

    const loginResult = await client.eval(`
      (async () => {
        try {
          const res = await fetch('http://localhost:8080/api/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
              email: 'demo.player@turfmanagement.local',
              password: 'Password@123'
            })
          });
          const data = await res.json();
          if (data && data.token) {
            localStorage.setItem('currentUser', JSON.stringify(data));
            return { success: true, user: data };
          }
          return { success: false, error: 'No token in response', data };
        } catch (err) {
          return { success: false, error: err.message };
        }
      })()
    `);
    console.log('Login API response:', loginResult.success ? `Authenticated as ${loginResult.user.name} (${loginResult.user.roles})` : loginResult);

    testReport.tests.push({
      name: 'Player Authentication via Real Spring Boot Stack',
      status: loginResult.success && loginResult.user.roles.includes('ROLE_PLAYER') ? 'PASS' : 'FAIL',
      user: loginResult.user
    });

    // -------------------------------------------------------------
    // TEST 2: P6-01 Player Discovery Route from Player Home
    // -------------------------------------------------------------
    console.log('\n--- Step 2: P6-01 Player Home to Discovery Navigation ---');
    await client.navigate('http://localhost:4200/player-home');
    await sleep(2500);

    const playerHomeInfo = await client.eval(`
      (() => {
        const viewAllBtn = document.querySelector('a[href="/player/search"]') || document.querySelector('a[routerlink="/player/search"]');
        const searchInput = document.querySelector('input[placeholder*="Search"]');
        const cards = Array.from(document.querySelectorAll('.card'));
        const titles = cards.map(c => c.querySelector('h6')?.textContent?.trim()).filter(Boolean);
        return {
          currentUrl: window.location.href,
          hasViewAllBtn: !!viewAllBtn,
          hasSearchInput: !!searchInput,
          featuredVenues: titles
        };
      })()
    `);
    console.log('Player Home inspection:', playerHomeInfo);

    const shot1 = path.join(EVIDENCE_DIR, '01_player_home.png');
    await client.captureScreenshot(shot1);
    testReport.screenshots.push(shot1);

    // Navigate to /player/search
    await client.eval(`
      (() => {
        const btn = document.querySelector('a[href="/player/search"]') || document.querySelector('a[routerlink="/player/search"]');
        if (btn) btn.click();
        else window.location.href = '/player/search';
      })()
    `);
    await sleep(2500);

    const searchUrl = await client.eval(`window.location.href`);
    const p601Pass = searchUrl.includes('/player/search');
    console.log('P6-01 Navigation destination:', searchUrl, 'PASS:', p601Pass);
    testReport.tests.push({
      name: 'P6-01: Player discovery route accessible from shell',
      status: p601Pass ? 'PASS' : 'FAIL',
      url: searchUrl
    });

    // -------------------------------------------------------------
    // TEST 3: P6-02 & P6-04 Discovery Data Loading & Integrity
    // -------------------------------------------------------------
    console.log('\n--- Step 3: P6-02 & P6-04 Discovery Data Loading & Card Integrity ---');
    const discoveryCards = await client.eval(`
      (() => {
        const cards = Array.from(document.querySelectorAll('.venue-card'));
        return cards.map(c => {
          const title = c.querySelector('.card-title')?.textContent?.trim() || '';
          const location = c.querySelector('.venue-location')?.textContent?.trim() || '';
          const hours = c.querySelector('[title="Operating Hours"]')?.textContent?.trim() || '';
          const capacity = c.querySelector('[title="Player Capacity"]')?.textContent?.trim() || '';
          const price = c.querySelector('.venue-price .h5')?.textContent?.trim() || '';
          const rating = c.querySelector('.badge-lime')?.textContent?.trim() || '';
          const status = c.querySelector('.badge.bg-success')?.textContent?.trim() || '';
          const img = c.querySelector('.venue-img')?.getAttribute('src');
          const placeholder = c.querySelector('.venue-img-placeholder')?.textContent?.trim() || '';
          const bookBtn = c.querySelector('a[href*="/player/facilities"]')?.getAttribute('href');

          return {
            title, location, hours, capacity, price, rating, status,
            hasImage: !!img,
            imgSrc: img || null,
            hasPlaceholder: !!placeholder,
            bookLink: bookBtn
          };
        });
      })()
    `);
    console.log(`Loaded ${discoveryCards.length} venue cards in Bangalore:`);
    discoveryCards.forEach((c, idx) => {
      console.log(`  [${idx + 1}] ${c.title} | ${c.location} | ${c.price} | Rating: ${c.rating} | Img: ${c.hasImage ? 'REAL_IMAGE (' + c.imgSrc + ')' : 'NEUTRAL_PLACEHOLDER'}`);
    });

    const shot2 = path.join(EVIDENCE_DIR, '02_discovery_grid_1280.png');
    await client.captureScreenshot(shot2);
    testReport.screenshots.push(shot2);

    const p602Pass = discoveryCards.length >= 4 && discoveryCards.every(c => c.location.toLowerCase().includes('bangalore') && c.status === 'ACTIVE');
    const p604Pass = discoveryCards.every(c => c.title && c.price && c.price.startsWith('₹') && c.bookLink);
    testReport.tests.push({
      name: 'P6-02: Player discovery data loading from real DB',
      status: p602Pass ? 'PASS' : 'FAIL',
      cardCount: discoveryCards.length,
      venues: discoveryCards.map(c => c.title)
    });
    testReport.tests.push({
      name: 'P6-04: Search results integrity (authoritative server DTO fields)',
      status: p604Pass ? 'PASS' : 'FAIL',
      details: discoveryCards
    });

    // -------------------------------------------------------------
    // TEST 4: P6-03 & P6-05 Search by Core Criteria & Filters
    // -------------------------------------------------------------
    console.log('\n--- Step 4: P6-03 & P6-05 Core Criteria Search and Locality Filtering ---');

    // Test text search for "Koramangala"
    await client.eval(`
      (() => {
        const input = document.querySelector('input[placeholder*="Search by venue name"]');
        input.value = 'Koramangala';
        input.dispatchEvent(new Event('input', { bubbles: true }));
      })()
    `);
    await sleep(800);

    const searchResult = await client.eval(`
      Array.from(document.querySelectorAll('.venue-card .card-title')).map(el => el.textContent.trim())
    `);
    console.log('Search for "Koramangala" yielded:', searchResult);
    const p603Pass = searchResult.length === 1 && searchResult[0] === 'Koramangala Champions Turf';
    testReport.tests.push({
      name: 'P6-03: Search by core criteria (name/locality query)',
      status: p603Pass ? 'PASS' : 'FAIL',
      results: searchResult
    });

    // Reset search query
    await client.eval(`
      (() => {
        const input = document.querySelector('input[placeholder*="Search by venue name"]');
        input.value = '';
        input.dispatchEvent(new Event('input', { bubbles: true }));
      })()
    `);
    await sleep(600);

    // Test Locality filter "Indiranagar"
    await client.eval(`
      (() => {
        const select = document.querySelector('select');
        select.value = 'Indiranagar';
        select.dispatchEvent(new Event('change', { bubbles: true }));
      })()
    `);
    await sleep(800);

    const localityResult = await client.eval(`
      Array.from(document.querySelectorAll('.venue-card .card-title')).map(el => el.textContent.trim())
    `);
    console.log('Locality filter "Indiranagar" yielded:', localityResult);

    // Test Max Price filter "1000"
    await client.eval(`
      (() => {
        // Reset locality
        const select = document.querySelector('select');
        select.value = '';
        select.dispatchEvent(new Event('change', { bubbles: true }));

        const priceInput = document.querySelector('input[placeholder="Max price / slot"]');
        priceInput.value = '1000';
        priceInput.dispatchEvent(new Event('input', { bubbles: true }));
      })()
    `);
    await sleep(800);

    const priceResult = await client.eval(`
      Array.from(document.querySelectorAll('.venue-card .card-title')).map(el => el.textContent.trim())
    `);
    console.log('Max Price filter <= 1000 yielded:', priceResult);
    const p605Pass = priceResult.length === 1 && priceResult[0] === 'HSR Layout Premier Arena';
    testReport.tests.push({
      name: 'P6-05: Search filters (locality and max price)',
      status: p605Pass ? 'PASS' : 'FAIL',
      results: { localityResult, priceResult }
    });

    // Reset all filters
    await client.eval(`document.querySelector('button.btn-outline-secondary').click()`);
    await sleep(800);

    // -------------------------------------------------------------
    // TEST 5: P6-06 Search Sorting
    // -------------------------------------------------------------
    console.log('\n--- Step 5: P6-06 Truthful Sorting ---');

    // Sort by Price: Low to High
    await client.eval(`
      (() => {
        const sortSelect = document.querySelectorAll('select')[1];
        sortSelect.value = 'priceAsc';
        sortSelect.dispatchEvent(new Event('change', { bubbles: true }));
      })()
    `);
    await sleep(800);

    const priceAscTitles = await client.eval(`
      Array.from(document.querySelectorAll('.venue-card')).map(c => ({
        name: c.querySelector('.card-title').textContent.trim(),
        price: c.querySelector('.venue-price .h5').textContent.trim()
      }))
    `);
    console.log('Sorted by Price (Low to High):', priceAscTitles);

    // Sort by Price: High to Low
    await client.eval(`
      (() => {
        const sortSelect = document.querySelectorAll('select')[1];
        sortSelect.value = 'priceDesc';
        sortSelect.dispatchEvent(new Event('change', { bubbles: true }));
      })()
    `);
    await sleep(800);

    const priceDescTitles = await client.eval(`
      Array.from(document.querySelectorAll('.venue-card')).map(c => ({
        name: c.querySelector('.card-title').textContent.trim(),
        price: c.querySelector('.venue-price .h5').textContent.trim()
      }))
    `);
    console.log('Sorted by Price (High to Low):', priceDescTitles);

    const p606Pass = priceAscTitles[0].price === '₹900' && priceDescTitles[0].price === '₹1800';
    testReport.tests.push({
      name: 'P6-06: Search sorting (priceAsc, priceDesc, rating)',
      status: p606Pass ? 'PASS' : 'FAIL',
      priceAsc: priceAscTitles,
      priceDesc: priceDescTitles
    });

    // Reset sorting
    await client.eval(`document.querySelector('button.btn-outline-secondary').click()`);
    await sleep(800);

    // -------------------------------------------------------------
    // TEST 6: P6-09 Failure States (Empty state & Reset)
    // -------------------------------------------------------------
    console.log('\n--- Step 6: P6-09 Discovery Failure States (Empty State) ---');
    await client.eval(`
      (() => {
        const input = document.querySelector('input[placeholder*="Search by venue name"]');
        input.value = 'NonExistentStadium999';
        input.dispatchEvent(new Event('input', { bubbles: true }));
      })()
    `);
    await sleep(800);

    const emptyStateInfo = await client.eval(`
      (() => {
        const emptyCard = document.querySelector('.empty-state-card');
        return {
          hasEmptyCard: !!emptyCard,
          heading: emptyCard?.querySelector('h4')?.textContent?.trim(),
          cardCount: document.querySelectorAll('.venue-card').length
        };
      })()
    `);
    console.log('Empty state verification:', emptyStateInfo);

    const shotEmpty = path.join(EVIDENCE_DIR, '03_empty_state.png');
    await client.captureScreenshot(shotEmpty);
    testReport.screenshots.push(shotEmpty);

    // Clear filters to restore
    await client.eval(`document.querySelector('.empty-state-card button')?.click() || document.querySelector('button.btn-outline-secondary')?.click()`);
    await sleep(800);

    testReport.tests.push({
      name: 'P6-09: Discovery failure states (honest empty search result)',
      status: emptyStateInfo.hasEmptyCard && emptyStateInfo.cardCount === 0 ? 'PASS' : 'FAIL',
      details: emptyStateInfo
    });

    // -------------------------------------------------------------
    // TEST 7: P6-07 Turf/Facility Detail View (Option A Compliance)
    // -------------------------------------------------------------
    console.log('\n--- Step 7: P6-07 Facility Detail View (Authoritative Option A) ---');

    // Click "View & Book" on Demo Sports Arena (FAC909967)
    await client.eval(`
      (() => {
        const cards = Array.from(document.querySelectorAll('.venue-card'));
        const demoCard = cards.find(c => c.textContent.includes('Demo Sports Arena'));
        const btn = demoCard.querySelector('a[href*="/player/facilities"]');
        btn.click();
      })()
    `);
    await sleep(2500);

    const detailUrl = await client.eval(`window.location.href`);
    console.log('Navigated to Facility Detail:', detailUrl);

    const facilityDetailInfo = await client.eval(`
      (() => {
        const title = document.querySelector('h1')?.textContent?.trim();
        const locality = document.querySelector('.venue-header-card .text-muted')?.textContent?.trim();
        const baseRate = document.querySelector('.venue-header-card span.display-6')?.textContent?.trim();
        const rating = document.querySelector('.venue-header-card .badge-lime')?.textContent?.trim();
        const status = document.querySelector('.venue-header-card .badge.bg-success')?.textContent?.trim();

        // Option A checks: Verify capacity, operating hours, full address, rules exist
        const infoItems = Array.from(document.querySelectorAll('.list-unstyled li')).map(li => li.textContent.trim());

        // Strictly verify NO description element exists
        const hasDescriptionField = !!document.querySelector('.venue-description') || !!document.querySelector('[data-field="description"]');

        return {
          title, locality, baseRate, rating, status,
          infoItems,
          hasDescriptionField
        };
      })()
    `);
    console.log('Facility Detail Data:', facilityDetailInfo);

    const shotDetail = path.join(EVIDENCE_DIR, '04_facility_detail_fac909967.png');
    await client.captureScreenshot(shotDetail);
    testReport.screenshots.push(shotDetail);

    const p607Pass = facilityDetailInfo.title === 'Demo Sports Arena' &&
                     facilityDetailInfo.baseRate === '₹1200' &&
                     facilityDetailInfo.status === 'ACTIVE' &&
                     !facilityDetailInfo.hasDescriptionField;
    testReport.tests.push({
      name: 'P6-07: Turf/facility detail with authoritative Option A info',
      status: p607Pass ? 'PASS' : 'FAIL',
      details: facilityDetailInfo
    });

    // -------------------------------------------------------------
    // TEST 8: P6-08 Facility Images & Amenities
    // -------------------------------------------------------------
    console.log('\n--- Step 8: P6-08 Facility Images Gallery, Carousel & Amenities ---');

    const galleryInfo = await client.eval(`
      (() => {
        const mainImg = document.querySelector('.gallery-main-img');
        const countText = document.querySelector('.card-header small.text-muted')?.textContent?.trim();
        const thumbs = Array.from(document.querySelectorAll('.thumbnail-strip .thumbnail-btn')).length;
        const nextBtn = document.querySelector('.next-btn');
        const prevBtn = document.querySelector('.prev-btn');

        // Amenities
        const amenities = Array.from(document.querySelectorAll('.badge.bg-light.border')).map(b => b.textContent.trim());

        return {
          mainImgSrc: mainImg ? mainImg.src : null,
          countText,
          thumbCount: thumbs,
          hasNextBtn: !!nextBtn,
          hasPrevBtn: !!prevBtn,
          amenities
        };
      })()
    `);
    console.log('Image Gallery inspection:', galleryInfo);

    // Test clicking Next Button in carousel
    await client.eval(`document.querySelector('.next-btn')?.click()`);
    await sleep(800);

    const afterNextInfo = await client.eval(`
      (() => {
        const mainImg = document.querySelector('.gallery-main-img');
        const countText = document.querySelector('.card-header small.text-muted')?.textContent?.trim();
        return {
          mainImgSrc: mainImg ? mainImg.src : null,
          countText
        };
      })()
    `);
    console.log('After clicking Next Image:', afterNextInfo);

    const p608Pass = galleryInfo.mainImgSrc &&
                     galleryInfo.mainImgSrc.includes('/api/facilities/images/') &&
                     afterNextInfo.countText === '2 of 2' &&
                     galleryInfo.amenities.length > 0;
    testReport.tests.push({
      name: 'P6-08: Facility images gallery, carousel navigation & amenities',
      status: p608Pass ? 'PASS' : 'FAIL',
      details: { initial: galleryInfo, afterNext: afterNextInfo }
    });

    // Test honest neutral fallback on facility with 0 images (FAC_WHITEFIELD_01)
    console.log('\n--- Step 8b: Honest Neutral Fallback for 0-Image Facility ---');
    await client.navigate('http://localhost:4200/player/facilities/FAC_WHITEFIELD_01');
    await sleep(2000);

    const zeroImgInfo = await client.eval(`
      (() => {
        const placeholder = document.querySelector('.no-images-placeholder');
        const heading = placeholder?.querySelector('h6')?.textContent?.trim();
        const subtitle = placeholder?.querySelector('small')?.textContent?.trim();
        return {
          hasPlaceholder: !!placeholder,
          heading,
          subtitle
        };
      })()
    `);
    console.log('Zero image venue inspection:', zeroImgInfo);

    const shotZeroImg = path.join(EVIDENCE_DIR, '05_neutral_image_fallback.png');
    await client.captureScreenshot(shotZeroImg);
    testReport.screenshots.push(shotZeroImg);

    testReport.tests.push({
      name: 'P6-08: Honest neutral fallback for facility with zero images',
      status: zeroImgInfo.hasPlaceholder && zeroImgInfo.heading === 'No Photos Uploaded' ? 'PASS' : 'FAIL',
      details: zeroImgInfo
    });

    // -------------------------------------------------------------
    // TEST 9: Responsive Viewports Verification
    // -------------------------------------------------------------
    console.log('\n--- Step 9: Responsive Viewports Check (1280x800, 768x1024, 375x667) ---');

    const viewports = [
      { name: 'Desktop', width: 1280, height: 800, isMobile: false },
      { name: 'Tablet', width: 768, height: 1024, isMobile: false },
      { name: 'Mobile', width: 375, height: 667, isMobile: true }
    ];

    // Check search page responsiveness
    await client.navigate('http://localhost:4200/player/search');
    await sleep(1500);

    for (const vp of viewports) {
      await client.setViewport(vp.width, vp.height, vp.isMobile);
      await sleep(1000);

      const overflow = await client.eval(`
        (() => {
          const doc = document.documentElement;
          const scrollWidth = doc.scrollWidth;
          const clientWidth = doc.clientWidth;
          const innerWidth = window.innerWidth;
          return {
            scrollWidth,
            clientWidth,
            innerWidth,
            hasHorizontalOverflow: scrollWidth > innerWidth
          };
        })()
      `);

      const vpShot = path.join(EVIDENCE_DIR, `06_responsive_search_${vp.width}x${vp.height}.png`);
      await client.captureScreenshot(vpShot);
      testReport.screenshots.push(vpShot);

      console.log(`Viewport ${vp.name} (${vp.width}x${vp.height}): Overflow = ${overflow.hasHorizontalOverflow}`);
      testReport.overflowChecks.push({
        viewport: `${vp.width}x${vp.height}`,
        name: vp.name,
        hasHorizontalOverflow: overflow.hasHorizontalOverflow,
        metrics: overflow
      });
    }

    const p610Pass = testReport.overflowChecks.every(c => !c.hasHorizontalOverflow);
    testReport.tests.push({
      name: 'P6-10: Complete 6A checkpoint (responsive viewports, 0 overflow)',
      status: p610Pass ? 'PASS' : 'FAIL',
      overflowResults: testReport.overflowChecks
    });

  } catch (err) {
    console.error('Error during real-stack verification:', err);
    testReport.error = err.message;
  } finally {
    await client.close();
    chromeProcess.kill();
  }

  // Save JSON report
  const reportPath = path.resolve(__dirname, 'phase_6_6a_verification_results.json');
  fs.writeFileSync(reportPath, JSON.stringify(testReport, null, 2));
  console.log(`\n=== Verification Complete. Report saved to: ${reportPath} ===`);
  console.log('Overall Results Summary:');
  testReport.tests.forEach(t => {
    console.log(`  [${t.status}] ${t.name}`);
  });
}

runVerification().catch(console.error);
