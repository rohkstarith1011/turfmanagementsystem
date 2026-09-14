-- Phase 7 Subphase 7A Seed Data: Dedicated Owner & Manager for Facility Creation & Lifecycle Verification
-- Stack: MySQL turfmanagementsystem

-- 1. Ensure primary demo accounts have ACTIVE status and valid role mappings
UPDATE turfmanagementsystem.users SET status = 'ACTIVE' WHERE email IN (
    'demo.owner@turfmanagement.local',
    'demo.manager@turfmanagement.local',
    'demo.owner2@turfmanagement.local',
    'demo.manager2@turfmanagement.local'
);

-- 2. Seed Dedicated Test Owner for P7A-07 (Facility Creation)
INSERT INTO turfmanagementsystem.users (user_id, email, name, password, phone, status)
VALUES (
    'USR_7A_OWNER_NEW',
    'owner.create.7a@turfmanagement.local',
    'Dedicated Create Owner 7A',
    '$2a$10$/skljKysdhRrIOZ1rSgxv.tAuMrRQTVv9qRRRXgHO4pudZ4Jgfp5a',
    '9000000701',
    'ACTIVE'
) ON DUPLICATE KEY UPDATE status = 'ACTIVE', name = 'Dedicated Create Owner 7A';

INSERT INTO turfmanagementsystem.user_role (user_role_id, status, role_id, user_id)
VALUES (
    'UR_7A_OWNER_NEW',
    'ACTIVE',
    'ROL307883',
    'USR_7A_OWNER_NEW'
) ON DUPLICATE KEY UPDATE status = 'ACTIVE';

INSERT INTO turfmanagementsystem.turf_owner (turf_owner_id, email, name, phone, status, user_id)
VALUES (
    'TFO_7A_NEW',
    'owner.create.7a@turfmanagement.local',
    'Dedicated Create Owner 7A',
    '9000000701',
    'ACTIVE',
    'USR_7A_OWNER_NEW'
) ON DUPLICATE KEY UPDATE status = 'ACTIVE', name = 'Dedicated Create Owner 7A';

-- 3. Seed Dedicated Test Manager for P7A-07 (Facility Creation)
INSERT INTO turfmanagementsystem.users (user_id, email, name, password, phone, status)
VALUES (
    'USR_7A_MGR_NEW',
    'manager.create.7a@turfmanagement.local',
    'Dedicated Create Manager 7A',
    '$2a$10$/skljKysdhRrIOZ1rSgxv.tAuMrRQTVv9qRRRXgHO4pudZ4Jgfp5a',
    '9000000702',
    'ACTIVE'
) ON DUPLICATE KEY UPDATE status = 'ACTIVE', name = 'Dedicated Create Manager 7A';

INSERT INTO turfmanagementsystem.user_role (user_role_id, status, role_id, user_id)
VALUES (
    'UR_7A_MGR_NEW',
    'ACTIVE',
    'ROL181597',
    'USR_7A_MGR_NEW'
) ON DUPLICATE KEY UPDATE status = 'ACTIVE';

INSERT INTO turfmanagementsystem.turf_manager (turf_manager_id, email, name, phone, status, user_id)
VALUES (
    'TFM_7A_NEW',
    'manager.create.7a@turfmanagement.local',
    'Dedicated Create Manager 7A',
    '9000000702',
    'ACTIVE',
    'USR_7A_MGR_NEW'
) ON DUPLICATE KEY UPDATE status = 'ACTIVE', name = 'Dedicated Create Manager 7A';

-- Clean up any prior test-created facilities for TFO_7A_NEW so the test starts clean
DELETE FROM turfmanagementsystem.facility_images WHERE facility_id IN (
    SELECT facility_id FROM turfmanagementsystem.facility WHERE turf_owner_id = 'TFO_7A_NEW'
);
DELETE FROM turfmanagementsystem.facility WHERE turf_owner_id = 'TFO_7A_NEW';
