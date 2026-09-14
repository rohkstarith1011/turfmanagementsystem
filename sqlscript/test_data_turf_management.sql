/* ============================================================
   TURF MANAGEMENT SYSTEM
   PRESENTATION DEMO DATABASE
   ============================================================

   PURPOSE
   -------
   Creates the presentation database and, once the Spring Boot
   application has created the JPA schema, seeds deterministic
   demo data for:

       OWNER
          -> FACILITY
          -> PENDING_APPROVAL

       ADMIN
          -> facility approval

       PLAYER
          -> Bangalore discovery
          -> sport
          -> playing area
          -> date
          -> slots
          -> booking

   IMPORTANT
   ---------
   This script is intentionally idempotent.

   RUN #1:
       Creates the database.
       If Spring Boot has not created the tables yet, seeding is
       skipped safely.

   RUN #2:
       After Spring Boot has started once and created the tables,
       run this same file again.
       Demo data will then be inserted.

   DEMO PASSWORD FOR ALL SEEDED USERS:
       Password@123

   ============================================================ */


DROP DATABASE IF EXISTS turfmanagementsystem;

CREATE DATABASE turfmanagementsystem
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE turfmanagementsystem;


/* ============================================================
   SEED PROCEDURE
   ============================================================ */

DELIMITER $$

DROP PROCEDURE IF EXISTS seed_presentation_demo_data $$

