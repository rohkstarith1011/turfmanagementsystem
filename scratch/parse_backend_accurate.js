const fs = require('fs');
const path = require('path');

const controllerDir = path.resolve('src/main/java/com/crimsonlogic/turfmanagementsystem/controller');
const controllerFiles = fs.readdirSync(controllerDir).filter(f => f.endsWith('.java'));

const backendEndpoints = [];

controllerFiles.forEach(file => {
  const content = fs.readFileSync(path.join(controllerDir, file), 'utf8');
  
  let classBasePath = '';
  const classMatch = content.match(/@RequestMapping\(\s*(?:value\s*=\s*)?["']([^"']+)["']\s*\)/);
  if (classMatch) {
    classBasePath = classMatch[1];
  }

  // Regex to find all mapping annotations and their methods
  // Matches @GetMapping, @PostMapping, etc.
  const regex = /@(GetMapping|PostMapping|PutMapping|PatchMapping|DeleteMapping)(?:\(\s*(?:value\s*=\s*)?["']([^"']*)["']\s*\))?[\s\S]*?public\s+(?:<[^>]+>\s+)?([\w<>[\].,\s]+?)\s+(\w+)\s*\(([^)]*)\)/g;
  
  let match;
  while ((match = regex.exec(content)) !== null) {
    const httpMethod = match[1].replace('Mapping', '').toUpperCase();
    const subPath = match[2] || '';
    let fullPath = (classBasePath + (subPath ? (subPath.startsWith('/') ? subPath : '/' + subPath) : '')).replace(/\/+/g, '/');
    if (fullPath.endsWith('/') && fullPath.length > 1) fullPath = fullPath.slice(0, -1);
    if (!fullPath) fullPath = '/';

    const returnType = match[3].replace(/\s+/g, ' ').trim();
    const methodName = match[4];
    const params = match[5].replace(/\s+/g, ' ').trim();

    backendEndpoints.push({
      controller: file,
      httpMethod,
      path: fullPath,
      returnType,
      methodName,
      params
    });
  }
});

console.log(`Accurately parsed ${backendEndpoints.length} backend endpoints from ${controllerFiles.length} controllers.`);

fs.writeFileSync('scratch/accurate_backend_endpoints.json', JSON.stringify(backendEndpoints, null, 2));
