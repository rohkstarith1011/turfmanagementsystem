const http = require('http');
const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');
const WebSocket = require('g:/turfmanagementsystem-1/frontend/node_modules/ws');

const DIST_DIR = path.resolve('frontend/dist/frontend/browser');
const PORT = 4200;
const CHROME_PATH = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe';
const CDP_PORT = 9222;

// 1. Minimal SPA Static File Server
const MIME_TYPES = {
  '.html': 'text/html',
  '.js': 'text/javascript',
  '.css': 'text/css',
  '.json': 'application/json',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.ico': 'image/x-icon',
  '.svg': 'image/svg+xml'
};

const server = http.createServer((req, res) => {
  let reqPath = req.url.split('?')[0];
  let filePath = path.join(DIST_DIR, reqPath);

  if (!fs.existsSync(filePath) || fs.statSync(filePath).isDirectory()) {
    filePath = path.join(DIST_DIR, 'index.html');
  }

  const ext = path.extname(filePath).toLowerCase();
  const contentType = MIME_TYPES[ext] || 'application/octet-stream';

  fs.readFile(filePath, (err, content) => {
    if (err) {
      res.writeHead(500);
      res.end('Server Error');
    } else {
      res.writeHead(200, { 'Content-Type': contentType });
      res.end(content);
    }
  });
});