CREATE PROCEDURE seed_presentation_demo_data()
BEGIN

    DECLARE required_tables INT DEFAULT 0;

    /*
       We need the JPA-created tables before inserting anything.
       This allows the same SQL file to be executed safely before
       and after Spring Boot starts.
    */

    SELECT COUNT(*)
    INTO required_tables
    FROM information_schema.tables
    WHERE table_schema = DATABASE()
      AND table_name IN
      (
          'users',
          'role',
          'user_role',
          'player',
          'turf_owner',
          'turf_manager',
          'admin',
          'facility',
          'sport',
          'amenity',
          'turf_sport',
          'turf_amenity',
          'playing_area',
          'slot'
      );


    IF required_tables < 14 THEN

        SELECT
            'DATABASE CREATED. JPA TABLES NOT READY YET. START SPRING BOOT ONCE, THEN RUN presentation_demo.sql AGAIN.' AS MESSAGE;

    ELSE

        /* ====================================================
           FOREIGN KEY SAFETY
           ==================================================== */

        SET FOREIGN_KEY_CHECKS = 0;


        /* ====================================================
           1. ROLES
           ==================================================== */

        INSERT IGNORE INTO role
            (role_id, role_name)
        VALUES
            ('ROLE_DEMO_PLAYER',  'PLAYER'),
            ('ROLE_DEMO_OWNER',   'OWNER'),
            ('ROLE_DEMO_MANAGER', 'MANAGER'),
            ('ROLE_DEMO_ADMIN',   'ADMIN'),
            ('ROLE_DEMO_COACH',   'COACH');


        /* ====================================================
           2. USERS
           ====================================================

           BCrypt hash corresponds to:

               Password@123

           All demo users use the same password for ease of
           presentation.
        */

        INSERT IGNORE INTO users
            (user_id, name, email, phone, status, password)
        VALUES

            (
                'USR_DEMO_PLAYER',
                'Demo Player',
                'demo.player@turfmanagement.local',
                '9000000001',
                'ACTIVE',
                '$2y$10$Zi7tRpp80eSsNYHrD6k7..6FlHAu7j9ZqS/BkKz1/jCmwu.utqF7.'
            ),

            (
                'USR_DEMO_OWNER',
                'Demo Turf Owner',
                'demo.owner@turfmanagement.local',
                '9000000002',
                'ACTIVE',
                '$2y$10$Zi7tRpp80eSsNYHrD6k7..6FlHAu7j9ZqS/BkKz1/jCmwu.utqF7.'
            ),

            (
                'USR_DEMO_OWNER2',
                'Demo Facility Owner',
                'demo.owner2@turfmanagement.local',
                '9000000003',
                'ACTIVE',
                '$2y$10$Zi7tRpp80eSsNYHrD6k7..6FlHAu7j9ZqS/BkKz1/jCmwu.utqF7.'
            ),

            (
                'USR_DEMO_MANAGER',
                'Demo Turf Manager',
                'demo.manager@turfmanagement.local',
                '9000000004',
                'ACTIVE',
                '$2y$10$Zi7tRpp80eSsNYHrD6k7..6FlHAu7j9ZqS/BkKz1/jCmwu.utqF7.'
            ),

            (
                'USR_DEMO_MANAGER2',
                'Demo Facility Manager',
                'demo.manager2@turfmanagement.local',
                '9000000005',
                'ACTIVE',
                '$2y$10$Zi7tRpp80eSsNYHrD6k7..6FlHAu7j9ZqS/BkKz1/jCmwu.utqF7.'
            ),

            (
                'USR_DEMO_ADMIN',
                'Demo Administrator',
                'demo.admin@turfmanagement.local',
                '9000000006',
                'ACTIVE',
                '$2y$10$Zi7tRpp80eSsNYHrD6k7..6FlHAu7j9ZqS/BkKz1/jCmwu.utqF7.'
            );


        /* ====================================================
           3. USER ROLES
           ==================================================== */

        INSERT IGNORE INTO user_role
            (user_role_id, user_id, role_id, status)
        VALUES

            (
                'USRL_DEMO_PLAYER',
                'USR_DEMO_PLAYER',
                'ROLE_DEMO_PLAYER',
                'ACTIVE'
            ),

            (
                'USRL_DEMO_OWNER',
                'USR_DEMO_OWNER',
                'ROLE_DEMO_OWNER',
                'ACTIVE'
            ),

            (
                'USRL_DEMO_OWNER2',
                'USR_DEMO_OWNER2',
                'ROLE_DEMO_OWNER',
                'ACTIVE'
            ),

            (
                'USRL_DEMO_MANAGER',
                'USR_DEMO_MANAGER',
                'ROLE_DEMO_MANAGER',
                'ACTIVE'
            ),

            (
                'USRL_DEMO_MANAGER2',
                'USR_DEMO_MANAGER2',
                'ROLE_DEMO_MANAGER',
                'ACTIVE'
            ),

            (
                'USRL_DEMO_ADMIN',
                'USR_DEMO_ADMIN',
                'ROLE_DEMO_ADMIN',
                'ACTIVE'
            );


        /* ====================================================
           4. PLAYER PROFILE
           ==================================================== */

        INSERT IGNORE INTO player
            (
                player_id,
                user_id,
                name,
                email,
                phone,
                status,
                locality,
                skill_level,
                preferred_sports
            )
        VALUES
            (
                'PLY_DEMO_PLAYER',
                'USR_DEMO_PLAYER',
                'Demo Player',
                'demo.player@turfmanagement.local',
                '9000000001',
                'ACTIVE',
                'Indiranagar',
                'INTERMEDIATE',
                'Football, Cricket, Badminton'
            );


        /* ====================================================
           5. TURF OWNER PROFILES
           ==================================================== */

        INSERT IGNORE INTO turf_owner
            (
                turf_owner_id,
                user_id,
                name,
                email,
                phone,
                status
            )
        VALUES

            (
                'TFO_DEMO_OWNER',
                'USR_DEMO_OWNER',
                'Demo Turf Owner',
                'demo.owner@turfmanagement.local',
                '9000000002',
                'ACTIVE'
            ),

            (
                'TFO_DEMO_OWNER2',
                'USR_DEMO_OWNER2',
                'Demo Facility Owner',
                'demo.owner2@turfmanagement.local',
                '9000000003',
                'ACTIVE'
            );


        /* ====================================================
           6. TURF MANAGER PROFILES
           ==================================================== */

        INSERT IGNORE INTO turf_manager
            (
                turf_manager_id,
                user_id,
                name,
                email,
                phone,
                status
            )
        VALUES

            (
                'TFM_DEMO_MANAGER',
                'USR_DEMO_MANAGER',
                'Demo Turf Manager',
                'demo.manager@turfmanagement.local',
                '9000000004',
                'ACTIVE'
            ),

            (
                'TFM_DEMO_MANAGER2',
                'USR_DEMO_MANAGER2',
                'Demo Facility Manager',
                'demo.manager2@turfmanagement.local',
                '9000000005',
                'ACTIVE'
            );


        /* ====================================================
           7. ADMIN PROFILE
           ==================================================== */

        INSERT IGNORE INTO admin
            (
                admin_id,
                user_id,
                name,
                email,
                phone,
                status
            )
        VALUES
            (
                'ADM_DEMO_ADMIN',
                'USR_DEMO_ADMIN',
                'Demo Administrator',
                'demo.admin@turfmanagement.local',
                '9000000006',
                'ACTIVE'
            );


        /* ====================================================
           8. SPORTS
           ==================================================== */

        INSERT IGNORE INTO sport
            (
                sport_id,
                name,
                description,
                status
            )
        VALUES

            (
                'SPT_DEMO_FOOTBALL',
                'Football',
                'Football turf booking',
                'ACTIVE'
            ),

            (
                'SPT_DEMO_CRICKET',
                'Cricket',
                'Box cricket and cricket ground booking',
                'ACTIVE'
            ),

            (
                'SPT_DEMO_BADMINTON',
                'Badminton',
                'Badminton court booking',
                'ACTIVE'
            );


        /* ====================================================
           9. AMENITIES
           ==================================================== */

        INSERT IGNORE INTO amenity
            (
                amenity_id,
                name,
                description,
                status
            )
        VALUES

            (
                'AMN_DEMO_PARKING',
                'Parking',
                'On-site parking facility',
                'ACTIVE'
            ),

            (
                'AMN_DEMO_LIGHTS',
                'Floodlights',
                'High-quality floodlights for evening games',
                'ACTIVE'
            ),

            (
                'AMN_DEMO_CHANGING',
                'Changing Room',
                'Changing room facility for players',
                'ACTIVE'
            ),

            (
                'AMN_DEMO_WATER',
                'Drinking Water',
                'Drinking water facility',
                'ACTIVE'
            );


        /* ====================================================
           10. ACTIVE PRESENTATION FACILITY
           ====================================================

           This is the facility players will discover.

           It is deliberately ACTIVE + available so that the
           player flow can be tested immediately.

           The OWNER2 + MANAGER2 pair remains unused so we can
           demonstrate creating a NEW facility through the UI.
        */

        INSERT IGNORE INTO facility
            (
                facility_id,
                name,
                turf_owner_id,
                turf_manager_id,
                location,
                address,
                locality,
                city,
                state,
                capacity,
                opening_time,
                closing_time,
                base_price,
                rules,
                rating,
                availability,
                status
            )
        VALUES
            (
                'FAC_DEMO_ACTIVE',

                'Bangalore Sports Arena',

                'TFO_DEMO_OWNER',
                'TFM_DEMO_MANAGER',

                'Indiranagar',
                '100 Feet Road, Indiranagar',
                'Indiranagar',
                'Bangalore',
                'Karnataka',

                20,

                '06:00:00',
                '23:00:00',

                1200.00,

                'Players must arrive 10 minutes before the slot. Sports shoes are mandatory. No outside food is permitted. Please follow facility safety rules.',

                4.6,

                TRUE,

                'ACTIVE'
            );


        /* ====================================================
           11. TURF SPORTS
           ==================================================== */

        INSERT IGNORE INTO turf_sport
            (
                turf_sport_id,
                facility_id,
                sport_id,
                status
            )
        VALUES

            (
                'TFSPR_DEMO_FOOTBALL',
                'FAC_DEMO_ACTIVE',
                'SPT_DEMO_FOOTBALL',
                'ACTIVE'
            ),

            (
                'TFSPR_DEMO_CRICKET',
                'FAC_DEMO_ACTIVE',
                'SPT_DEMO_CRICKET',
                'ACTIVE'
            ),

            (
                'TFSPR_DEMO_BADMINTON',
                'FAC_DEMO_ACTIVE',
                'SPT_DEMO_BADMINTON',
                'ACTIVE'
            );


        /* ====================================================
           12. FACILITY AMENITIES
           ==================================================== */

        INSERT IGNORE INTO turf_amenity
            (
                turf_amenity_id,
                facility_id,
                amenity_id,
                status
            )
        VALUES

            (
                'TFAMN_DEMO_PARKING',
                'FAC_DEMO_ACTIVE',
                'AMN_DEMO_PARKING',
                'ACTIVE'
            ),

            (
                'TFAMN_DEMO_LIGHTS',
                'FAC_DEMO_ACTIVE',
                'AMN_DEMO_LIGHTS',
                'ACTIVE'
            ),

            (
                'TFAMN_DEMO_CHANGING',
                'FAC_DEMO_ACTIVE',
                'AMN_DEMO_CHANGING',
                'ACTIVE'
            ),

            (
                'TFAMN_DEMO_WATER',
                'FAC_DEMO_ACTIVE',
                'AMN_DEMO_WATER',
                'ACTIVE'
            );


        /* ====================================================
           13. PLAYING AREAS
           ==================================================== */

        INSERT IGNORE INTO playing_area
            (
                playing_area_id,
                facility_id,
                turf_sport_id,
                name,
                description,
                status
            )
        VALUES

            (
                'PLA_DEMO_FOOTBALL_1',
                'FAC_DEMO_ACTIVE',
                'TFSPR_DEMO_FOOTBALL',
                'Football Turf 1',
                '7-a-side artificial football turf',
                'ACTIVE'
            ),

            (
                'PLA_DEMO_FOOTBALL_2',
                'FAC_DEMO_ACTIVE',
                'TFSPR_DEMO_FOOTBALL',
                'Football Turf 2',
                '5-a-side artificial football turf',
                'ACTIVE'
            ),

            (
                'PLA_DEMO_CRICKET_1',
                'FAC_DEMO_ACTIVE',
                'TFSPR_DEMO_CRICKET',
                'Box Cricket Arena',
                'Indoor-style box cricket playing area',
                'ACTIVE'
            ),

            (
                'PLA_DEMO_BADMINTON_1',
                'FAC_DEMO_ACTIVE',
                'TFSPR_DEMO_BADMINTON',
                'Badminton Court 1',
                'Professional badminton court',
                'ACTIVE'
            );


        /* ====================================================
           14. SLOTS — 15 SEP 2026
           ====================================================

           Football Turf 1:
               18:00 AVAILABLE
               19:00 AVAILABLE
               20:00 BOOKED
               21:00 BLOCKED

           This deliberately gives us multiple UI states to
           demonstrate.
        */

        INSERT IGNORE INTO slot
            (
                slot_id,
                playing_area_id,
                slot_date,
                start_time,
                end_time,
                status
            )
        VALUES

            (
                'SLT_DEMO_F1_1800',
                'PLA_DEMO_FOOTBALL_1',
                '2026-09-15',
                '18:00:00',
                '19:00:00',
                'AVAILABLE'
            ),

            (
                'SLT_DEMO_F1_1900',
                'PLA_DEMO_FOOTBALL_1',
                '2026-09-15',
                '19:00:00',
                '20:00:00',
                'AVAILABLE'
            ),

            (
                'SLT_DEMO_F1_2000',
                'PLA_DEMO_FOOTBALL_1',
                '2026-09-15',
                '20:00:00',
                '21:00:00',
                'BOOKED'
            ),

            (
                'SLT_DEMO_F1_2100',
                'PLA_DEMO_FOOTBALL_1',
                '2026-09-15',
                '21:00:00',
                '22:00:00',
                'BLOCKED'
            );


        /* ====================================================
           15. SLOTS — SECOND FOOTBALL AREA
           ==================================================== */

        INSERT IGNORE INTO slot
            (
                slot_id,
                playing_area_id,
                slot_date,
                start_time,
                end_time,
                status
            )
        VALUES

            (
                'SLT_DEMO_F2_1800',
                'PLA_DEMO_FOOTBALL_2',
                '2026-09-15',
                '18:00:00',
                '19:00:00',
                'AVAILABLE'
            ),

            (
                'SLT_DEMO_F2_1900',
                'PLA_DEMO_FOOTBALL_2',
                '2026-09-15',
                '19:00:00',
                '20:00:00',
                'AVAILABLE'
            ),

            (
                'SLT_DEMO_F2_2000',
                'PLA_DEMO_FOOTBALL_2',
                '2026-09-15',
                '20:00:00',
                '21:00:00',
                'AVAILABLE'
            );


        /* ====================================================
           16. CRICKET SLOTS
           ==================================================== */

        INSERT IGNORE INTO slot
            (
                slot_id,
                playing_area_id,
                slot_date,
                start_time,
                end_time,
                status
            )
        VALUES

            (
                'SLT_DEMO_C1_1800',
                'PLA_DEMO_CRICKET_1',
                '2026-09-15',
                '18:00:00',
                '19:00:00',
                'AVAILABLE'
            ),

            (
                'SLT_DEMO_C1_1900',
                'PLA_DEMO_CRICKET_1',
                '2026-09-15',
                '19:00:00',
                '20:00:00',
                'AVAILABLE'
            ),

            (
                'SLT_DEMO_C1_2000',
                'PLA_DEMO_CRICKET_1',
                '2026-09-15',
                '20:00:00',
                '21:00:00',
                'AVAILABLE'
            );


        /* ====================================================
           17. BADMINTON SLOTS
           ==================================================== */

        INSERT IGNORE INTO slot
            (
                slot_id,
                playing_area_id,
                slot_date,
                start_time,
                end_time,
                status
            )
        VALUES

            (
                'SLT_DEMO_B1_1800',
                'PLA_DEMO_BADMINTON_1',
                '2026-09-15',
                '18:00:00',
                '19:00:00',
                'AVAILABLE'
            ),

            (
                'SLT_DEMO_B1_1900',
                'PLA_DEMO_BADMINTON_1',
                '2026-09-15',
                '19:00:00',
                '20:00:00',
                'AVAILABLE'
            );


        /* ====================================================
           18. SLOTS — 16 SEP 2026
           ====================================================

           Gives us another date to demonstrate the date picker.
        */

        INSERT IGNORE INTO slot
            (
                slot_id,
                playing_area_id,
                slot_date,
                start_time,
                end_time,
                status
            )
        VALUES

            (
                'SLT_DEMO_F1_NEXT_1800',
                'PLA_DEMO_FOOTBALL_1',
                '2026-09-16',
                '18:00:00',
                '19:00:00',
                'AVAILABLE'
            ),

            (
                'SLT_DEMO_F1_NEXT_1900',
                'PLA_DEMO_FOOTBALL_1',
                '2026-09-16',
                '19:00:00',
                '20:00:00',
                'AVAILABLE'
            ),

            (
                'SLT_DEMO_F1_NEXT_2000',
                'PLA_DEMO_FOOTBALL_1',
                '2026-09-16',
                '20:00:00',
                '21:00:00',
                'AVAILABLE'
            );


        /* ====================================================
           RESTORE FK CHECKS
           ==================================================== */

        SET FOREIGN_KEY_CHECKS = 1;


        /* ====================================================
           19. PRESENTATION DATA SUMMARY
           ==================================================== */

        SELECT '============================================' AS INFO;

        SELECT 'PRESENTATION DEMO DATA SEEDED SUCCESSFULLY' AS INFO;

        SELECT '============================================' AS INFO;

        SELECT
            'PLAYER' AS ROLE,
            'demo.player@turfmanagement.local' AS EMAIL,
            'Password@123' AS PASSWORD

        UNION ALL

        SELECT
            'OWNER',
            'demo.owner@turfmanagement.local',
            'Password@123'

        UNION ALL

        SELECT
            'OWNER 2 (for create-facility demo)',
            'demo.owner2@turfmanagement.local',
            'Password@123'

        UNION ALL

        SELECT
            'MANAGER',
            'demo.manager@turfmanagement.local',
            'Password@123'

        UNION ALL

        SELECT
            'MANAGER 2',
            'demo.manager2@turfmanagement.local',
            'Password@123'

        UNION ALL

        SELECT
            'ADMIN',
            'demo.admin@turfmanagement.local',
            'Password@123';


        SELECT
            facility_id,
            name,
            city,
            status,
            availability
        FROM facility
        WHERE facility_id = 'FAC_DEMO_ACTIVE';


        SELECT
            COUNT(*) AS total_demo_slots
        FROM slot
        WHERE slot_id LIKE 'SLT_DEMO_%';


    END IF;

END $$

DELIMITER ;


/* ============================================================
   EXECUTE SEEDER
   ============================================================ */

CALL seed_presentation_demo_data();


/* ============================================================
   CLEANUP
   ============================================================ */

DROP PROCEDURE IF EXISTS seed_presentation_demo_data;