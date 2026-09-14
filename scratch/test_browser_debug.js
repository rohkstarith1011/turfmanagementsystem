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

const PROFILE_DIR = path.resolve('scratch/chrome_test_profile');
if (!fs.existsSync(PROFILE_DIR)) fs.mkdirSync(PROFILE_DIR, { recursive: true });

server.listen(4202, async () => {
  console.log('Server started on 4202');
  const chrome = spawn('C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe', [
    '--headless=new',
    '--remote-debugging-port=9226',
    '--disable-gpu',
    `--user-data-dir=${PROFILE_DIR}`,
    '--no-first-run',
    '--no-default-browser-check'
  ]);
  await new Promise(r => setTimeout(r, 1500));
  
  const targets = await new Promise(res => {
    http.get('http://127.0.0.1:9226/json/list', r => {
      let d = ''; r.on('data', c => d += c); r.on('end', () => res(JSON.parse(d)));
    });
  });
  console.log('Targets:', targets.map(t => ({ type: t.type, url: t.url })));
  const pageTarget = targets.find(t => t.type === 'page');
  console.log('Selected page target:', pageTarget);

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

  await send('Page.navigate', { url: 'http://127.0.0.1:4202/login' });
  await new Promise(r => setTimeout(r, 1200));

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
  await send('Page.navigate', { url: 'http://127.0.0.1:4202/player/search' });
  await new Promise(r => setTimeout(r, 2000));

  const loc = await send('Runtime.evaluate', { expression: 'window.location.href' });
  console.log('Current URL:', loc.result.value);

  const title = await send('Runtime.evaluate', { expression: 'document.title' });
  console.log('Page Title:', title.result.value);

  const innerHTML = await send('Runtime.evaluate', { expression: 'document.body.innerHTML.substring(0, 300)' });
  console.log('HTML snippet:', innerHTML.result.value);

  ws.close();
  chrome.kill();
  server.close();
  process.exit(0);
});
