const fs = require('fs');
const path = require('path');

function searchFiles(dir, filter, callback) {
  const files = fs.readdirSync(dir);
  for (const f of files) {
    const full = path.join(dir, f);
    const stat = fs.statSync(full);
    if (stat.isDirectory()) {
      searchFiles(full, filter, callback);
    } else if (filter(full)) {
      callback(full);
    }
  }
}

const frontendSrc = path.resolve('frontend/src/app');
const results = {
  accountActive: [],
  certifiedCoach: [],
  coachFallbacks: [],
  hardcodedIds: []
};

searchFiles(frontendSrc, f => (f.endsWith('.ts') || f.endsWith('.html')) && !f.endsWith('.spec.ts'), file => {
  const content = fs.readFileSync(file, 'utf8');
  if (content.includes('Account Active')) results.accountActive.push(file);
  if (content.includes('Certified Coach')) results.certifiedCoach.push(file);
  if (file.includes('coach-dashboard') && content.includes('getAllCoachingClasses')) results.coachFallbacks.push(file);
  
  const idMatches = content.match(/['"][0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}['"]/gi);
  if (idMatches) {
    results.hardcodedIds.push({ file: path.relative(frontendSrc, file), idMatches });
  }
});

console.log('Production Real-Data Audit Results:');
console.log(JSON.stringify(results, null, 2));
