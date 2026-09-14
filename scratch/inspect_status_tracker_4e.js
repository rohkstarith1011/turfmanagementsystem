const XLSX = require('xlsx');

const workbook = XLSX.readFile('Phase_4_Subphase_Status_Tracker.xlsx');
console.log('Sheet Names:', workbook.SheetNames);
const sheet = workbook.Sheets[workbook.SheetNames[0]];
const data = XLSX.utils.sheet_to_json(sheet, { header: 1 });

console.log('Header row:', data[0]);
for (let i = 1; i < data.length; i++) {
  const row = data[i];
  if (row && (row[0]?.toString().startsWith('P4-4') || row[0]?.toString().startsWith('P4-5'))) {
    console.log(`Row ${i + 1}:`, row);
  }
}
