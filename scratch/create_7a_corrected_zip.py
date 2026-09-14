import os
import zipfile

zip_filename = 'turfmanagementsystem_phase7_7a_corrected.zip'
print(f"Creating {zip_filename}...")

include_paths = [
    'src',
    'frontend/src',
    'frontend/package.json',
    'frontend/angular.json',
    'frontend/tsconfig.json',
    'frontend/tsconfig.app.json',
    'pom.xml',
    'Phase_7_Objective_Tracker.xlsx',
    'final_report_phase_7a_role_separation.md',
    'final_report_phase_7_7a.md',
    'scratch/evidence',
    'scratch/seed_phase_7_7a_data.sql',
    'scratch/verify_phase_7a_role_separation.js',
    'scratch/verify_phase_7_7a_real_stack.js'
]

with zipfile.ZipFile(zip_filename, 'w', zipfile.ZIP_DEFLATED) as zipf:
    for item in include_paths:
        if os.path.isdir(item):
            for root, dirs, files in os.walk(item):
                # Exclude temporary, cache, git, build dirs
                if 'target' in root or 'node_modules' in root or '.angular' in root or '.git' in root or 'chrome_' in root:
                    continue
                for file in files:
                    file_path = os.path.join(root, file)
                    arcname = os.path.relpath(file_path, '.')
                    zipf.write(file_path, arcname)
        elif os.path.isfile(item):
            zipf.write(item, item)

file_size = os.path.getsize(zip_filename)
print(f"Archive {zip_filename} created successfully ({file_size} bytes).")
