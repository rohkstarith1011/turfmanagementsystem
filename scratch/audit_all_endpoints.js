const fs = require('fs');
const path = require('path');

// 1. Scan all Spring Boot controllers
const controllerDir = path.resolve('src/main/java/com/crimsonlogic/turfmanagementsystem/controller');
const controllerFiles = fs.readdirSync(controllerDir).filter(f => f.endsWith('.java'));

const backendEndpoints = [];

controllerFiles.forEach(file => {
  const content = fs.readFileSync(path.join(controllerDir, file), 'utf8');
  
  // Get base path from @RequestMapping
  const classReqMatch = content.match(/@RequestMapping\(["']([^"']+)["']\)/);
  const basePath = classReqMatch ? classReqMatch[1] : '';
  
  // Find all mapping methods
  const methodRegex = /@(GetMapping|PostMapping|PutMapping|PatchMapping|DeleteMapping)(?:\((?:value\s*=\s*)?["']([^"']*)["']\))?[\s\S]*?public\s+([^\s<]+(?:<[^>]+>)?)\s+([a-zA-Z0-9_]+)\s*\(([^)]*)\)/g;
  
  let match;
  while ((match = methodRegex.exec(content)) !== null) {
    const httpMethod = match[1].replace('Mapping', '').toUpperCase();
    const subPath = match[2] || '';
    let fullPath = (basePath + (subPath ? (subPath.startsWith('/') ? subPath : '/' + subPath) : '')).replace(/\/+/g, '/');
    if (fullPath.endsWith('/') && fullPath.length > 1) fullPath = fullPath.slice(0, -1);
    
    const returnType = match[3];
    const methodName = match[4];
    const params = match[5];
    
    backendEndpoints.push({
      controller: file,
      httpMethod,
      path: fullPath,
      returnType,
      methodName,
      params: params.replace(/\s+/g, ' ').trim()
    });
  }
});

console.log(`Discovered ${backendEndpoints.length} backend endpoints in Spring Boot.`);

// 2. Scan all Angular services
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
const frontendCalls = [];

serviceFiles.forEach(file => {
  const content = fs.readFileSync(file, 'utf8');
  const relPath = path.relative(servicesDir, file);
  
  // Match http calls: this.http.get/post/put/patch/delete<Type>(url, ...)
  const httpRegex = /this\.http\.(get|post|put|patch|delete)(?:<([^>]+)>)?\s*\(([^,)]+)(?:,\s*([^,)]+))?/g;
  
  let match;
  while ((match = httpRegex.exec(content)) !== null) {
    frontendCalls.push({
      serviceFile: relPath,
      method: match[1].toUpperCase(),
      genericType: match[2] || 'any',
      urlExpr: match[3].trim(),
      bodyExpr: match[4] ? match[4].trim() : null
    });
  }
});

console.log(`Discovered ${frontendCalls.length} Angular service HTTP calls.`);

// Save to scratch for review
fs.writeFileSync('scratch/full_endpoint_audit.json', JSON.stringify({
  backendCount: backendEndpoints.length,
  frontendCount: frontendCalls.length,
  backendEndpoints,
  frontendCalls
}, null, 2));

console.log('Saved audit to scratch/full_endpoint_audit.json');
