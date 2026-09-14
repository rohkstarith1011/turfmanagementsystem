-- Phase 6 6D Realistic Development Data Seeding
-- Strictly genuine PLAYER and COACH entities

-- 1. Second Demo Player User
INSERT INTO turfmanagementsystem.users (user_id, email, name, phone, status, password)
VALUES ('USR_DEMO_PLAYER2', 'demo.player2@turfmanagement.local', 'Rohan Sharma', '9888877771', 'ACTIVE', '$2a$10$0lQ4wlJT2E0mfRFLDx3hquaCNCFSwo9CiessaobwtThMLkmJiYSJq')
ON DUPLICATE KEY UPDATE name = VALUES(name), status = VALUES(status);

-- 2. Role mapping for Player 2
INSERT INTO turfmanagementsystem.user_role (user_role_id, user_id, role_id, status)
VALUES ('URL_DEMO_PLAYER2', 'USR_DEMO_PLAYER2', 'ROL846930', 'ACTIVE')
ON DUPLICATE KEY UPDATE status = VALUES(status);

-- 3. Genuine Player Profile for Player 2
INSERT INTO turfmanagementsystem.player (player_id, email, name, phone, status, locality, preferred_sports, skill_level, user_id)
VALUES ('PLY_DEMO_PLAYER2', 'demo.player2@turfmanagement.local', 'Rohan Sharma', '9888877771', 'ACTIVE', 'Indiranagar, Bangalore', 'Football', 'INTERMEDIATE', 'USR_DEMO_PLAYER2')
ON DUPLICATE KEY UPDATE status = VALUES(status);

-- 4. Demo Coach User
INSERT INTO turfmanagementsystem.users (user_id, email, name, phone, status, password)
VALUES ('USR_DEMO_COACH', 'demo.coach@turfmanagement.local', 'Coach Rajesh Menon', '9888877772', 'ACTIVE', '$2a$10$0lQ4wlJT2E0mfRFLDx3hquaCNCFSwo9CiessaobwtThMLkmJiYSJq')
ON DUPLICATE KEY UPDATE name = VALUES(name), status = VALUES(status);

-- 5. Role mapping for Coach
INSERT INTO turfmanagementsystem.user_role (user_role_id, user_id, role_id, status)
VALUES ('URL_DEMO_COACH', 'USR_DEMO_COACH', 'ROL692795', 'ACTIVE')
ON DUPLICATE KEY UPDATE status = VALUES(status);

-- 6. Coach Entity
INSERT INTO turfmanagementsystem.coach (coach_id, email, name, phone, specialization, status, turf_sport_id, user_id)
VALUES ('COA_DEMO_01', 'demo.coach@turfmanagement.local', 'Coach Rajesh Menon', '9888877772', 'Football & Tactical Training', 'ACTIVE', 'TFSPR844105', 'USR_DEMO_COACH')
ON DUPLICATE KEY UPDATE status = VALUES(status);

-- 7. Coaching Classes
INSERT INTO turfmanagementsystem.coaching_classes (coaching_class_id, class_type, description, end_date, fee, name, registration_limit, start_date, status, coach_id, turf_sport_id)
VALUES 
('CLS_FOOTBALL_01', 'Group', 'Mastering offensive positioning, striking precision, and match tactics', '2026-10-20 09:00:00', 1500.0, 'Striker & Finishing Masterclass', 10, '2026-09-20 07:00:00', 'ACTIVE', 'COA_DEMO_01', 'TFSPR844105')
ON DUPLICATE KEY UPDATE status = VALUES(status), registration_limit = VALUES(registration_limit);

INSERT INTO turfmanagementsystem.coaching_classes (coaching_class_id, class_type, description, end_date, fee, name, registration_limit, start_date, status, coach_id, turf_sport_id)
VALUES 
('CLS_GOALKEEPER_01', 'Individual', 'Intensive goalkeeper reflexes, handling, diving, and penalty saving', '2026-10-22 17:30:00', 2500.0, 'Elite 1-on-1 Goalkeeping Clinic', 1, '2026-09-22 16:00:00', 'ACTIVE', 'COA_DEMO_01', 'TFSPR844105')
ON DUPLICATE KEY UPDATE status = VALUES(status), registration_limit = VALUES(registration_limit);

-- 8. Mark authentic completed booking for Review testing
UPDATE turfmanagementsystem.booking SET status = 'COMPLETED' WHERE booking_id = 'BKI441056';
