const http = require('http');
const path = require('path');
const fs = require('fs');
const { spawn } = require('child_process');
const WebSocket = require('g:/turfmanagementsystem-1/frontend/node_modules/ws');

const DIST_DIR = path.resolve('frontend/dist/frontend/browser');
const server = http.createServer((req, res) => {
  let p = path.join(DIST_DIR, req.url.split('?')[0]);
  if (!fs.existsSync(p) || fs.statSync(p).isDirectory()) p = path.join(DIST_DIR, 'index.html');
  const ext = path.extname(p);
  const mime = ext === '.js' ? 'application/javascript' : ext === '.css' ? 'text/css' : 'text/html';
  res.writeHead(200, { 'Content-Type': mime });
  res.end(fs.readFileSync(p));
});

const PROFILE_DIR = path.resolve('scratch/chrome_cdp_profile');
if (!fs.existsSync(PROFILE_DIR)) fs.mkdirSync(PROFILE_DIR, { recursive: true });

server.listen(4203, async () => {
  console.log('Server started on 4203');
  const chrome = spawn('C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe', [
    '--headless=new',
    '--remote-debugging-port=9227',
    '--disable-gpu',
    `--user-data-dir=${PROFILE_DIR}`,
    '--no-first-run',
    '--no-default-browser-check'
  ]);
  await new Promise(r => setTimeout(r, 1500));
  
  const targets = await new Promise(res => {
    http.get('http://127.0.0.1:9227/json/list', r => {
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

  ws.on('message', async m => {
    const data = JSON.parse(m.toString());
    if (data.method === 'Fetch.requestPaused') {
      const { requestId, request } = data.params;
      const url = request.url;
      console.log(`[CDP Fetch Intercepted] ${request.method} ${url}`);

      let responseBody = [];
      let statusCode = 200;

      if (url.includes('/api/facilities/fac-blr-01/images')) {
        responseBody = [
          { imageId: 'img-1', facilityId: 'fac-blr-01', isPrimary: true, originalFilename: 'arena_main.jpg' },
          { imageId: 'img-2', facilityId: 'fac-blr-01', isPrimary: false, originalFilename: 'arena_pitch.jpg' }
        ];
      } else if (url.includes('/api/facilities/fac-blr-01')) {
        responseBody = {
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
        };
      } else if (url.includes('/api/facilities')) {
        responseBody = [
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
          }
        ];
      } else if (url.includes('/api/master-data/sports')) {
        responseBody = [
          { sportId: 'sp-1', sportName: 'Football', status: 'ACTIVE' },
          { sportId: 'sp-2', sportName: 'Box Cricket', status: 'ACTIVE' }
        ];
      }

      await send('Fetch.fulfillRequest', {
        requestId,
        responseCode: statusCode,
        responseHeaders: [
          { name: 'Content-Type', value: 'application/json' },
          { name: 'Access-Control-Allow-Origin', value: '*' },
          { name: 'Access-Control-Allow-Methods', value: 'GET,POST,PUT,DELETE,OPTIONS' },
          { name: 'Access-Control-Allow-Headers', value: '*' }
        ],
        body: Buffer.from(JSON.stringify(responseBody)).toString('base64')
      });
    }
  });

  await send('Page.enable');
  await send('Runtime.enable');
  await send('Fetch.enable', { patterns: [{ urlPattern: '*localhost:8080/api*' }, { urlPattern: '*127.0.0.1:8080/api*' }] });

  await send('Page.navigate', { url: 'http://127.0.0.1:4203/login' });
  await new Promise(r => setTimeout(r, 1000));

  await send('Runtime.evaluate', {
    expression: `
      localStorage.setItem('currentUser', JSON.stringify({
        token: 'jwt-player-123',
        userId: 'usr-player-1',
        email: 'player@turf.com',
        name: 'Rohit Player',
        roles: ['ROLE_PLAYER']
      }));
    `
  });

  console.log('Navigating to /player/search...');
  await send('Page.navigate', { url: 'http://127.0.0.1:4203/player/search' });
  await new Promise(r => setTimeout(r, 2500));

  const cardCount = await send('Runtime.evaluate', { expression: 'document.querySelectorAll(".facility-card").length' });
  console.log('Card Count:', cardCount.result.value);

  const titles = await send('Runtime.evaluate', {
    expression: 'Array.from(document.querySelectorAll(".card-title")).map(e => e.textContent.trim())'
  });
  console.log('Facility Titles:', titles.result.value);

  ws.close();
  chrome.kill();
  server.close();
  process.exit(0);
});
