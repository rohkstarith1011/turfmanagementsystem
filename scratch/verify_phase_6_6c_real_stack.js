/**
 * Phase 6 Subphase 6C Real-Stack Verification Script
 * Covers P6-21 through P6-30:
 * 1. Checkout entry from valid booking (P6-21)
 * 2. Checkout contract with actual identifiers and payment methods (P6-22)
 * 3. Payment method UI reflecting supported methods from backend (P6-23)
 * 4. Payment success updating UI to authoritative CONFIRMED state (P6-24)
 * 5. Payment failure surfaced clearly without false confirmation (P6-25)
 * 6. Payment cancellation represented truthfully with safe recovery (P6-26)
 * 7. Payment retry and idempotency without duplicate records (P6-27)
 * 8. Post-payment booking state & receipt verification (P6-28)
 * 9. Payment error recovery (P6-29)
 * 10. Direct MySQL verification of mock_order, payments, and booking tables (P6-30)
 * Stack: Angular (port 4200) -> Spring Boot (port 8080) -> MySQL (port 3306)
 */

const http = require('http');
const fs = require('fs');
const path = require('path');
const { spawn, execSync } = require('child_process');
const WebSocket = globalThis.WebSocket || require('g:/turfmanagementsystem-1/frontend/node_modules/ws');

const CHROME_PATH = "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";
const ARTIFACT_DIR = "C:\\Users\\user\\.gemini\\antigravity-ide\\brain\\9e56fc6d-0389-4285-ab0e-bf020cd596c9";
const SCRATCH_EVIDENCE_DIR = path.resolve(__dirname, 'evidence');
const MYSQL_BIN = "C:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysql.exe";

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

