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
const backendSrc = path.resolve('src/main/java');

const auditPatterns = [
  { name: "Fallback to ACTIVE", regex: /(?:\|\||\?\?)\s*['"]ACTIVE['"]/i },
  { name: "Fallback to INACTIVE", regex: /(?:\|\||\?\?)\s*['"]INACTIVE['"]/i },
  { name: "Fallback to PENDING", regex: /(?:\|\||\?\?)\s*['"]PENDING['"]/i },
  { name: "Fallback to APPROVED", regex: /(?:\|\||\?\?)\s*['"]APPROVED['"]/i },
  { name: "Fallback to CERTIFIED", regex: /(?:\|\||\?\?)\s*['"]CERTIFIED['"]/i },
  { name: "Generic status fallback", regex: /(?:status|Status)\s*(?:\|\||\?\?)\s*['"][A-Za-z0-9_]+['"]/i },
  { name: "Fabricated 'Account Active' string", regex: /['"]Account Active['"]/i },
  { name: "Fabricated 'Certified Coach' string", regex: /['"]Certified Coach['"]/i },
  { name: "Coach self-context fallback to getAllCoachingClasses", regex: /getAllCoachingClasses/ },
  { name: "Hardcoded UUIDs in production", regex: /['"][0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}['"]/i }
];

const findings = [];
const filesInspected = [];
const falsePositivesExcluded = [];

// Inspect frontend production files (exclude .spec.ts)
searchFiles(frontendSrc, f => (f.endsWith('.ts') || f.endsWith('.html')) && !f.endsWith('.spec.ts'), file => {
  filesInspected.push(file);
  const content = fs.readFileSync(file, 'utf8');
  const lines = content.split('\n');
  const normalizedPath = file.replace(/\\/g, '/');

  lines.forEach((line, idx) => {
    auditPatterns.forEach(pattern => {
      if (pattern.regex.test(line)) {
        const rel = path.relative(process.cwd(), file).replace(/\\/g, '/');

        // Pattern: Coach self-context fallback
        if (pattern.name === "Coach self-context fallback to getAllCoachingClasses") {
          // If inside coach-dashboard (self-context), it is a VIOLATION
          if (normalizedPath.includes('coach-dashboard')) {
            findings.push({
              file: rel,
              line: idx + 1,
              pattern: pattern.name,
              codeSnippet: line.trim()
            });
            return;
          } else {
            // In coach-list, coaching-class-view, or coach.ts service definition, it is public browsing
            falsePositivesExcluded.push({
              file: rel,
              line: idx + 1,
              pattern: pattern.name,
              reason: "Legitimate public directory / service method definition (outside self-context)"
            });
            return;
          }
        }

        // Pattern: Generic status fallback
        if (pattern.name === "Generic status fallback") {
          // If it uses defensive non-business placeholder like N/A or 'Status Unavailable', exclude as benign
          if (line.includes("'N/A'") || line.includes('"N/A"') || line.includes("'Status Unavailable'") || line.includes('"Status Unavailable"')) {
            falsePositivesExcluded.push({
              file: rel,
              line: idx + 1,
              pattern: pattern.name,
              reason: "Defensive non-business placeholder ('N/A' or 'Status Unavailable')"
            });
            return;
          }
        }

        findings.push({
          file: rel,
          line: idx + 1,
          pattern: pattern.name,
          codeSnippet: line.trim()
        });
      }
    });
  });
});

// Inspect backend production files
searchFiles(backendSrc, f => f.endsWith('.java'), file => {
  filesInspected.push(file);
  const content = fs.readFileSync(file, 'utf8');
  const lines = content.split('\n');

  lines.forEach((line, idx) => {
    if (/['"][0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}['"]/i.test(line)) {
      findings.push({
        file: path.relative(process.cwd(), file).replace(/\\/g, '/'),
        line: idx + 1,
        pattern: "Hardcoded UUIDs in production",
        codeSnippet: line.trim()
      });
    }
  });
});

const report = {
  timestamp: new Date().toISOString(),
  totalFilesInspected: filesInspected.length,
  totalPatterns: auditPatterns.length,
  findingsCount: findings.length,
  findings,
  falsePositivesCount: falsePositivesExcluded.length,
  falsePositivesExcluded,
  conclusion: findings.length === 0 ? "PASS - Zero fabricated business fallbacks, fake statuses, or mock IDs found in production code." : "FAIL - Unresolved real-data integrity defects detected."
};

console.log(JSON.stringify(report, null, 2));
fs.writeFileSync('scratch/expanded_real_data_audit.json', JSON.stringify(report, null, 2));
