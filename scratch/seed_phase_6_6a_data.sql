USE turfmanagementsystem;

SET FOREIGN_KEY_CHECKS = 0;

-- 1. Update existing facility rating
UPDATE facility SET rating = 4.7 WHERE facility_id = 'FAC909967';

-- 2. Insert users for additional turf owners and managers (password: Password@123)
INSERT IGNORE INTO users (user_id, email, name, phone, status, password) VALUES
('USR_DEMO_OWNER2', 'demo.owner2@turfmanagement.local', 'Koramangala Owner', '9000000012', 'ACTIVE', '$2a$10$0lQ4wlJT2E0mfRFLDx3hquaCNCFSwo9CiessaobwtThMLkmJiYSJq'),
('USR_DEMO_MANAGER2', 'demo.manager2@turfmanagement.local', 'Koramangala Manager', '9000000014', 'ACTIVE', '$2a$10$0lQ4wlJT2E0mfRFLDx3hquaCNCFSwo9CiessaobwtThMLkmJiYSJq'),
('USR_DEMO_OWNER3', 'demo.owner3@turfmanagement.local', 'HSR Owner', '9000000022', 'ACTIVE', '$2a$10$0lQ4wlJT2E0mfRFLDx3hquaCNCFSwo9CiessaobwtThMLkmJiYSJq'),
('USR_DEMO_MANAGER3', 'demo.manager3@turfmanagement.local', 'HSR Manager', '9000000024', 'ACTIVE', '$2a$10$0lQ4wlJT2E0mfRFLDx3hquaCNCFSwo9CiessaobwtThMLkmJiYSJq'),
('USR_DEMO_OWNER4', 'demo.owner4@turfmanagement.local', 'Whitefield Owner', '9000000032', 'ACTIVE', '$2a$10$0lQ4wlJT2E0mfRFLDx3hquaCNCFSwo9CiessaobwtThMLkmJiYSJq'),
('USR_DEMO_MANAGER4', 'demo.manager4@turfmanagement.local', 'Whitefield Manager', '9000000034', 'ACTIVE', '$2a$10$0lQ4wlJT2E0mfRFLDx3hquaCNCFSwo9CiessaobwtThMLkmJiYSJq');

-- 3. Insert Turf Owners
INSERT IGNORE INTO turf_owner (turf_owner_id, email, name, phone, status, user_id) VALUES
('TFO_DEMO_OWNER2', 'demo.owner2@turfmanagement.local', 'Koramangala Owner', '9000000012', 'ACTIVE', 'USR_DEMO_OWNER2'),
('TFO_DEMO_OWNER3', 'demo.owner3@turfmanagement.local', 'HSR Owner', '9000000022', 'ACTIVE', 'USR_DEMO_OWNER3'),
('TFO_DEMO_OWNER4', 'demo.owner4@turfmanagement.local', 'Whitefield Owner', '9000000032', 'ACTIVE', 'USR_DEMO_OWNER4');

-- 4. Insert Turf Managers
INSERT IGNORE INTO turf_manager (turf_manager_id, email, name, phone, status, user_id) VALUES
('TFM_DEMO_MANAGER2', 'demo.manager2@turfmanagement.local', 'Koramangala Manager', '9000000014', 'ACTIVE', 'USR_DEMO_MANAGER2'),
('TFM_DEMO_MANAGER3', 'demo.manager3@turfmanagement.local', 'HSR Manager', '9000000024', 'ACTIVE', 'USR_DEMO_MANAGER3'),
('TFM_DEMO_MANAGER4', 'demo.manager4@turfmanagement.local', 'Whitefield Manager', '9000000034', 'ACTIVE', 'USR_DEMO_MANAGER4');

-- 5. Insert Facilities in Bangalore
INSERT IGNORE INTO facility (
    facility_id, name, turf_owner_id, turf_manager_id, location, address, locality, city, state,
    capacity, opening_time, closing_time, base_price, rules, rating, availability, status
) VALUES
(
    'FAC_KORAMANGALA_01',
    'Koramangala Champions Turf',
    'TFO_DEMO_OWNER2',
    'TFM_DEMO_MANAGER2',
    'Koramangala 5th Block',
    '80 Feet Road, 5th Block, Koramangala',
    'Koramangala',
    'Bangalore',
    'Karnataka',
    16,
    '06:00:00',
    '23:00:00',
    1500.00,
    'Proper sports shoes required. No chewing gum on turf. Report 10 minutes prior.',
    4.8,
    TRUE,
    'ACTIVE'
),
(
    'FAC_HSR_01',
    'HSR Layout Premier Arena',
    'TFO_DEMO_OWNER3',
    'TFM_DEMO_MANAGER3',
    'HSR Sector 2',
    '27th Main, Sector 2, HSR Layout',
    'HSR Layout',
    'Bangalore',
    'Karnataka',
    14,
    '07:00:00',
    '22:00:00',
    900.00,
    'Non-marking shoes only for court. Respect allocated slot timing strictly.',
    4.3,
    TRUE,
    'ACTIVE'
),
(
    'FAC_WHITEFIELD_01',
    'Whitefield Sports Hub',
    'TFO_DEMO_OWNER4',
    'TFM_DEMO_MANAGER4',
    'ITPL Main Road',
    'Whitefield Main Road, Near ITPL',
    'Whitefield',
    'Bangalore',
    'Karnataka',
    22,
    '06:00:00',
    '23:00:00',
    1800.00,
    'All players must sign in at desk. Full sports gear mandatory.',
    4.9,
    TRUE,
    'ACTIVE'
);