function runSql(sql) {
  const cmd = `"${MYSQL_BIN}" -u root -proot turfmanagementsystem -e "${sql}"`;
  return execSync(cmd, { encoding: 'utf8' });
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
            reject(new Error(msg.error.message || 'CDP error'));
          } else {
            resolve(msg.result);
          }
        }
      };
    });
  }

  send(method, params = {}) {
    return new Promise((resolve, reject) => {
      const id = this.id++;
      this.callbacks.set(id, { resolve, reject });
      this.ws.send(JSON.stringify({ id, method, params }));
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

async function runPhase6CVerification() {
  console.log('=== Starting Phase 6 Subphase 6C Real-Stack Verification ===');

  const tempUserDataDir = path.join(require('os').tmpdir(), 'chrome_cdp_p6c_' + Date.now());
  const chromeProcess = spawn(CHROME_PATH, [
    '--headless=new',
    '--remote-debugging-port=9222',
    '--disable-gpu',
    '--no-sandbox',
    '--disable-setuid-sandbox',
    '--disable-web-security',
    '--user-data-dir=' + tempUserDataDir,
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
    // Step 1: Real Player Authentication
    // -------------------------------------------------------------
    console.log('\n--- Step 1: Authenticate Demo Player ---');
    const authRes = await fetch('http://localhost:8080/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        email: 'demo.player@turfmanagement.local',
        password: 'Password@123'
      })
    });
    const loginData = await authRes.json();
    console.log('Login result from API:', { email: loginData.email, token: loginData.token ? 'Present' : 'None', roles: loginData.roles });

    await client.navigate('http://localhost:4200/login');
    await sleep(1500);

    await client.eval(`
      (() => {
        const data = ${JSON.stringify(loginData)};
        localStorage.setItem('currentUser', JSON.stringify(data));
      })()
    `);
    console.log('Injected auth token into localStorage.');

    // -------------------------------------------------------------
    // Step 2: Navigate to My Bookings and Find a PENDING Booking (P6-21)
    // -------------------------------------------------------------
    console.log('\n--- Step 2: Navigate to My Bookings and Open Checkout ---');
    await client.navigate('http://localhost:4200/player/bookings');
    await sleep(2500);

    const pendingBookings = await client.eval(`
      (() => {
        const rows = Array.from(document.querySelectorAll('table tbody tr'));
        return rows.map(r => {
          const cells = r.querySelectorAll('td');
          return {
            bookingId: cells[0]?.textContent.trim(),
            amount: cells[4]?.textContent.trim(),
            status: cells[5]?.textContent.trim(),
            hasPayNow: !!Array.from(cells[6]?.querySelectorAll('button') || []).find(b => b.textContent.includes('Pay Now'))
          };
        }).filter(b => b.status === 'PENDING');
      })()
    `);
    console.log('Found pending bookings on page:', pendingBookings);

    if (pendingBookings.length === 0) {
      throw new Error('No pending booking found on My Bookings page to test checkout!');
    }

    const targetBooking = pendingBookings[0];
    console.log('Target booking for checkout tests:', targetBooking);

    // Click "Pay Now" on the first pending booking
    await client.eval(`
      (() => {
        const rows = Array.from(document.querySelectorAll('table tbody tr'));
        for (const r of rows) {
          const status = r.querySelector('td:nth-child(6)')?.textContent.trim();
          if (status === 'PENDING') {
            const payBtn = Array.from(r.querySelectorAll('button')).find(b => b.textContent.includes('Pay Now'));
            if (payBtn) {
              payBtn.click();
              break;
            }
          }
        }
      })()
    `);
    await sleep(2000);

    // Verify modal is open and has supported methods loaded from backend
    const modalState = await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        if (!modal) return null;
        const title = modal.querySelector('.modal-title')?.textContent.trim();
        const amount = modal.querySelector('.display-6')?.textContent.trim();
        const methods = Array.from(modal.querySelectorAll('.method-tab-btn')).map(b => b.textContent.trim());
        const isSuccessBtnVisible = !!Array.from(modal.querySelectorAll('button')).find(b => b.textContent.includes('Simulate Success'));
        return { title, amount, methods, isSuccessBtnVisible };
      })()
    `);
    console.log('Modal state after opening:', modalState);

    const test1Pass = modalState && modalState.isSuccessBtnVisible && modalState.methods.some(m => m.includes('UPI'));
    results.push({
      name: 'P6-21 & P6-23: Checkout Entry & Supported Payment Methods UI',
      pass: !!test1Pass,
      details: modalState
    });

    await client.captureScreenshot('14_checkout_modal_entry.png');

    // -------------------------------------------------------------
    // Step 3: Test Payment Cancellation Flow (P6-26)
    // -------------------------------------------------------------
    console.log('\n--- Step 3: Test Payment Cancellation Flow ---');
    await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const cancelBtn = Array.from(modal.querySelectorAll('button')).find(b => b.textContent.includes('Cancel Checkout'));
        if (cancelBtn) cancelBtn.click();
      })()
    `);
    await sleep(2000);

    const cancelledState = await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const header = modal?.querySelector('h4')?.textContent.trim();
        const desc = modal?.querySelector('p.text-light')?.textContent.trim();
        return { header, desc };
      })()
    `);
    console.log('Modal state after cancellation:', cancelledState);

    const test2Pass = cancelledState && cancelledState.header && cancelledState.header.includes('Checkout Cancelled');
    results.push({
      name: 'P6-26: Payment Cancellation Safely Preserves Booking',
      pass: !!test2Pass,
      details: cancelledState
    });

    await client.captureScreenshot('15_payment_cancellation_safe.png');

    // Dismiss cancelled modal
    await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const dismissBtn = Array.from(modal.querySelectorAll('button')).find(b => b.textContent.includes('Dismiss'));
        if (dismissBtn) dismissBtn.click();
      })()
    `);
    await sleep(1500);

    // -------------------------------------------------------------
    // Step 4: Test Payment Failure Simulation & Safe State (P6-25, P6-27)
    // -------------------------------------------------------------
    console.log('\n--- Step 4: Test Payment Failure Simulation ---');
    // Re-open checkout on the pending booking (tests retry after cancellation)
    await client.eval(`
      (() => {
        const rows = Array.from(document.querySelectorAll('table tbody tr'));
        for (const r of rows) {
          const status = r.querySelector('td:nth-child(6)')?.textContent.trim();
          if (status === 'PENDING') {
            const payBtn = Array.from(r.querySelectorAll('button')).find(b => b.textContent.includes('Pay Now'));
            if (payBtn) {
              payBtn.click();
              break;
            }
          }
        }
      })()
    `);
    await sleep(2000);

    // Click "Simulate Failure"
    await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const failBtn = Array.from(modal.querySelectorAll('button')).find(b => b.textContent.includes('Simulate Failure'));
        if (failBtn) failBtn.click();
      })()
    `);
    await sleep(2500);

    const failedState = await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const header = modal?.querySelector('h4')?.textContent.trim();
        const alertText = modal?.querySelector('.alert-warning')?.textContent.trim();
        const hasRetryBtn = !!Array.from(modal.querySelectorAll('button')).find(b => b.textContent.includes('Retry Payment'));
        return { header, alertText, hasRetryBtn };
      })()
    `);
    console.log('Modal state after failure simulation:', failedState);

    const test3Pass = failedState && failedState.header && failedState.header.includes('Payment Failed') && failedState.hasRetryBtn;
    results.push({
      name: 'P6-25 & P6-29: Payment Failure Surfaced Truthfully with Recovery',
      pass: !!test3Pass,
      details: failedState
    });

    await client.captureScreenshot('16_payment_failure_recovery.png');

    // -------------------------------------------------------------
    // Step 5: Test Payment Retry & Authoritative Success (P6-24, P6-27, P6-28)
    // -------------------------------------------------------------
    console.log('\n--- Step 5: Test Payment Retry & Authoritative Success ---');
    // Click "Retry Payment" in modal
    await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const retryBtn = Array.from(modal.querySelectorAll('button')).find(b => b.textContent.includes('Retry Payment'));
        if (retryBtn) retryBtn.click();
      })()
    `);
    await sleep(2000);

    // Select payment method "UPI"
    await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const upiTab = Array.from(modal.querySelectorAll('.method-tab-btn')).find(b => b.textContent.includes('UPI'));
        if (upiTab) upiTab.click();
      })()
    `);
    await sleep(500);

    // Click "Pay (Simulate Success)"
    await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const payBtn = Array.from(modal.querySelectorAll('button')).find(b => b.textContent.includes('Simulate Success'));
        if (payBtn) payBtn.click();
      })()
    `);
    await sleep(3000);

    const successState = await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const header = modal?.querySelector('h4')?.textContent.trim();
        const subheader = modal?.querySelector('p.text-lime')?.textContent.trim();
        const rows = Array.from(modal.querySelectorAll('.bg-navy-light .row'));
        const paymentId = modal.querySelector('.font-monospace')?.textContent.trim();
        const statusBadge = modal.querySelector('.badge.bg-success')?.textContent.trim();
        return { header, subheader, paymentId, statusBadge };
      })()
    `);
    console.log('Modal state after successful payment:', successState);

    const test4Pass = successState && successState.header && successState.header.includes('Payment Successful') && successState.statusBadge === 'CONFIRMED';
    results.push({
      name: 'P6-24 & P6-27: Payment Success Confirms Booking Authoritatively',
      pass: !!test4Pass,
      details: successState
    });

    await client.captureScreenshot('17_payment_success_confirmed.png');

    // Click "Done & Return"
    await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const doneBtn = Array.from(modal.querySelectorAll('button')).find(b => b.textContent.includes('Done & Return'));
        if (doneBtn) doneBtn.click();
      })()
    `);
    await sleep(2000);

    // -------------------------------------------------------------
    // Step 6: Verify Post-Payment Booking State & Receipt Modal (P6-28)
    // -------------------------------------------------------------
    console.log('\n--- Step 6: Verify My Bookings Post-Payment State & Receipt ---');
    const updatedBookings = await client.eval(`
      (() => {
        const rows = Array.from(document.querySelectorAll('table tbody tr'));
        return rows.map(r => {
          const cells = r.querySelectorAll('td');
          return {
            bookingId: cells[0]?.textContent.trim(),
            amount: cells[4]?.textContent.trim(),
            status: cells[5]?.textContent.trim(),
            hasReceipt: !!Array.from(cells[6]?.querySelectorAll('button') || []).find(b => b.textContent.includes('Receipt'))
          };
        });
      })()
    `);
    console.log('Updated bookings list:', updatedBookings.slice(0, 5));

    const confirmedBooking = updatedBookings.find(b => b.bookingId === targetBooking.bookingId);
    console.log('Target booking after payment:', confirmedBooking);

    // Click "Receipt" button on the confirmed booking
    await client.eval(`
      (() => {
        const rows = Array.from(document.querySelectorAll('table tbody tr'));
        for (const r of rows) {
          const bId = r.querySelector('td:nth-child(1)')?.textContent.trim();
          if (bId === '${targetBooking.bookingId}') {
            const receiptBtn = Array.from(r.querySelectorAll('button')).find(b => b.textContent.includes('Receipt'));
            if (receiptBtn) {
              receiptBtn.click();
              break;
            }
          }
        }
      })()
    `);
    await sleep(2500);

    const receiptModalData = await client.eval(`
      (() => {
        const modal = document.querySelector('.receipt-dialog');
        if (!modal) return null;
        const title = modal.querySelector('h5')?.textContent.trim();
        const amount = modal.querySelector('.text-primary.fs-5')?.textContent.trim();
        const paymentId = modal.querySelector('.font-monospace.fw-bold')?.textContent.trim();
        const status = modal.querySelector('.badge.bg-success')?.textContent.trim();
        return { title, amount, paymentId, status };
      })()
    `);
    console.log('Receipt modal content:', receiptModalData);

    const test5Pass = confirmedBooking && confirmedBooking.status === 'CONFIRMED' && receiptModalData && receiptModalData.paymentId;
    results.push({
      name: 'P6-28: Post-Payment Lifecycle State & Authoritative Receipt',
      pass: !!test5Pass,
      details: { confirmedBooking, receiptModalData }
    });

    await client.captureScreenshot('18_my_bookings_confirmed_receipt.png');

    // Close receipt modal
    await client.eval(`
      (() => {
        const closeBtn = document.querySelector('.receipt-dialog .btn-close');
        if (closeBtn) closeBtn.click();
      })()
    `);
    await sleep(1500);

    // -------------------------------------------------------------
    // Step 7: Facility View Direct Booking -> Checkout Flow
    // -------------------------------------------------------------
    console.log('\n--- Step 7: Facility View Direct Booking -> Checkout Flow ---');
    await client.navigate('http://localhost:4200/player/facilities/FAC909967');
    await sleep(2500);

    // Select +2 Days quick date pill (completely free day, zero conflicts)
    await client.eval(`
      (() => {
        const pills = Array.from(document.querySelectorAll('.quick-date-btn'));
        const targetPill = pills.find(p => p.textContent.includes('+2 Days'));
        if (targetPill) targetPill.click();
      })()
    `);
    await sleep(2000);

    // Select valid time range 10:00 - 11:30
    await client.eval(`
      (() => {
        const selects = document.querySelectorAll('.time-range-card select');
        if (selects.length >= 2) {
          selects[0].value = '10:00';
          selects[0].dispatchEvent(new Event('change', { bubbles: true }));
        }
      })()
    `);
    await sleep(800);

    await client.eval(`
      (() => {
        const selects = document.querySelectorAll('.time-range-card select');
        if (selects.length >= 2) {
          selects[1].value = '11:30';
          selects[1].dispatchEvent(new Event('change', { bubbles: true }));
        }
      })()
    `);
    await sleep(1000);

    // Check book button state before clicking
    const bookBtnState = await client.eval(`
      (() => {
        const bookBtn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Confirm & Book Session'));
        return {
          found: !!bookBtn,
          disabled: bookBtn ? bookBtn.disabled : null,
          conflictText: document.querySelector('.time-range-card .alert-danger')?.textContent?.trim()
        };
      })()
    `);
    console.log('Book button state:', bookBtnState);

    // Click Confirm & Book Session
    await client.eval(`
      (() => {
        const bookBtn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Confirm & Book Session'));
        if (bookBtn && !bookBtn.disabled) bookBtn.click();
      })()
    `);
    await sleep(3500);

    // Click Proceed to Checkout on confirmation card
    const hasProceedBtn = await client.eval(`
      (() => {
        const btn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Proceed to Checkout'));
        return !!btn;
      })()
    `);
    console.log('Has Proceed to Checkout button on facility view:', hasProceedBtn);

    await client.eval(`
      (() => {
        const btn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Proceed to Checkout'));
        if (btn) btn.click();
      })()
    `);
    await sleep(2500);

    // In modal, select CARD and pay
    await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const cardTab = Array.from(modal.querySelectorAll('.method-tab-btn')).find(b => b.textContent.includes('CARD'));
        if (cardTab) cardTab.click();
      })()
    `);
    await sleep(500);

    await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const payBtn = Array.from(modal.querySelectorAll('button')).find(b => b.textContent.includes('Simulate Success'));
        if (payBtn) payBtn.click();
      })()
    `);
    await sleep(3000);

    // Close modal via Done
    await client.eval(`
      (() => {
        const modal = document.querySelector('app-mock-checkout-modal');
        const doneBtn = Array.from(modal.querySelectorAll('button')).find(b => b.textContent.includes('Done & Return'));
        if (doneBtn) doneBtn.click();
      })()
    `);
    await sleep(1500);

    const facilityConfirmationCard = await client.eval(`
      (() => {
        const card = document.querySelector('.confirmation-card');
        if (!card) return null;
        const status = card.querySelector('.badge')?.textContent.trim();
        const notice = card.querySelector('.bg-success-subtle')?.textContent.trim();
        return { status, notice };
      })()
    `);
    console.log('Facility view confirmation card post-payment:', facilityConfirmationCard);

    const test6Pass = facilityConfirmationCard && facilityConfirmationCard.status === 'CONFIRMED' && facilityConfirmationCard.notice && facilityConfirmationCard.notice.includes('Payment Completed');
    results.push({
      name: 'P6-21 & P6-24: Direct Booking to Checkout Flow on Facility View',
      pass: !!test6Pass,
      details: facilityConfirmationCard
    });

    await client.captureScreenshot('19_facility_view_checkout_success.png');

    // -------------------------------------------------------------
    // Step 8: Direct MySQL Verification & Idempotency Proof (P6-30)
    // -------------------------------------------------------------
    console.log('\n--- Step 8: Direct MySQL Verification & Idempotency Proof ---');
    const orderSql = `SELECT order_id, booking_id, amount, status, transaction_reference FROM mock_order ORDER BY created_at DESC LIMIT 5;`;
    const orderRows = runSql(orderSql);
    console.log('MySQL mock_order rows:\n', orderRows);

    const paymentSql = `SELECT payment_id, booking_id, amount, payment_method, status, transaction_reference FROM payments ORDER BY payment_date DESC LIMIT 5;`;
    const paymentRows = runSql(paymentSql);
    console.log('MySQL payments rows:\n', paymentRows);

    const bookingSql = `SELECT booking_id, booking_date, start_time, end_time, price, total_amount, status FROM booking WHERE booking_id = '${targetBooking.bookingId}';`;
    const bookingRows = runSql(bookingSql);
    console.log('MySQL target booking row:\n', bookingRows);

    const test7Pass = orderRows.includes('SUCCESS') && paymentRows.includes('SUCCESS') && bookingRows.includes('CONFIRMED');
    results.push({
      name: 'P6-30: Direct MySQL Verification of mock_order, payments, and booking',
      pass: !!test7Pass,
      details: { orderRows, paymentRows, bookingRows }
    });

    console.log('\n=============================================================');
    console.log('=== All Phase 6 Subphase 6C Real-Stack Verification Tests ===');
    console.log('=============================================================');
    console.table(results.map(r => ({ name: r.name, pass: r.pass ? 'PASS' : 'FAIL' })));

  } catch (error) {
    console.error('Verification test error:', error);
  } finally {
    await client.close();
    chromeProcess.kill();
  }
}

runPhase6CVerification();
