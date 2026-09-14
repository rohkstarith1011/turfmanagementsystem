const fs = require('fs');

const audit = JSON.parse(fs.readFileSync('scratch/full_endpoint_audit.json', 'utf8'));
const backendEndpoints = audit.backendEndpoints;
const frontendCalls = audit.frontendCalls;

// Helper to normalize backend path to regex pattern
// e.g. /api/facilities/{id} -> ^\/api\/facilities\/[^\/]+$
function pathToRegex(springPath) {
  // replace {param} or {param:regex} with ([^/]+)
  let pattern = springPath.replace(/\{[^}]+\}/g, '([^/]+)');
  pattern = pattern.replace(/\//g, '\\/');
  return new RegExp('^' + pattern + '$');
}

const compiledBackend = backendEndpoints.map(b => ({
  ...b,
  regex: pathToRegex(b.path)
}));

// We'll inspect each frontend call and evaluate its URL expression
const results = frontendCalls.map(f => {
  // Try to evaluate or approximate the URL expression
  // Replace ${this.apiUrl} or ${this.baseUrl} with /api or full url
  let rawUrl = f.urlExpr;
  let cleanUrl = rawUrl
    .replace(/^`|`$/g, '')
    .replace(/^["']|["']$/g, '')
    .replace(/\$\{this\.apiUrl\}/g, '/api')
    .replace(/\$\{this\.baseUrl\}/g, '/api/ai')
    .replace('http://localhost:8080/api', '/api')
    .replace(/\$\{[^}]+\}/g, 'PARAM');

  // Find match
  const matches = compiledBackend.filter(b => {
    if (b.httpMethod !== f.method) return false;
    // test cleanUrl
    return b.regex.test(cleanUrl);
  });

  return {
    serviceFile: f.serviceFile,
    method: f.method,
    urlExpr: f.urlExpr,
    cleanUrl,
    matchedBackend: matches.map(m => `${m.httpMethod} ${m.path} (${m.controller}::${m.methodName})`),
    isMatched: matches.length > 0
  };
});

const unmatched = results.filter(r => !r.isMatched);
console.log(`Total Frontend Calls: ${results.length}`);
console.log(`Matched: ${results.length - unmatched.length}`);
console.log(`Unmatched count: ${unmatched.length}`);

if (unmatched.length > 0) {
  console.log('Unmatched calls:');
  unmatched.forEach(u => {
    console.log(`[${u.serviceFile}] ${u.method} -> ${u.urlExpr} (eval: ${u.cleanUrl})`);
  });
}

fs.writeFileSync('scratch/reconciliation_results.json', JSON.stringify({
  total: results.length,
  matchedCount: results.length - unmatched.length,
  unmatchedCount: unmatched.length,
  unmatched,
  matched: results.filter(r => r.isMatched)
}, null, 2));
