-- Phase 6 6E Cancellation, Reschedule & Regression Test Data
-- Real MySQL seed script for turfmanagementsystem

-- 1. Active Cancellation Policies for facilities
INSERT INTO turfmanagementsystem.cancellation_policies 
(policy_id, facility_id, full_refund_hours, full_refund_percentage, partial_refund_hours, partial_refund_percentage, limited_refund_hours, limited_refund_percentage, minimum_refund_percentage, status)
VALUES
('POL_FAC909967', 'FAC909967', 48, 100.0, 24, 75.0, 12, 50.0, 0.0, 'ACTIVE'),
('POL_HSR_01', 'FAC_HSR_01', 48, 100.0, 24, 75.0, 12, 50.0, 0.0, 'ACTIVE'),
('POL_KORAMANGALA_01', 'FAC_KORAMANGALA_01', 48, 100.0, 24, 75.0, 12, 50.0, 0.0, 'ACTIVE'),
('POL_WHITEFIELD_01', 'FAC_WHITEFIELD_01', 48, 100.0, 24, 75.0, 12, 50.0, 0.0, 'ACTIVE')
ON DUPLICATE KEY UPDATE 
full_refund_hours = VALUES(full_refund_hours),
full_refund_percentage = VALUES(full_refund_percentage),
partial_refund_hours = VALUES(partial_refund_hours),
partial_refund_percentage = VALUES(partial_refund_percentage),
limited_refund_hours = VALUES(limited_refund_hours),
limited_refund_percentage = VALUES(limited_refund_percentage),
minimum_refund_percentage = VALUES(minimum_refund_percentage),
status = VALUES(status);

-- 2. Test Slots on Main Football Pitch (PLA932940)
INSERT INTO turfmanagementsystem.slot (slot_id, slot_date, start_time, end_time, status, playing_area_id)
VALUES
('SLT_6E_CANCEL', '2026-09-22', '10:00:00', '11:30:00', 'ACTIVE', 'PLA932940'),
('SLT_6E_RESCHED_SRC', '2026-09-23', '14:00:00', '15:30:00', 'ACTIVE', 'PLA932940'),
('SLT_6E_RESCHED_DEST', '2026-09-25', '16:00:00', '17:30:00', 'ACTIVE', 'PLA932940'),
('SLT_6E_BLOCKED', '2026-09-26', '18:00:00', '19:30:00', 'ACTIVE', 'PLA932940')
ON DUPLICATE KEY UPDATE status = VALUES(status);

-- 3. Maintenance Block (SlotBlock) on PLA932940 for 2026-09-26 17:30 - 20:00
INSERT INTO turfmanagementsystem.slot_block (slot_block_id, block_date, start_time, end_time, reason, status, playing_area_id)
VALUES
('SB_6E_MAINTENANCE', '2026-09-26', '17:30:00', '20:00:00', 'Turf turfing and floodlight maintenance', 'ACTIVE', 'PLA932940')
ON DUPLICATE KEY UPDATE status = VALUES(status), reason = VALUES(reason);

-- Clean up any prior test cancellation records
DELETE FROM turfmanagementsystem.cancellations WHERE booking_id IN ('BKI_6E_CANCEL', 'BKI_6E_RESCHEDULE');

-- 4. Dedicated Test Bookings for PLY938603
-- Booking A: To be cancelled
INSERT INTO turfmanagementsystem.booking 
(booking_id, booking_date, start_time, end_time, number_of_players, price, discount, tax, total_amount, status, created_at, updated_at, need_coach, player_id, slot_id)
VALUES
('BKI_6E_CANCEL', '2026-09-22', '10:00:00', '11:30:00', 4, 1500.0, 0.0, 0.0, 1500.0, 'CONFIRMED', NOW(), NOW(), 0, 'PLY938603', 'SLT_6E_CANCEL')
ON DUPLICATE KEY UPDATE status = 'CONFIRMED', total_amount = 1500.0, booking_date = '2026-09-22', start_time = '10:00:00', end_time = '11:30:00', slot_id = 'SLT_6E_CANCEL';

-- Payment for Booking A
INSERT INTO turfmanagementsystem.payments
(payment_id, amount, payment_date, payment_method, refund_amount, status, transaction_reference, booking_id)
VALUES
('PAY_6E_CANCEL', 1500.0, NOW(), 'UPI', 0.0, 'SUCCESS', 'TXN_6E_CANCEL_999', 'BKI_6E_CANCEL')
ON DUPLICATE KEY UPDATE status = 'SUCCESS', refund_amount = 0.0;

-- Booking B: To be rescheduled
INSERT INTO turfmanagementsystem.booking 
(booking_id, booking_date, start_time, end_time, number_of_players, price, discount, tax, total_amount, status, created_at, updated_at, need_coach, player_id, slot_id)
VALUES
('BKI_6E_RESCHEDULE', '2026-09-23', '14:00:00', '15:30:00', 4, 1500.0, 0.0, 0.0, 1500.0, 'CONFIRMED', NOW(), NOW(), 0, 'PLY938603', 'SLT_6E_RESCHED_SRC')
ON DUPLICATE KEY UPDATE status = 'CONFIRMED', total_amount = 1500.0, booking_date = '2026-09-23', start_time = '14:00:00', end_time = '15:30:00', slot_id = 'SLT_6E_RESCHED_SRC';

-- Payment for Booking B
INSERT INTO turfmanagementsystem.payments
(payment_id, amount, payment_date, payment_method, refund_amount, status, transaction_reference, booking_id)
VALUES
('PAY_6E_RESCHED', 1500.0, NOW(), 'CREDIT_CARD', 0.0, 'SUCCESS', 'TXN_6E_RESCHED_999', 'BKI_6E_RESCHEDULE')
ON DUPLICATE KEY UPDATE status = 'SUCCESS', refund_amount = 0.0;

