/**
 * Phase 6 Subphase 6B Comprehensive Real-Stack Browser E2E Verification Script
 * Covers P6-11 through P6-20
 * Stack: Angular (port 4200) -> Spring Boot (port 8080) -> MySQL (port 3306)
 * Uses native CDP over WebSocket via `node --experimental-websocket`
 */

const http = require('http');
const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');

const CHROME_PATH = "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";
const ARTIFACT_DIR = "C:\\Users\\user\\.gemini\\antigravity-ide\\brain\\9e56fc6d-0389-4285-ab0e-bf020cd596c9";
const SCRATCH_EVIDENCE_DIR = path.resolve(__dirname, 'evidence');

if (!fs.existsSync(SCRATCH_EVIDENCE_DIR)) {
  fs.mkdirSync(SCRATCH_EVIDENCE_DIR, { recursive: true });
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

  async captureScreenshot(filename) {
    const res = await this.send('Page.captureScreenshot', { format: 'png' });
    const buffer = Buffer.from(res.data, 'base64');
    
    // Save in artifact dir
    const artifactPath = path.join(ARTIFACT_DIR, filename);
    fs.writeFileSync(artifactPath, buffer);
    console.log(`Saved screenshot to artifact: ${artifactPath}`);

    // Save in scratch evidence
    const scratchPath = path.join(SCRATCH_EVIDENCE_DIR, filename);
    fs.writeFileSync(scratchPath, buffer);
  }

  async navigate(url) {
    await this.send('Page.navigate', { url });
    await sleep(2500);
  }

  async close() {
    if (this.ws) {
      this.ws.close();
    }
  }
}

