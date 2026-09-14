const http = require('http');
const path = require('path');
const fs = require('fs');
const { spawn } = require('child_process');
const WebSocket = require('g:/turfmanagementsystem-1/frontend/node_modules/ws');

const DIST_DIR = path.resolve('frontend/dist/frontend/browser');
const BACKEND_PORT = 8080;
const SPA_PORT = 4212;

const MOCK_FACILITIES = [
  {
    facilityId: 'fac-blr-01',
    facilityName: 'Green Valley Turf Arena',
    city: 'Bangalore',
    address: '24th Main, HSR Layout Sector 2, Bangalore',
    contactNumber: '9876543210',
    operatingHours: '06:00 AM - 11:00 PM',
    basePrice: 1200,
    rating: 4.8,
    status: 'ACTIVE',
    availability: true,
    primaryImageId: 'img-1',
    images: [{ imageId: 'img-1', isPrimary: true, originalFilename: 'arena_main.jpg' }]
  },
  {
    facilityId: 'fac-blr-02',
    facilityName: 'Urban Kickers Turf Hub',
    city: 'Bangalore',
    address: '80 Feet Rd, 4th Block, Koramangala, Bangalore',
    contactNumber: '9123456789',
    operatingHours: '05:00 AM - 12:00 AM',
    basePrice: 1500,
    rating: 4.6,
    status: 'ACTIVE',
    availability: true,
    primaryImageId: 'img-3',
    images: [{ imageId: 'img-3', isPrimary: true, originalFilename: 'hub_main.jpg' }]
  },
  {
    facilityId: 'fac-blr-03',
    facilityName: 'Decathlon Sport Arena',
    city: 'Bangalore',
    address: 'Old Airport Road, Indiranagar, Bangalore',
    contactNumber: '9988776655',
    operatingHours: '06:00 AM - 10:00 PM',
    basePrice: 1000,
    rating: 4.9,
    status: 'ACTIVE',
    availability: true,
    primaryImageId: null,
    images: []
  }
];

const backendServer = http.createServer((req, res) => {
  res.writeHead(200, {
    'Content-Type': 'application/json',
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Methods': 'GET, POST, PUT, DELETE, OPTIONS',
    'Access-Control-Allow-Headers': '*'
  });

  if (req.method === 'OPTIONS') return res.end();
  if (req.url.includes('/api/sports')) {
    return res.end(JSON.stringify([{ sportId: 'sp-1', sportName: 'Football', status: 'ACTIVE' }]));
  }
  if (req.url.includes('/api/facilities')) {
    return res.end(JSON.stringify(MOCK_FACILITIES));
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
  console.log('Backend listening on', BACKEND_PORT);
  spaServer.listen(SPA_PORT, async () => {
    console.log('SPA listening on', SPA_PORT);

    const chrome = spawn('C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe', [
      '--headless=new',
      '--remote-debugging-port=9232',
      '--disable-gpu',
      '--no-first-run'
    ]);
    await new Promise(r => setTimeout(r, 1500));

    const targets = await new Promise(res => {
      http.get('http://127.0.0.1:9232/json/list', r => {
        let d = ''; r.on('data', c => d += c); r.on('end', () => res(JSON.parse(d)));
      });
    });
    const pageTarget = targets.find(t => t.type === 'page');
    const ws = new WebSocket(pageTarget.webSocketDebuggerUrl);
    await new Promise(r => ws.on('open', r));

    let id = 1;
    const send = (method, params = {}) => new Promise(res => {
      const curId = id++;
      const handler = m => {
        const d = JSON.parse(m);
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

    await send('Page.navigate', { url: `http://127.0.0.1:${SPA_PORT}/login` });
    await new Promise(r => setTimeout(r, 1200));

    await send('Runtime.evaluate', {
      expression: `
        localStorage.setItem('currentUser', JSON.stringify({
          token: 'jwt-123',
          userId: 'usr-1',
          email: 'player@turf.com',
          roles: ['ROLE_PLAYER']
        }));
      `
    });

    console.log('Navigating to /player/search...');
    await send('Page.navigate', { url: `http://127.0.0.1:${SPA_PORT}/player/search` });
    await new Promise(r => setTimeout(r, 2000));

    const cardCount = await send('Runtime.evaluate', {
      expression: 'document.querySelectorAll(".facility-card").length'
    });
    console.log('DOM Card Count:', cardCount.result.value);

    const titles = await send('Runtime.evaluate', {
      expression: 'Array.from(document.querySelectorAll(".card-title")).map(c => c.textContent.trim())'
    });
    console.log('DOM Facility Titles:', titles.result.value);

    ws.close();
    chrome.kill();
    spaServer.close();
    backendServer.close();
    process.exit(0);
  });
});
