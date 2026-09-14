import os
import zipfile

zip_filename = 'turfmanagementsystem_phase6_6e.zip'
print(f"Creating {zip_filename}...")

# Directories and files to include
include_paths = [
    'src',
    'frontend/src',
    'frontend/package.json',
    'frontend/angular.json',
    'frontend/tsconfig.json',
    'frontend/tsconfig.app.json',
    'pom.xml',
    'Phase_6_Status_Tracker.xlsx',
    'Phase_6_Objective_Tracker.xlsx',
    'tracker.xlsx',
    'final_report_phase_6_6e.md',
    'scratch/evidence',
    'scratch/seed_phase_6_6e_data.sql',
    'scratch/verify_phase_6_6e_real_stack.js'
]

with zipfile.ZipFile(zip_filename, 'w', zipfile.ZIP_DEFLATED) as zipf:
    for item in include_paths:
        if os.path.isdir(item):
            for root, dirs, files in os.walk(item):
                # Skip target, node_modules, .angular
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