async function main() {
  await new Promise((resolve) => server.listen(PORT, '127.0.0.1', resolve));
  console.log(`[Static Server] Serving ${DIST_DIR} on http://127.0.0.1:${PORT}`);

  // 2. Launch Chrome Headless with Remote Debugging
  console.log(`[Chrome] Launching headless browser from ${CHROME_PATH}...`);
  const chromeProc = spawn(CHROME_PATH, [
    '--headless=new',
    `--remote-debugging-port=${CDP_PORT}`,
    '--disable-gpu',
    '--no-first-run',
    '--no-default-browser-check'
  ]);

  await new Promise((resolve) => setTimeout(resolve, 1500));

  // 3. Connect to CDP
  const versionData = await new Promise((resolve, reject) => {
    http.get(`http://127.0.0.1:${CDP_PORT}/json/version`, (res) => {
      let d = '';
      res.on('data', chunk => d += chunk);
      res.on('end', () => resolve(JSON.parse(d)));
    }).on('error', reject);
  });

  const targets = await new Promise((resolve, reject) => {
    http.get(`http://127.0.0.1:${CDP_PORT}/json/list`, (res) => {
      let d = '';
      res.on('data', chunk => d += chunk);
      res.on('end', () => resolve(JSON.parse(d)));
    }).on('error', reject);
  });

  const pageTarget = targets.find(t => t.type === 'page') || targets[0];
  console.log(`[CDP] Connecting to page target: ${pageTarget.webSocketDebuggerUrl}`);

  const ws = new WebSocket(pageTarget.webSocketDebuggerUrl);
  await new Promise((resolve) => ws.on('open', resolve));

  let reqId = 1;
  const pendingRequests = new Map();

  ws.on('message', (msg) => {
    const res = JSON.parse(msg.toString());
    if (res.id && pendingRequests.has(res.id)) {
      const { resolve, reject } = pendingRequests.get(res.id);
      pendingRequests.delete(res.id);
      if (res.error) reject(res.error);
      else resolve(res.result);
    }
  });

  function sendCommand(method, params = {}) {
    return new Promise((resolve, reject) => {
      const id = reqId++;
      pendingRequests.set(id, { resolve, reject });
      ws.send(JSON.stringify({ id, method, params }));
    });
  }

  async function evaluate(expression) {
    const res = await sendCommand('Runtime.evaluate', {
      expression,
      returnByValue: true,
      awaitPromise: true
    });
    return res.result ? res.result.value : undefined;
  }

  await sendCommand('Page.enable');
  await sendCommand('Runtime.enable');

  console.log('[CDP] Navigating to application at http://127.0.0.1:4200/login...');
  await sendCommand('Page.navigate', { url: `http://127.0.0.1:${PORT}/login` });
  await new Promise((r) => setTimeout(r, 2000));

  // Set authenticated user in localStorage
  await evaluate(`
    localStorage.setItem('currentUser', JSON.stringify({
      token: 'jwt-browser-test-token',
      userId: 'usr-admin-1',
      email: 'admin@turf.com',
      name: 'Super Admin',
      roles: ['ROLE_ADMIN']
    }));
  `);

  // Reload page to pick up auth state
  await sendCommand('Page.reload');
  await new Promise((r) => setTimeout(r, 2000));

  const results = {
    desktop: null,
    tablet: null,
    mobile: null
  };

  // =========================================================================
  // VIEWPORT 1: DESKTOP (1280 x 800)
  // =========================================================================
  console.log('\n--- EXERCISING DESKTOP VIEWPORT (1280x800) ---');
  await sendCommand('Emulation.setDeviceMetricsOverride', {
    width: 1280,
    height: 800,
    deviceScaleFactor: 1,
    mobile: false
  });
  await new Promise((r) => setTimeout(r, 500));

  const desktopData = await evaluate(`
    (() => {
      const nav = document.querySelector('nav');
      const toggler = document.querySelector('.navbar-toggler');
      const collapse = document.querySelector('.navbar-collapse');
      const brand = document.querySelector('.navbar-brand');
      const adminLinks = Array.from(document.querySelectorAll('.navbar-nav a')).map(a => a.getAttribute('routerLink') || a.textContent.trim());

      return {
        viewportWidth: window.innerWidth,
        viewportHeight: window.innerHeight,
        togglerDisplay: window.getComputedStyle(toggler).display,
        collapseDisplay: window.getComputedStyle(collapse).display,
        brandText: brand ? brand.textContent.trim() : null,
        brandVisible: brand && brand.offsetParent !== null,
        adminLinks: adminLinks,
        scrollWidthHtml: document.documentElement.scrollWidth,
        scrollWidthBody: document.body.scrollWidth,
        hasHorizontalOverflow: (document.documentElement.scrollWidth > window.innerWidth) || (document.body.scrollWidth > window.innerWidth),
        userGreetingPresent: document.body.textContent.includes('Super Admin'),
        roleBadgePresent: document.body.textContent.includes('Admin'),
        logoutPresent: document.body.textContent.includes('Logout')
      };
    })()
  `);

  results.desktop = desktopData;
  console.log('Desktop Results:', JSON.stringify(desktopData, null, 2));

  // =========================================================================
  // VIEWPORT 2: TABLET (768 x 1024)
  // =========================================================================
  console.log('\n--- EXERCISING TABLET VIEWPORT (768x1024) ---');
  await sendCommand('Emulation.setDeviceMetricsOverride', {
    width: 768,
    height: 1024,
    deviceScaleFactor: 1,
    mobile: false
  });
  await new Promise((r) => setTimeout(r, 500));

  const tabletCollapsed = await evaluate(`
    (() => {
      const toggler = document.querySelector('.navbar-toggler');
      const collapse = document.querySelector('.navbar-collapse');
      return {
        viewportWidth: window.innerWidth,
        viewportHeight: window.innerHeight,
        togglerDisplay: window.getComputedStyle(toggler).display,
        isCollapsedBeforeClick: !collapse.classList.contains('show'),
        scrollWidthHtml: document.documentElement.scrollWidth,
        hasHorizontalOverflow: (document.documentElement.scrollWidth > window.innerWidth) || (document.body.scrollWidth > window.innerWidth)
      };
    })()
  `);

  // Click toggler to expand menu
  await evaluate(`document.querySelector('.navbar-toggler').click();`);
  await new Promise((r) => setTimeout(r, 400));

  const tabletExpanded = await evaluate(`
    (() => {
      const collapse = document.querySelector('.navbar-collapse');
      const links = Array.from(document.querySelectorAll('.navbar-nav a')).map(a => a.textContent.trim());
      return {
        isExpandedAfterClick: collapse.classList.contains('show'),
        linksInExpandedMenu: links,
        userGreetingPresent: document.body.textContent.includes('Super Admin'),
        logoutPresent: document.body.textContent.includes('Logout'),
        scrollWidthHtml: document.documentElement.scrollWidth,
        hasHorizontalOverflow: (document.documentElement.scrollWidth > window.innerWidth) || (document.body.scrollWidth > window.innerWidth)
      };
    })()
  `);

  // Click toggler to close menu
  await evaluate(`document.querySelector('.navbar-toggler').click();`);
  await new Promise((r) => setTimeout(r, 400));

  const tabletClosedAgain = await evaluate(`!document.querySelector('.navbar-collapse').classList.contains('show')`);

  results.tablet = {
    ...tabletCollapsed,
    ...tabletExpanded,
    closedSuccessfully: tabletClosedAgain
  };
  console.log('Tablet Results:', JSON.stringify(results.tablet, null, 2));

  // =========================================================================
  // VIEWPORT 3: MOBILE (375 x 667)
  // =========================================================================
  console.log('\n--- EXERCISING MOBILE VIEWPORT (375x667) ---');
  await sendCommand('Emulation.setDeviceMetricsOverride', {
    width: 375,
    height: 667,
    deviceScaleFactor: 2,
    mobile: true
  });
  await new Promise((r) => setTimeout(r, 500));

  const mobileCollapsed = await evaluate(`
    (() => {
      const toggler = document.querySelector('.navbar-toggler');
      const brand = document.querySelector('.navbar-brand');
      const brandStyle = window.getComputedStyle(brand);
      return {
        viewportWidth: window.innerWidth,
        viewportHeight: window.innerHeight,
        togglerDisplay: window.getComputedStyle(toggler).display,
        brandText: brand.textContent.trim(),
        brandOverflow: brandStyle.overflow,
        brandTextOverflow: brandStyle.textOverflow,
        scrollWidthHtml: document.documentElement.scrollWidth,
        hasHorizontalOverflow: (document.documentElement.scrollWidth > window.innerWidth) || (document.body.scrollWidth > window.innerWidth)
      };
    })()
  `);

  // Click toggler to open menu
  await evaluate(`document.querySelector('.navbar-toggler').click();`);
  await new Promise((r) => setTimeout(r, 400));

  const mobileExpanded = await evaluate(`
    (() => {
      const collapse = document.querySelector('.navbar-collapse');
      const navLinks = Array.from(document.querySelectorAll('.navbar-nav .nav-link')).map(l => ({
        text: l.textContent.trim(),
        height: l.offsetHeight,
        clientWidth: l.clientWidth
      }));
      return {
        isExpandedAfterClick: collapse.classList.contains('show'),
        navLinks: navLinks,
        userGreetingPresent: document.body.textContent.includes('Super Admin'),
        logoutPresent: document.body.textContent.includes('Logout'),
        scrollWidthHtml: document.documentElement.scrollWidth,
        scrollWidthBody: document.body.scrollWidth,
        hasHorizontalOverflow: (document.documentElement.scrollWidth > window.innerWidth) || (document.body.scrollWidth > window.innerWidth)
      };
    })()
  `);

  // Click toggler to close menu
  await evaluate(`document.querySelector('.navbar-toggler').click();`);
  await new Promise((r) => setTimeout(r, 400));
  const mobileClosedAgain = await evaluate(`!document.querySelector('.navbar-collapse').classList.contains('show')`);

  results.mobile = {
    ...mobileCollapsed,
    ...mobileExpanded,
    closedSuccessfully: mobileClosedAgain
  };
  console.log('Mobile Results:', JSON.stringify(results.mobile, null, 2));

  // Assertions
  const desktopPass = results.desktop.viewportWidth === 1280 &&
                      results.desktop.togglerDisplay === 'none' &&
                      results.desktop.collapseDisplay === 'flex' &&
                      !results.desktop.hasHorizontalOverflow &&
                      results.desktop.userGreetingPresent;

  const tabletPass = results.tablet.viewportWidth === 768 &&
                     results.tablet.togglerDisplay === 'block' &&
                     results.tablet.isCollapsedBeforeClick &&
                     results.tablet.isExpandedAfterClick &&
                     results.tablet.closedSuccessfully &&
                     !results.tablet.hasHorizontalOverflow;

  const mobilePass = results.mobile.viewportWidth === 375 &&
                     results.mobile.togglerDisplay === 'block' &&
                     results.mobile.isExpandedAfterClick &&
                     results.mobile.closedSuccessfully &&
                     !results.mobile.hasHorizontalOverflow;

  console.log('\n========================================');
  console.log('ACTUAL BROWSER VIEWPORT VERIFICATION RESULTS:');
  console.log(`Desktop (1280px): ${desktopPass ? 'PASS' : 'FAIL'}`);
  console.log(`Tablet (768px):   ${tabletPass ? 'PASS' : 'FAIL'}`);
  console.log(`Mobile (375px):   ${mobilePass ? 'PASS' : 'FAIL'}`);
  console.log('========================================\n');

  // Save evidence to scratch
  fs.writeFileSync('scratch/browser_viewport_evidence.json', JSON.stringify(results, null, 2));
  console.log('Saved evidence to scratch/browser_viewport_evidence.json');

  // Teardown
  ws.close();
  chromeProc.kill();
  server.close();

  if (desktopPass && tabletPass && mobilePass) {
    process.exit(0);
  } else {
    process.exit(1);
  }
}

main().catch((err) => {
  console.error('Fatal error during responsive browser verification:', err);
  server.close();
  process.exit(1);
});