-- 6. Insert Sports
INSERT IGNORE INTO sport (sport_id, name, description, status) VALUES
('SPT_CRICKET_01', 'Cricket', 'Box cricket and cricket ground pitch', 'ACTIVE'),
('SPT_BADMINTON_01', 'Badminton', 'Professional synthetic badminton court', 'ACTIVE');

-- 7. Insert Amenities
INSERT IGNORE INTO amenity (amenity_id, name, description, status) VALUES
('AMN_PARKING_01', 'Parking', 'Designated on-site four-wheeler and two-wheeler parking', 'ACTIVE'),
('AMN_LIGHTS_01', 'Floodlights', 'High-intensity professional match floodlights', 'ACTIVE'),
('AMN_CHANGING_01', 'Changing Rooms', 'Clean private changing rooms and shower facility', 'ACTIVE'),
('AMN_WATER_01', 'Drinking Water', 'Purified mineral drinking water dispenser', 'ACTIVE');

-- 8. Map Sports to Facilities (turf_sport)
INSERT IGNORE INTO turf_sport (turf_sport_id, facility_id, sport_id, status) VALUES
('TFSPR_DEMO_CRICKET', 'FAC909967', 'SPT_CRICKET_01', 'ACTIVE'),
('TFSPR_DEMO_BADMINTON', 'FAC909967', 'SPT_BADMINTON_01', 'ACTIVE'),
('TFSPR_KOR_FOOTBALL', 'FAC_KORAMANGALA_01', 'SPR875749', 'ACTIVE'),
('TFSPR_KOR_CRICKET', 'FAC_KORAMANGALA_01', 'SPT_CRICKET_01', 'ACTIVE'),
('TFSPR_HSR_BADMINTON', 'FAC_HSR_01', 'SPT_BADMINTON_01', 'ACTIVE'),
('TFSPR_WF_FOOTBALL', 'FAC_WHITEFIELD_01', 'SPR875749', 'ACTIVE'),
('TFSPR_WF_CRICKET', 'FAC_WHITEFIELD_01', 'SPT_CRICKET_01', 'ACTIVE');

-- 9. Map Amenities to Facilities (turf_amenity)
INSERT IGNORE INTO turf_amenity (turf_amenity_id, facility_id, amenity_id, status) VALUES
('TFAMN_DEMO_01', 'FAC909967', 'AMN_PARKING_01', 'ACTIVE'),
('TFAMN_DEMO_02', 'FAC909967', 'AMN_LIGHTS_01', 'ACTIVE'),
('TFAMN_DEMO_03', 'FAC909967', 'AMN_CHANGING_01', 'ACTIVE'),
('TFAMN_DEMO_04', 'FAC909967', 'AMN_WATER_01', 'ACTIVE'),
('TFAMN_KOR_01', 'FAC_KORAMANGALA_01', 'AMN_PARKING_01', 'ACTIVE'),
('TFAMN_KOR_02', 'FAC_KORAMANGALA_01', 'AMN_LIGHTS_01', 'ACTIVE'),
('TFAMN_KOR_03', 'FAC_KORAMANGALA_01', 'AMN_WATER_01', 'ACTIVE'),
('TFAMN_HSR_01', 'FAC_HSR_01', 'AMN_LIGHTS_01', 'ACTIVE'),
('TFAMN_HSR_02', 'FAC_HSR_01', 'AMN_CHANGING_01', 'ACTIVE'),
('TFAMN_WF_01', 'FAC_WHITEFIELD_01', 'AMN_PARKING_01', 'ACTIVE'),
('TFAMN_WF_02', 'FAC_WHITEFIELD_01', 'AMN_LIGHTS_01', 'ACTIVE'),
('TFAMN_WF_03', 'FAC_WHITEFIELD_01', 'AMN_CHANGING_01', 'ACTIVE'),
('TFAMN_WF_04', 'FAC_WHITEFIELD_01', 'AMN_WATER_01', 'ACTIVE');

-- 10. Insert Facility Images (Using actual files in uploads/facilities/)
-- FAC909967: Has primary image + night image
-- FAC_KORAMANGALA_01: Has primary image
-- FAC_HSR_01: Has primary image
-- FAC_WHITEFIELD_01: ZERO images (for neutral fallback demonstration)
INSERT IGNORE INTO facility_images (image_id, content_type, image_path, is_primary, uploaded_at, facility_id) VALUES
('IMG_FAC909967_01', 'image/jpeg', 'fac909967_main_turf.jpg', 1, NOW(), 'FAC909967'),
('IMG_FAC909967_02', 'image/jpeg', 'fac909967_night_arena.jpg', 0, NOW(), 'FAC909967'),
('IMG_KOR_01', 'image/jpeg', 'koramangala_champions.jpg', 1, NOW(), 'FAC_KORAMANGALA_01'),
('IMG_HSR_01', 'image/jpeg', 'hsr_premier.jpg', 1, NOW(), 'FAC_HSR_01');

SET FOREIGN_KEY_CHECKS = 1;
