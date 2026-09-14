const fs = require('fs');
const path = require('path');

const backendEndpoints = JSON.parse(fs.readFileSync('scratch/accurate_backend_endpoints.json', 'utf8'));

// Compile backend endpoints
function pathToRegex(springPath) {
  let p = springPath;
  p = p.replace(/\{[^}]+\}/g, '([^/]+)');
  p = p.replace(/\//g, '\\/');
  return new RegExp('^' + p + '$');
}

const compiledBackend = backendEndpoints.map(b => ({
  ...b,
  regex: pathToRegex(b.path)
}));

const servicesDir = path.resolve('frontend/src/app/services');

function getServiceFiles(dir) {
  let results = [];
  const list = fs.readdirSync(dir);
  list.forEach(file => {
    const filePath = path.join(dir, file);
    const stat = fs.statSync(filePath);
    if (stat && stat.isDirectory()) {
      results = results.concat(getServiceFiles(filePath));
    } else if (file.endsWith('.ts')) {
      results.push(filePath);
    }
  });
  return results;
}

const serviceFiles = getServiceFiles(servicesDir);
const detailedAudit = [];

serviceFiles.forEach(file => {
  const content = fs.readFileSync(file, 'utf8');
  const relPath = path.relative(servicesDir, file);

  const propRegex = /(?:private|public|readonly)?\s*([a-zA-Z0-9_$]+)\s*(?::\s*string)?\s*=\s*['"`]([^'"`]+)['"`]/g;
  const props = {};
  let pMatch;
  while ((pMatch = propRegex.exec(content)) !== null) {
    props[pMatch[1]] = pMatch[2].replace('http://localhost:8080', '');
  }

  const callRegex = /this\.http\.(get|post|put|patch|delete)(?:<([^>]+)>)?\s*\(([^,)]+)(?:,\s*([^,)]+))?/g;
  let cMatch;
  while ((cMatch = callRegex.exec(content)) !== null) {
    const httpMethod = cMatch[1].toUpperCase();
    const returnType = cMatch[2] || 'any';
    const rawUrlExpr = cMatch[3].trim();
    const rawBodyExpr = cMatch[4] ? cMatch[4].trim() : null;

    let resolvedUrl = rawUrlExpr
      .replace(/^`|`$/g, '')
      .replace(/^["']|["']$/g, '');

    for (const [propName, propVal] of Object.entries(props)) {
      resolvedUrl = resolvedUrl.replace(new RegExp('\\$\\{this\\.' + propName + '\\}', 'g'), propVal);
      resolvedUrl = resolvedUrl.replace(new RegExp('this\\.' + propName, 'g'), propVal);
    }
    resolvedUrl = resolvedUrl.replace('http://localhost:8080', '');
    
    // If there's an embedded query variable like ${query} or ?param=..., strip it for path matching
    let pathPart = resolvedUrl.split('?')[0];
    pathPart = pathPart.replace(/\$\{query\}/g, '');
    pathPart = pathPart.replace(/\$\{[^}]+\}/g, 'PARAM_VAL');

    // Find match in backend
    const matches = compiledBackend.filter(b => {
      if (b.httpMethod !== httpMethod) return false;
      return b.regex.test(pathPart);
    });

    detailedAudit.push({
      serviceFile: relPath,
      httpMethod,
      returnType,
      rawUrlExpr,
      resolvedUrl,
      pathPart,
      rawBodyExpr,
      matched: matches.length > 0,
      matches: matches.map(m => `${m.httpMethod} ${m.path} (${m.controller}::${m.methodName})`)
    });
  }
});

const matched = detailedAudit.filter(d => d.matched);
const unmatched = detailedAudit.filter(d => !d.matched);

console.log(`Audited ${detailedAudit.length} total calls across ${serviceFiles.length} service files.`);
console.log(`Matched with backend: ${matched.length}`);
console.log(`Unmatched calls: ${unmatched.length}`);

if (unmatched.length > 0) {
  console.log('\n--- UNMATCHED CALLS ---');
  unmatched.forEach(u => {
    console.log(`[${u.serviceFile}] ${u.httpMethod} -> raw: ${u.rawUrlExpr} | resolved: ${u.resolvedUrl} | pathPart: ${u.pathPart}`);
  });
}

fs.writeFileSync('scratch/full_audit_resolved.json', JSON.stringify({
  total: detailedAudit.length,
  matchedCount: matched.length,
  unmatchedCount: unmatched.length,
  unmatched,
  matched
}, null, 2));