async function runVerification() {
  console.log('=== Starting Phase 6 6B Real Stack Browser Verification ===');

  const chromeProcess = spawn(CHROME_PATH, [
    '--headless=new',
    '--remote-debugging-port=9222',
    '--disable-gpu',
    '--no-sandbox',
    '--disable-setuid-sandbox',
    '--window-size=1280,950'
  ]);

  await sleep(2500);

  let targets;
  try {
    targets = await httpGet('http://localhost:9222/json');
  } catch (err) {
    console.error('Failed to connect to Chrome port 9222', err);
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

  const results = [];

  try {
    // -------------------------------------------------------------
    // Step 1: Real Player Authentication (Spring Boot port 8080)
    // -------------------------------------------------------------
    console.log('\n--- Step 1: Real Player Authentication ---');
    await client.navigate('http://localhost:4200/login');
    await sleep(1500);

    const loginData = await client.eval(`
      (async () => {
        const res = await fetch('http://localhost:8080/api/auth/login', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            email: 'demo.player@turfmanagement.local',
            password: 'Password@123'
          })
        });
        const json = await res.json();
        if (json.token) {
          localStorage.setItem('currentUser', JSON.stringify(json));
          localStorage.setItem('token', json.token);
          return { success: true, user: json };
        }
        return { success: false, json };
      })()
    `);

    console.log('Login result:', loginData);
    results.push({ name: 'Authentication', pass: loginData.success, details: loginData.user });

    // -------------------------------------------------------------
    // Step 2: Navigate to Facility Detail /player/facilities/FAC909967
    // -------------------------------------------------------------
    console.log('\n--- Step 2: Navigate to Venue /player/facilities/FAC909967 Detail ---');
    await client.navigate('http://localhost:4200/player/facilities/FAC909967');
    await sleep(3500);

    const facilityTitle = await client.eval(`document.querySelector('h1')?.textContent || ''`);
    console.log('Venue title:', facilityTitle);

    // -------------------------------------------------------------
    // Step 3: Progressive Selection (P6-11: Sport, P6-12: Pitch)
    // -------------------------------------------------------------
    console.log('\n--- Step 3: Select Sport and Playing Area ---');
    const sportSelected = await client.eval(`
      (() => {
        const sportBtns = Array.from(document.querySelectorAll('.sport-pill-btn'));
        const footballBtn = sportBtns.find(b => b.textContent.includes('Football')) || sportBtns[0];
        if (footballBtn) {
          footballBtn.click();
          return { clicked: true, sportName: footballBtn.textContent.trim() };
        }
        return { clicked: false, availableCount: sportBtns.length };
      })()
    `);
    console.log('Sport selected:', sportSelected);
    await sleep(2000);

    const pitchSelected = await client.eval(`
      (() => {
        const areaCards = Array.from(document.querySelectorAll('.playing-area-card'));
        const mainPitch = areaCards.find(c => c.textContent.includes('Main Football Pitch')) || areaCards[0];
        if (mainPitch) {
          mainPitch.click();
          return { clicked: true, areaName: mainPitch.querySelector('strong')?.textContent.trim() };
        }
        return { clicked: false, availableCount: areaCards.length };
      })()
    `);
    console.log('Pitch selected:', pitchSelected);
    await sleep(2000);

    // -------------------------------------------------------------
    // Step 4: Select Date (P6-14) & Verify Schedule Timeline (P6-13)
    // -------------------------------------------------------------
    console.log('\n--- Step 4: Select Date 2026-09-15 & Verify Schedule Timeline ---');
    const dateSelected = await client.eval(`
      (() => {
        const dateInput = document.querySelector('input[type="date"]');
        if (dateInput) {
          dateInput.value = '2026-09-15';
          dateInput.dispatchEvent(new Event('input', { bubbles: true }));
          dateInput.dispatchEvent(new Event('change', { bubbles: true }));
          return { changed: true, date: dateInput.value };
        }
        return { changed: false };
      })()
    `);
    console.log('Date selected:', dateSelected);
    await sleep(2500);

    const timelineInfo = await client.eval(`
      (() => {
        const badges = Array.from(document.querySelectorAll('.schedule-timeline-container .badge')).map(b => b.textContent.trim());
        const openNote = document.querySelector('.schedule-timeline-container .text-success')?.textContent.trim();
        return {
          badgeCount: badges.length,
          badges: badges,
          openNote: openNote
        };
      })()
    `);
    console.log('Timeline state on 2026-09-15:', timelineInfo);

    // -------------------------------------------------------------
    // Step 5: Flexible Time Range Selection & Authoritative Pricing (P6-15, P6-17)
    // -------------------------------------------------------------
    console.log('\n--- Step 5: Configure Flexible Range (16:00 to 17:30 = 1.5 hrs) ---');
    const rangeConfig = await client.eval(`
      (() => {
        const selects = document.querySelectorAll('.time-range-card select');
        if (selects.length >= 2) {
          const startSelect = selects[0];
          const endSelect = selects[1];

          startSelect.value = '16:00';
          startSelect.dispatchEvent(new Event('change', { bubbles: true }));

          // Update end select value after start change
          setTimeout(() => {
            endSelect.value = '17:30';
            endSelect.dispatchEvent(new Event('change', { bubbles: true }));
          }, 300);

          return { configured: true, startVal: '16:00', endVal: '17:30' };
        }
        return { configured: false, selectCount: selects.length };
      })()
    `);
    console.log('Range configured:', rangeConfig);
    await sleep(1500);

    // Set endSelect to 17:30 explicitly to ensure change event processed
    await client.eval(`
      (() => {
        const selects = document.querySelectorAll('.time-range-card select');
        if (selects.length >= 2) {
          selects[1].value = '17:30';
          selects[1].dispatchEvent(new Event('change', { bubbles: true }));
        }
      })()
    `);
    await sleep(1000);

    const priceSummary = await client.eval(`
      (() => {
        const dur = document.querySelector('.duration-display')?.textContent.trim() || '';
        const total = document.querySelector('.price-summary strong.text-primary')?.textContent.trim() || '';
        const conflict = document.querySelector('.time-range-card .alert-danger')?.textContent?.trim() || null;
        return { duration: dur, total: total, conflict: conflict };
      })()
    `);
    console.log('Authoritative Price Summary in UI:', priceSummary);

    const p615Pass = (priceSummary.duration.includes('1 hr 30 mins') || priceSummary.duration.includes('1.5')) && priceSummary.total.includes('1,800');
    results.push({
      name: 'P6-15 & P6-17 Pricing and Duration Calculation',
      pass: p615Pass,
      details: priceSummary
    });

    // Capture screenshot of flexible booking configuration
    await client.captureScreenshot('07_flexible_booking_config.png');

    // -------------------------------------------------------------
    // Step 6: Create Truthful PENDING Booking (P6-16, P6-18)
    // -------------------------------------------------------------
    console.log('\n--- Step 6: Submit Booking and Verify PENDING Status ---');
    await client.eval(`
      (() => {
        const numInput = document.querySelector('input[type="number"]');
        if (numInput) {
          numInput.value = '4';
          numInput.dispatchEvent(new Event('input', { bubbles: true }));
          numInput.dispatchEvent(new Event('change', { bubbles: true }));
        }
      })()
    `);
    await sleep(500);

    const clickBookResult = await client.eval(`
      (() => {
        const bookBtn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Confirm & Book Session'));
        const err = document.querySelector('.alert-danger')?.textContent?.trim() || null;
        if (bookBtn && !bookBtn.disabled) {
          bookBtn.click();
          return { clicked: true, prevErr: err };
        }
        return { clicked: false, disabled: bookBtn ? bookBtn.disabled : null, prevErr: err };
      })()
    `);
    console.log('Click book button:', clickBookResult);

    // Wait for server booking creation
    await sleep(4000);

    const confirmationCard = await client.eval(`
      (() => {
        const card = document.querySelector('.confirmation-card');
        const errAlert = document.querySelector('.alert-danger')?.textContent?.trim();
        if (!card) return { exists: false, errorOnPage: errAlert };
        const text = card.textContent;
        const bookingId = card.querySelector('.font-monospace')?.textContent.trim();
        const status = card.querySelector('.badge.bg-warning')?.textContent.trim();
        const total = card.querySelector('.text-lime')?.textContent.trim();
        const duration = Array.from(card.querySelectorAll('.row.g-2 div')).find(d => d.textContent.includes('Duration'))?.nextElementSibling?.textContent?.trim();
        return {
          exists: true,
          bookingId: bookingId,
          status: status,
          total: total,
          duration: duration,
          fullText: text
        };
      })()
    `);
    console.log('Booking Confirmation Card:', confirmationCard);

    const p616Pass = confirmationCard && confirmationCard.status === 'PENDING' && confirmationCard.bookingId && confirmationCard.total.includes('1,800');
    results.push({
      name: 'P6-16 & P6-18 Truthful PENDING Booking Creation',
      pass: !!p616Pass,
      details: confirmationCard
    });

    // Capture screenshot of PENDING confirmation card
    await client.captureScreenshot('08_booking_pending_confirmation.png');

    // -------------------------------------------------------------
    // Step 7: Overlap Conflict Prevention Test (P6-19)
    // -------------------------------------------------------------
    console.log('\n--- Step 7: Test Overlap Conflict Prevention ---');
    // Click 'Book Another'
    await client.eval(`
      (() => {
        const bookAnotherBtn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Book Another'));
        if (bookAnotherBtn) bookAnotherBtn.click();
      })()
    `);
    await sleep(2000);

    // Re-select Sport and Pitch
    await client.eval(`
      (() => {
        const footballBtn = Array.from(document.querySelectorAll('.sport-pill-btn')).find(b => b.textContent.includes('Football'));
        if (footballBtn) footballBtn.click();
      })()
    `);
    await sleep(1500);

    await client.eval(`
      (() => {
        const mainPitch = Array.from(document.querySelectorAll('.playing-area-card')).find(c => c.textContent.includes('Main Football Pitch'));
        if (mainPitch) mainPitch.click();
      })()
    `);
    await sleep(1500);

    // Date 2026-09-15
    await client.eval(`
      (() => {
        const dateInput = document.querySelector('input[type="date"]');
        if (dateInput) {
          dateInput.value = '2026-09-15';
          dateInput.dispatchEvent(new Event('input', { bubbles: true }));
          dateInput.dispatchEvent(new Event('change', { bubbles: true }));
        }
      })()
    `);
    await sleep(2500);

    // Set overlapping time range 14:00 - 15:30 (overlaps with maintenance block 14:00 - 15:00!)
    await client.eval(`
      (() => {
        const selects = document.querySelectorAll('.time-range-card select');
        if (selects.length >= 2) {
          selects[0].value = '14:00';
          selects[0].dispatchEvent(new Event('change', { bubbles: true }));
          setTimeout(() => {
            selects[1].value = '15:30';
            selects[1].dispatchEvent(new Event('change', { bubbles: true }));
          }, 300);
        }
      })()
    `);
    await sleep(1500);

    await client.eval(`
      (() => {
        const selects = document.querySelectorAll('.time-range-card select');
        if (selects.length >= 2) {
          selects[1].value = '15:30';
          selects[1].dispatchEvent(new Event('change', { bubbles: true }));
        }
      })()
    `);
    await sleep(1000);

    const conflictState = await client.eval(`
      (() => {
        const conflictAlert = document.querySelector('.time-range-card .alert-danger');
        const bookBtn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Confirm & Book Session'));
        return {
          conflictMessage: conflictAlert ? conflictAlert.textContent.trim() : null,
          buttonDisabled: bookBtn ? bookBtn.disabled : null
        };
      })()
    `);
    console.log('Conflict State detected by client:', conflictState);

    const p619Pass = conflictState.conflictMessage && (conflictState.conflictMessage.includes('conflicts') || conflictState.conflictMessage.includes('maintenance')) && conflictState.buttonDisabled === true;
    results.push({
      name: 'P6-19 Overlap Conflict Detection and Disabling',
      pass: !!p619Pass,
      details: conflictState
    });

    // Capture screenshot of conflict alert
    await client.captureScreenshot('09_booking_conflict_prevention.png');

    // -------------------------------------------------------------
    // Step 8: Viewport Responsiveness Verification (P6-20)
    // -------------------------------------------------------------
    console.log('\n--- Step 8: Responsive Viewport Checks ---');
    const viewports = [
      { name: 'Desktop', width: 1280, height: 800, mobile: false },
      { name: 'Tablet', width: 768, height: 1024, mobile: false },
      { name: 'Mobile', width: 375, height: 667, mobile: true }
    ];

    for (const vp of viewports) {
      await client.setViewport(vp.width, vp.height, vp.mobile);
      await sleep(1000);

      const overflow = await client.eval(`
        (() => {
          const docEl = document.documentElement;
          const body = document.body;
          const scrollWidth = Math.max(docEl.scrollWidth, body.scrollWidth);
          const clientWidth = docEl.clientWidth;
          return {
            clientWidth: clientWidth,
            scrollWidth: scrollWidth,
            hasHorizontalOverflow: scrollWidth > clientWidth + 1
          };
        })()
      `);
      console.log(`Viewport ${vp.name} (${vp.width}x${vp.height}):`, overflow);

      if (vp.name === 'Mobile') {
        await client.captureScreenshot('10_booking_mobile_responsive.png');
      }

      results.push({
        name: `P6-20 Viewport Responsiveness ${vp.name}`,
        pass: !overflow.hasHorizontalOverflow,
        details: overflow
      });
    }

    console.log('\n=== All Phase 6 6B Browser E2E Tests Finished ===');
    console.table(results);

  } catch (error) {
    console.error('Test run error:', error);
  } finally {
    await client.close();
    chromeProcess.kill();
  }
}

runVerification();
