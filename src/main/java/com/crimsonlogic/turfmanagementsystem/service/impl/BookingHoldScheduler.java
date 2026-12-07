package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Admin;
import com.crimsonlogic.turfmanagementsystem.entity.AuditLog;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.MockOrder;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus;
import com.crimsonlogic.turfmanagementsystem.repository.AdminRepository;
import com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.MockOrderRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PaymentRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Releases unpaid PENDING bookings once their 1-minute (configurable) payment hold expires.
 *
 * <p>Previously expiry was only evaluated lazily when a player opened a booking or attempted
 * payment, which left stale PENDING rows behind. This sweeper runs in the background so slots
 * become available again even if nobody touches the booking.</p>
 */
@Component
public class BookingHoldScheduler {

    private static final Logger log = LoggerFactory.getLogger(BookingHoldScheduler.class);

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final MockOrderRepository mockOrderRepository;
    private final AuditLogRepository auditLogRepository;
    private final AdminRepository adminRepository;
    private final INotificationService notificationService;

    @Value("${booking.hold.sweep-batch-size:200}")
    private int batchSize;

    public BookingHoldScheduler(BookingRepository bookingRepository,
                                PaymentRepository paymentRepository,
                                MockOrderRepository mockOrderRepository,
                                AuditLogRepository auditLogRepository,
                                AdminRepository adminRepository,
                                INotificationService notificationService) {
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.mockOrderRepository = mockOrderRepository;
        this.auditLogRepository = auditLogRepository;
        this.adminRepository = adminRepository;
        this.notificationService = notificationService;
    }

    @Scheduled(
            fixedDelayString = "${booking.hold.sweep-delay-ms:30000}",
            initialDelayString = "${booking.hold.sweep-initial-delay-ms:15000}")
    @Transactional
    public void releaseExpiredHolds() {
        LocalDateTime now = LocalDateTime.now();
        List<Booking> expiredBookings = bookingRepository.findExpiredPendingHoldsForUpdate(
                now, PageRequest.of(0, Math.max(1, batchSize)));

        if (expiredBookings.isEmpty()) {
            return;
        }

        User systemActor = resolveSystemActor();
        int released = 0;

        for (Booking booking : expiredBookings) {
            if (hasSuccessfulPayment(booking.getBookingId())) {
                // A payment slipped in before the sweeper locked the row: keep the booking.
                continue;
            }

            booking.setStatus(BookingStatus.CANCELLED);
            booking.setUpdatedAt(now);
            bookingRepository.save(booking);

            cancelOpenMockOrders(booking.getBookingId());
            notifyPlayer(booking);
            writeAudit(booking, systemActor, now);
            released++;
        }

        if (released > 0) {
            log.info("Released {} expired unpaid booking hold(s)", released);
        }
    }

    private boolean hasSuccessfulPayment(String bookingId) {
        return paymentRepository.findByBookingBookingId(bookingId).stream()
                .anyMatch(payment -> payment.getStatus() == PaymentStatus.SUCCESS);
    }

    private void cancelOpenMockOrders(String bookingId) {
        List<MockOrder> openOrders = mockOrderRepository.findByBookingIdAndStatus(bookingId, "CREATED");
        if (openOrders.isEmpty()) {
            return;
        }
        openOrders.forEach(order -> order.setStatus("CANCELLED"));
        mockOrderRepository.saveAll(openOrders);
    }

    private void notifyPlayer(Booking booking) {
        if (booking.getPlayer() == null || booking.getPlayer().getUser() == null) {
            return;
        }

        String facilityName = "your turf";
        String playingAreaName = "";
        if (booking.getSlot() != null && booking.getSlot().getPlayingArea() != null) {
            var playingArea = booking.getSlot().getPlayingArea();
            if (playingArea.getName() != null && !playingArea.getName().isBlank()) {
                playingAreaName = " - " + playingArea.getName();
            }
            if (playingArea.getFacility() != null && playingArea.getFacility().getName() != null) {
                facilityName = playingArea.getFacility().getName();
            }
        }

        NotificationRequestDTO notification = new NotificationRequestDTO();
        notification.setUserId(booking.getPlayer().getUser().getUserId());
        notification.setTitle("Booking hold expired");
        notification.setMessage(String.format(
                "Your payment window for %s%s on %s (%s - %s) expired. The slot has been released. Please book again.",
                facilityName,
                playingAreaName,
                booking.getBookingDate(),
                booking.getStartTime(),
                booking.getEndTime()));
        notification.setType("BOOKING_HOLD_EXPIRED");
        notificationService.createNotification(notification);
    }

    private void writeAudit(Booking booking, User actor, LocalDateTime now) {
        if (actor == null) {
            return;
        }
        AuditLog auditLog = new AuditLog();
        auditLog.setEntityType("BOOKING");
        auditLog.setEntityId(booking.getBookingId());
        auditLog.setAction("HOLD_EXPIRED");
        auditLog.setOldValue(BookingStatus.PENDING.name());
        auditLog.setNewValue(BookingStatus.CANCELLED.name());
        auditLog.setPerformedBy(actor);
        auditLog.setTimestamp(now);
        auditLogRepository.save(auditLog);
    }

    /**
     * Audit rows require a non-null actor. Use the first administrator as the system actor,
     * falling back to no audit row when the database has no admin yet.
     */
    private User resolveSystemActor() {
        return adminRepository.findAll().stream()
                .findFirst()
                .map(Admin::getUser)
                .orElse(null);
    }
}
