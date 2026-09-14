const http = require('http');
const path = require('path');
const fs = require('fs');
const { spawn } = require('child_process');
const WebSocket = require('g:/turfmanagementsystem-1/frontend/node_modules/ws');

const DIST_DIR = path.resolve('frontend/dist/frontend/browser');
const BACKEND_PORT = 8080;
const SPA_PORT = 4216;

const backendServer = http.createServer((req, res) => {
  console.log('[BACKEND REQ]:', req.method, req.url);
  res.writeHead(200, {
    'Content-Type': 'application/json',
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Methods': 'GET, POST, PUT, DELETE, OPTIONS',
    'Access-Control-Allow-Headers': '*'
  });

  if (req.method === 'OPTIONS') return res.end();

  if (req.url === '/api/facilities/fac-blr-01') {
    return res.end(JSON.stringify({
      facilityId: 'fac-blr-01',
      name: 'Green Valley Turf Arena',
      city: 'Bangalore',
      locality: 'HSR Layout',
      address: '24th Main, HSR Layout Sector 2',
      capacity: 20,
      openingTime: '06:00:00',
      closingTime: '23:00:00',
      basePrice: 1200,
      rules: 'Turf shoes required.',
      rating: 4.8,
      availability: true,
      status: 'ACTIVE',
      images: [
        { imageId: 'img-1', facilityId: 'fac-blr-01', isPrimary: true, imageUrl: '/api/facilities/images/img-1' },
        { imageId: 'img-2', facilityId: 'fac-blr-01', isPrimary: false, imageUrl: '/api/facilities/images/img-2' }
      ]
    }));
  }

  if (req.url === '/api/facilities/fac-blr-01/images') {
    return res.end(JSON.stringify([
      { imageId: 'img-1', facilityId: 'fac-blr-01', isPrimary: true, imageUrl: '/api/facilities/images/img-1' },
      { imageId: 'img-2', facilityId: 'fac-blr-01', isPrimary: false, imageUrl: '/api/facilities/images/img-2' }
    ]));
  }

  if (req.url.includes('/api/turf-sports/facility/fac-blr-01')) {
    return res.end(JSON.stringify([
      { turfSportId: 'ts-1', facilityId: 'fac-blr-01', sportId: 'sp-1', status: 'ACTIVE' }
    ]));
  }

  if (req.url === '/api/sports') {
    return res.end(JSON.stringify([
      { sportId: 'sp-1', name: 'Football', status: 'ACTIVE' }
    ]));
  }

  if (req.url.includes('/api/turf-amenities/facility/fac-blr-01')) {
    return res.end(JSON.stringify([
      { turfAmenityId: 'ta-1', facilityId: 'fac-blr-01', amenityId: 'am-1', status: 'ACTIVE' }
    ]));
  }

  if (req.url === '/api/amenities') {
    return res.end(JSON.stringify([
      { amenityId: 'am-1', name: 'Floodlights', status: 'ACTIVE' }
    ]));
  }

  if (req.url.includes('/api/players/user/')) {
    return res.end(JSON.stringify({
      playerId: 'pl-101',
      user: { userId: 'usr-player-1', name: 'Rohit Player' }
    }));
  }

  res.end(JSON.stringify([]));
});

const spaServer = http.createServer((req, res) => {
  let p = path.join(DIST_DIR, req.url.split('?')[0]);
  if (!fs.existsSync(p) || fs.statSync(p).isDirectory()) p = path.join(DIST_DIR, 'index.html');
  const ext = path.extname(p);
  res.writeHead(200, { 'Content-Type': ext === '.js' ? 'application/javascript' : ext === '.css' ? 'text/css' : 'text/html' });
  res.end(fs.readFileSync(p));
});

backendServer.listen(BACKEND_PORT, () => {
  spaServer.listen(SPA_PORT, async () => {
    const chrome = spawn('C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe', [
      '--headless=new',
      '--remote-debugging-port=9236',
      '--disable-gpu',
      '--no-first-run'
    ]);
    await new Promise(r => setTimeout(r, 1500));

    const targets = await new Promise(res => {
      http.get('http://127.0.0.1:9236/json/list', r => {
        let d = ''; r.on('data', c => d += c); r.on('end', () => res(JSON.parse(d)));
      });
    });
    const pageTarget = targets.find(t => t.type === 'page');
    const ws = new WebSocket(pageTarget.webSocketDebuggerUrl);
    await new Promise(r => ws.on('open', r));

    ws.on('message', m => {
      const data = JSON.parse(m.toString());
      if (data.method === 'Runtime.consoleAPICalled') {
        console.log('[BROWSER LOG]', data.params.type, data.params.args.map(a => a.value || a.description).join(' '));
      }
    });

    let id = 1;
    const send = (method, params = {}) => new Promise(res => {
      const curId = id++;
      const handler = msg => {
        const d = JSON.parse(msg);
        if (d.id === curId) {
          ws.removeListener('message', handler);
          res(d.result);
        }
      };
      ws.on('message', handler);
      ws.send(JSON.stringify({ id: curId, method, params }));
    });

    await send('Page.enable');
    await send('Runtime.enable');

    await send('Page.navigate', { url: `http://localhost:${SPA_PORT}/login` });
    await new Promise(r => setTimeout(r, 1200));

    await send('Runtime.evaluate', {
      expression: `
        localStorage.setItem('currentUser', JSON.stringify({
          token: 'jwt-player-123',
          userId: 'usr-player-1',
          email: 'player@turf.com',
          roles: ['ROLE_PLAYER']
        }));
      `
    });

    console.log('Navigating to /player/facility/fac-blr-01...');
    await send('Page.navigate', { url: `http://localhost:${SPA_PORT}/player/facility/fac-blr-01` });
    await new Promise(r => setTimeout(r, 2500));

    const title = await send('Runtime.evaluate', {
      expression: 'document.querySelector("h1.display-6")?.textContent?.trim()',
      returnByValue: true
    });
    console.log('Facility Title:', title.result?.value);

    const img = await send('Runtime.evaluate', {
      expression: 'document.querySelector(".gallery-main-img")?.getAttribute("src")',
      returnByValue: true
    });
    console.log('Gallery Main Image:', img.result?.value);

    const sportPills = await send('Runtime.evaluate', {
      expression: 'Array.from(document.querySelectorAll(".sport-pill-btn")).map(e => e.textContent.trim())',
      returnByValue: true
    });
    console.log('Sport Pills:', sportPills.result?.value);

    ws.close();
    chrome.kill();
    spaServer.close();
    backendServer.close();
    process.exit(0);
  });
});
