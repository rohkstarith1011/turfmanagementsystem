const { spawn } = require('child_process');
const http = require('http');

console.log('Testing Chrome launch and CDP connectivity...');
const chromePath = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe';
const chromeProc = spawn(chromePath, [
  '--headless=new',
  '--remote-debugging-port=9222',
  '--disable-gpu',
  '--no-first-run',
  '--no-default-browser-check'
]);

setTimeout(() => {
  http.get('http://127.0.0.1:9222/json/version', (res) => {
    let data = '';
    res.on('data', chunk => data += chunk);
    res.on('end', () => {
      console.log('CDP Version Info:', data);
      chromeProc.kill();
      process.exit(0);
    });
  }).on('error', (err) => {
    console.error('CDP connection error:', err.message);
    chromeProc.kill();
    process.exit(1);
  });
}, 1500);
