package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.time.Duration;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CancellationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.CancellationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Cancellation;
import com.crimsonlogic.turfmanagementsystem.entity.CancellationPolicy;
import com.crimsonlogic.turfmanagementsystem.entity.Payment;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.CancellationPolicyRepository;
import com.crimsonlogic.turfmanagementsystem.repository.CancellationRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PaymentRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ICancellationService;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IPaymentService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
public class CancellationServiceImpl
        implements ICancellationService {

    private final BookingRepository bookingRepository;
    private final CancellationRepository cancellationRepository;
    private final CancellationPolicyRepository cancellationPolicyRepository;
    private final PaymentRepository paymentRepository;
    private final IPaymentService paymentService;
    private final com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService notificationService;
    private final com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository;
    private final com.crimsonlogic.turfmanagementsystem.repository.NotificationRepository notificationRepository;

    public CancellationServiceImpl(
            BookingRepository bookingRepository,
            CancellationRepository cancellationRepository,
            CancellationPolicyRepository cancellationPolicyRepository,
            PaymentRepository paymentRepository,
            IPaymentService paymentService,
            com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService notificationService,
            com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository) {

        this(bookingRepository, cancellationRepository, cancellationPolicyRepository, paymentRepository, paymentService, notificationService, auditLogRepository, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public CancellationServiceImpl(
            BookingRepository bookingRepository,
            CancellationRepository cancellationRepository,
            CancellationPolicyRepository cancellationPolicyRepository,
            PaymentRepository paymentRepository,
            IPaymentService paymentService,
            com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService notificationService,
            com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository,
            @org.springframework.beans.factory.annotation.Autowired(required = false)
            com.crimsonlogic.turfmanagementsystem.repository.NotificationRepository notificationRepository) {

        this.bookingRepository = bookingRepository;
        this.cancellationRepository = cancellationRepository;
        this.cancellationPolicyRepository =
                cancellationPolicyRepository;
        this.paymentRepository = paymentRepository;
        this.paymentService = paymentService;
        this.notificationService = notificationService;
        this.auditLogRepository = auditLogRepository;
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional
    public CancellationResponseDTO cancelBooking(
            CancellationRequestDTO requestDTO) {

        // --------------------------------------------------------
        // 1. Find booking with pessimistic lock
        // --------------------------------------------------------

        Booking booking = bookingRepository
                .findByBookingIdForUpdate(
                        requestDTO.getBookingId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found with ID: "
                                + requestDTO.getBookingId()));

        verifyBookingOwnership(booking, requestDTO);

        // --------------------------------------------------------
        // 2. Validate booking status
        // --------------------------------------------------------

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalArgumentException(
                    "Booking is already cancelled");
        }

        if (booking.getStatus() == BookingStatus.COMPLETED) {
            throw new IllegalArgumentException(
                    "Completed booking cannot be cancelled");
        }

        if (booking.getStatus() == BookingStatus.NO_SHOW) {
            throw new IllegalArgumentException(
                    "No-show booking cannot be cancelled");
        }

        // --------------------------------------------------------
        // 3. Prevent duplicate cancellation record
        // --------------------------------------------------------

        if (cancellationRepository
                .findByBookingBookingId(
                        booking.getBookingId())
                .isPresent()) {

            throw new IllegalArgumentException(
                    "Cancellation already exists for booking: "
                    + booking.getBookingId());
        }

        // --------------------------------------------------------
        // 4. Find facility through booking -> slot -> playing area
        // --------------------------------------------------------

        String facilityId = booking
                .getSlot()
                .getPlayingArea()
                .getFacility()
                .getFacilityId();

        // --------------------------------------------------------
        // 5. Find active cancellation policy
        // --------------------------------------------------------

        CancellationPolicy policy =
                cancellationPolicyRepository
                        .findByFacilityFacilityId(facilityId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Cancellation policy not found "
                                        + "for facility: "
                                        + facilityId));

        if (!"ACTIVE".equalsIgnoreCase(
                policy.getStatus())) {

            throw new IllegalArgumentException(
                    "Cancellation policy is not active "
                    + "for facility: " + facilityId);
        }

        // --------------------------------------------------------
        // 6. Calculate hours remaining
        // --------------------------------------------------------

        LocalDateTime bookingDateTime =
                LocalDateTime.of(
                        booking.getBookingDate(),
                        booking.getStartTime());

        LocalDateTime cancelledAt =
                LocalDateTime.now();

        long hoursRemaining = Duration.between(
                cancelledAt,
                bookingDateTime).toHours();

        // --------------------------------------------------------
        // 7. Calculate refund percentage
        // --------------------------------------------------------

        double refundPercentage;

        if (hoursRemaining > policy.getFullRefundHours()) {

            refundPercentage =
                    policy.getFullRefundPercentage();

        } else if (hoursRemaining >=
                policy.getPartialRefundHours()) {

            refundPercentage =
                    policy.getPartialRefundPercentage();

        } else if (hoursRemaining >=
                policy.getLimitedRefundHours()) {

            refundPercentage =
                    policy.getLimitedRefundPercentage();

        } else {

            refundPercentage =
                    policy.getMinimumRefundPercentage();
        }

        // --------------------------------------------------------
        // 8. Calculate refund amount
        // --------------------------------------------------------

        double refundAmount =
                booking.getTotalAmount()
                        * refundPercentage / 100.0;

        // Avoid floating point values such as 1499.999999
        refundAmount =
                Math.round(refundAmount * 100.0) / 100.0;

        // --------------------------------------------------------
        // 9. Refund payment if successful
        // --------------------------------------------------------

        java.util.List<Payment> payments =
                paymentRepository
                        .findByBookingBookingId(
                                booking.getBookingId());
                                
        Payment payment = payments.stream()
                .filter(p -> p.getStatus() == PaymentStatus.SUCCESS)
                .findFirst()
                .orElse(null);

        if (payment != null && refundAmount > 0) {
            paymentService.refundPayment(
                    payment.getPaymentId(), refundAmount);
        }

        // --------------------------------------------------------
        // 10. Update booking status
        // --------------------------------------------------------

        booking.setStatus(
                BookingStatus.CANCELLED);

        booking.setUpdatedAt(
                LocalDateTime.now());

        bookingRepository.save(booking);

        // --------------------------------------------------------
        // 11. Create cancellation record
        // --------------------------------------------------------

        Cancellation cancellation =
                new Cancellation();

        cancellation.setBooking(booking);
        cancellation.setReason(
                requestDTO.getReason());
        cancellation.setCancelledAt(
                cancelledAt);
        cancellation.setRefundAmount(
                refundAmount);
        cancellation.setStatus("COMPLETED");

        Cancellation savedCancellation =
                cancellationRepository.save(
                        cancellation);
                        
        logAudit("BOOKING_CANCELLATION", savedCancellation.getCancellationId(), "CANCELLED", BookingStatus.CONFIRMED.name(), BookingStatus.CANCELLED.name());

        com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO notif = new com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO();
        notif.setUserId(booking.getPlayer().getUser().getUserId());
        notif.setTitle("Booking Cancelled");
        notif.setMessage("Your booking for " + facilityId + " has been cancelled. Refund amount: $" + refundAmount);
        notif.setType("BOOKING_CANCELLED");
        notificationService.createNotification(notif);

        if ("Coach Unavailable".equalsIgnoreCase(requestDTO.getReason())) {
            suppressFalseCoachUnavailableNotifications(booking);
        }

        // --------------------------------------------------------
        // 12. Build response
        // --------------------------------------------------------

        return mapToResponse(savedCancellation);
    }

    // ============================================================
    // RESPONSE MAPPING
    // ============================================================

    private CancellationResponseDTO mapToResponse(
            Cancellation cancellation) {

        CancellationResponseDTO response =
                new CancellationResponseDTO();

        response.setCancellationId(
                cancellation.getCancellationId());

        response.setBookingId(
                cancellation.getBooking()
                        .getBookingId());

        response.setReason(
                cancellation.getReason());

        response.setCancelledAt(
                cancellation.getCancelledAt());

        response.setRefundAmount(
                cancellation.getRefundAmount());

        response.setStatus(
                cancellation.getStatus());

        return response;
    }

    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("Unable to verify user identity.");
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private void verifyBookingOwnership(Booking booking, CancellationRequestDTO requestDTO) {
        if ("Coach Unavailable".equalsIgnoreCase(requestDTO.getReason())) {
            // System-level cancellation triggered by coach unavailability / rejection workflow
            return;
        }
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        String currentUserId = userDetails.getUser().getUserId();
        if (booking.getPlayer() == null || booking.getPlayer().getUser() == null || !booking.getPlayer().getUser().getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("You do not have permission to cancel this booking.");
        }
    }

    private void suppressFalseCoachUnavailableNotifications(Booking booking) {
        if (notificationRepository == null || booking == null || booking.getPlayer() == null || booking.getPlayer().getUser() == null) {
            return;
        }
        String userId = booking.getPlayer().getUser().getUserId();
        java.util.List<com.crimsonlogic.turfmanagementsystem.entity.Notification> userNotifs = notificationRepository.findByUserUserId(userId);
        java.util.List<Payment> payments = paymentRepository.findByBookingBookingId(booking.getBookingId());
        java.util.Set<String> paymentIds = payments.stream()
                .map(Payment::getPaymentId)
                .collect(java.util.stream.Collectors.toSet());

        java.util.List<com.crimsonlogic.turfmanagementsystem.entity.Notification> toDelete = userNotifs.stream()
                .filter(n -> {
                    if ("BOOKING_CONFIRMED".equals(n.getType()) && n.getMessage() != null && n.getMessage().contains(booking.getBookingId())) {
                        return true;
                    }
                    if ("PAYMENT_SUCCESS".equals(n.getType()) && n.getMessage() != null) {
                        return paymentIds.stream().anyMatch(pid -> n.getMessage().contains(pid));
                    }
                    return false;
                })
                .toList();

        if (!toDelete.isEmpty()) {
            notificationRepository.deleteAll(toDelete);
        }
    }

    private void logAudit(String entityName, String entityId, String action, String details) {
        logAudit(entityName, entityId, action, null, details);
    }

    private void logAudit(String entityName, String entityId, String action, String oldValue, String newValue) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        com.crimsonlogic.turfmanagementsystem.entity.User actor = null;
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails) {
            actor = ((CustomUserDetails) auth.getPrincipal()).getUser();
        }
        com.crimsonlogic.turfmanagementsystem.entity.AuditLog log = new com.crimsonlogic.turfmanagementsystem.entity.AuditLog();
        log.setEntityType(entityName);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setOldValue(oldValue);
        log.setNewValue(newValue);
        if (actor != null) {
            log.setPerformedBy(actor);
        }
        log.setTimestamp(java.time.LocalDateTime.now());
        auditLogRepository.save(log);
    }
}