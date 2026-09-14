const fs = require('fs');
const path = require('path');

const modelsDir = path.resolve('frontend/src/app/models');
const javaReqDir = path.resolve('src/main/java/com/crimsonlogic/turfmanagementsystem/dto/requestdtos');
const javaRespDir = path.resolve('src/main/java/com/crimsonlogic/turfmanagementsystem/dto/responsedtos');

const javaReqFiles = fs.existsSync(javaReqDir) ? fs.readdirSync(javaReqDir).filter(f => f.endsWith('.java')) : [];
const javaRespFiles = fs.existsSync(javaRespDir) ? fs.readdirSync(javaRespDir).filter(f => f.endsWith('.java')) : [];

function parseJavaDto(filePath) {
  const content = fs.readFileSync(filePath, 'utf8');
  const classNameMatch = content.match(/public\s+(?:class|record)\s+(\w+)/);
  if (!classNameMatch) return null;
  const className = classNameMatch[1];

  const fieldRegex = /private\s+([\w<>[\].,\s]+?)\s+(\w+)\s*;/g;
  const fields = [];
  let match;
  while ((match = fieldRegex.exec(content)) !== null) {
    fields.push({
      type: match[1].trim(),
      name: match[2].trim()
    });
  }

  return { className, fields, filePath };
}

const javaDtos = {};
[...javaReqFiles.map(f => path.join(javaReqDir, f)), ...javaRespFiles.map(f => path.join(javaRespDir, f))].forEach(fp => {
  const parsed = parseJavaDto(fp);
  if (parsed) {
    javaDtos[parsed.className] = parsed;
  }
});

const tsModelFiles = fs.readdirSync(modelsDir).filter(f => f.endsWith('.ts'));

function parseTsModels(filePath) {
  const content = fs.readFileSync(filePath, 'utf8');
  const ifaceRegex = /export\s+interface\s+(\w+)(?:\s+extends\s+([\w,\s]+))?\s*\{([\s\S]*?)\}/g;
  const interfaces = [];
  let match;
  while ((match = ifaceRegex.exec(content)) !== null) {
    const name = match[1];
    const extendsClause = match[2] ? match[2].trim().split(/\s*,\s*/) : [];
    const body = match[3];
    
    const lines = body.split('\n');
    const fields = [];
    lines.forEach(line => {
      const clean = line.trim().replace(/\/\/.*$/, '');
      const fMatch = clean.match(/^(\w+)(\?)?:\s*([^;]+);/);
      if (fMatch) {
        fields.push({
          name: fMatch[1],
          optional: !!fMatch[2],
          type: fMatch[3].trim()
        });
      }
    });

    interfaces.push({ name, extendsClause, fields, filePath });
  }
  return interfaces;
}

const tsModelsMap = {};
tsModelFiles.forEach(f => {
  parseTsModels(path.join(modelsDir, f)).forEach(iface => {
    tsModelsMap[iface.name] = iface;
  });
});

// Resolve inheritance
function getAllTsFields(ifaceName, visited = new Set()) {
  if (visited.has(ifaceName) || !tsModelsMap[ifaceName]) return [];
  visited.add(ifaceName);

  const iface = tsModelsMap[ifaceName];
  let fields = [...iface.fields];

  if (iface.extendsClause && iface.extendsClause.length > 0) {
    iface.extendsClause.forEach(parent => {
      fields = fields.concat(getAllTsFields(parent, visited));
    });
  }
  return fields;
}

const comparisons = [];

Object.values(tsModelsMap).forEach(ts => {
  const javaDto = javaDtos[ts.name];
  if (!javaDto) {
    comparisons.push({
      tsName: ts.name,
      hasBackendDto: false,
      isUiSpecific: true,
      file: path.basename(ts.filePath)
    });
  } else {
    const allFields = getAllTsFields(ts.name);
    const javaFieldNames = new Set(javaDto.fields.map(f => f.name));
    const tsFieldNames = new Set(allFields.map(f => f.name));

    const extraInTs = allFields.filter(f => !javaFieldNames.has(f.name));
    const missingInTs = javaDto.fields.filter(f => !tsFieldNames.has(f.name));

    comparisons.push({
      tsName: ts.name,
      hasBackendDto: true,
      javaDtoClass: javaDto.className,
      file: path.basename(ts.filePath),
      matchedFieldsCount: allFields.filter(f => javaFieldNames.has(f.name)).length,
      extraInTs: extraInTs.map(f => f.name),
      missingInTs: missingInTs.map(f => f.name),
      isExact: extraInTs.length === 0 && missingInTs.length === 0
    });
  }
});

const matchedDtos = comparisons.filter(c => c.hasBackendDto);
const exactDtos = matchedDtos.filter(c => c.isExact);
const discrepantDtos = matchedDtos.filter(c => !c.isExact);

console.log('\n--- DTO RECONCILIATION SUMMARY (WITH INHERITANCE) ---');
console.log(`Backend-mapped TS Interfaces: ${matchedDtos.length}`);
console.log(`Exact 100% Matches: ${exactDtos.length}`);
console.log(`Discrepant DTOs: ${discrepantDtos.length}`);

if (discrepantDtos.length > 0) {
  console.log('\nDiscrepancies:');
  discrepantDtos.forEach(d => {
    console.log(`[${d.file}] ${d.tsName}:`);
    if (d.extraInTs.length) console.log(`  Extra in TS: ${d.extraInTs.join(', ')}`);
    if (d.missingInTs.length) console.log(`  Missing in TS: ${d.missingInTs.join(', ')}`);
  });
}

fs.writeFileSync('scratch/dto_audit_with_inheritance.json', JSON.stringify({
  backendMapped: matchedDtos.length,
  exactMatches: exactDtos.length,
  discrepantCount: discrepantDtos.length,
  discrepancies: discrepantDtos,
  comparisons
}, null, 2));
