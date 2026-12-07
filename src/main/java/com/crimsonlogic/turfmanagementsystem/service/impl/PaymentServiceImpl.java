package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationRequestService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PaymentRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.PaymentResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Payment;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PaymentRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IPaymentService;

@Service
public class PaymentServiceImpl implements IPaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService notificationService;
    private final INotificationRequestService notificationRequestService;
    private final com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository;
    private final com.crimsonlogic.turfmanagementsystem.service.interfaces.ICancellationService cancellationService;
    
    public PaymentServiceImpl(PaymentRepository paymentRepository, BookingRepository bookingRepository,
            INotificationRequestService notificationRequestService,
            com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService notificationService,
            com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository,
            @org.springframework.context.annotation.Lazy com.crimsonlogic.turfmanagementsystem.service.interfaces.ICancellationService cancellationService) {
        super();
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.notificationRequestService = notificationRequestService;
        this.notificationService = notificationService;
        this.auditLogRepository = auditLogRepository;
        this.cancellationService = cancellationService;
    }

	// =========================
    // CREATE PAYMENT
    // =========================

    @Override
    @Transactional
    public PaymentResponseDTO createPayment(
            PaymentRequestDTO requestDTO) {

        if ("MOCK_GATEWAY".equalsIgnoreCase(requestDTO.getPaymentMethod())) {
            throw new IllegalArgumentException(
                    "Mock gateway payments cannot be created via public endpoint");
        }

        return createPaymentCore(requestDTO, false);
    }

    @Override
    @Transactional
    public PaymentResponseDTO createPaymentInternal(
            PaymentRequestDTO requestDTO) {
        
        return createPaymentCore(requestDTO, true);
    }

    private PaymentResponseDTO createPaymentCore(PaymentRequestDTO requestDTO, boolean isInternalMock) {
        Booking booking = bookingRepository
                .findByBookingIdForUpdate(requestDTO.getBookingId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found"));

        // Enforce 1-minute hold: if PENDING booking hold has expired and no payment succeeded, release it.
        if (booking.getStatus() == BookingStatus.PENDING
                && booking.getHoldExpiresAt() != null
                && !booking.getHoldExpiresAt().isAfter(LocalDateTime.now())) {
            boolean hasSuccessfulPayment = paymentRepository.findByBookingBookingId(booking.getBookingId()).stream()
                    .anyMatch(p -> p.getStatus() == PaymentStatus.SUCCESS);
            if (!hasSuccessfulPayment) {
                booking.setStatus(BookingStatus.CANCELLED);
                booking.setUpdatedAt(LocalDateTime.now());
                bookingRepository.save(booking);
                throw new IllegalArgumentException("Booking hold expired. Please create a new booking to proceed with payment.");
            }
        }

        if (booking.getStatus() == BookingStatus.CANCELLED ||
            booking.getStatus() == BookingStatus.COMPLETED ||
            booking.getStatus() == BookingStatus.NO_SHOW ||
            booking.getStatus() == BookingStatus.CONFIRMED) {
            throw new IllegalArgumentException(
                    "Cannot create payment for a terminal or already confirmed booking");
        }

        verifyBookingOwnerOrAdmin(booking);

        List<Payment> existingPayments = paymentRepository.findByBookingBookingId(booking.getBookingId());
        boolean hasSuccessOrInitiated = existingPayments.stream()
                .anyMatch(p -> p.getStatus() == PaymentStatus.SUCCESS || p.getStatus() == PaymentStatus.INITIATED);

        if (hasSuccessOrInitiated) {
            throw new IllegalArgumentException(
                    "A successful or pending payment already exists for this booking");
        }

        if (booking.getTotalAmount() == null || booking.getTotalAmount() <= 0) {
            throw new IllegalArgumentException(
                    "Booking total amount is invalid or zero");
        }

        Payment payment = new Payment();

        payment.setBooking(booking);
        payment.setAmount(booking.getTotalAmount());
        payment.setPaymentMethod(
                requestDTO.getPaymentMethod());
        payment.setPaymentDate(LocalDateTime.now());
        payment.setStatus(PaymentStatus.INITIATED);
        
        String txnRef;
        if (isInternalMock) {
            txnRef = requestDTO.getTransactionReference();
            if (txnRef == null || txnRef.isBlank()) {
                txnRef = "TXN-" + java.util.UUID.randomUUID().toString();
            }
        } else {
            txnRef = "TXN-" + java.util.UUID.randomUUID().toString();
        }
        payment.setTransactionReference(txnRef);

        Payment savedPayment =
                paymentRepository.save(payment);

        return mapToResponseDTO(savedPayment);
    }

    // =========================
    // GET BY ID
    // =========================

    @Override
    @Transactional(readOnly = true)
    public PaymentResponseDTO getPaymentById(
            String paymentId) {

        Payment payment =
                paymentRepository.findById(paymentId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Payment not found"));

        verifyPaymentReadAccess(payment);

        return mapToResponseDTO(payment);
    }

    // =========================
    // GET ALL
    // =========================

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponseDTO> getAllPayments() {

        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (!isAdmin) {
            throw new AccessDeniedException("Only administrators can access all payments globally.");
        }

        return paymentRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    // =========================
    // GET BY BOOKING
    // =========================

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponseDTO> getPaymentByBooking(
            String bookingId) {

        List<Payment> payments =
                paymentRepository
                        .findByBookingBookingId(bookingId);
                        
        if (payments.isEmpty()) {
            throw new IllegalArgumentException(
                    "Payment not found for this booking");
        }

        // Check read access using the first payment, since all belong to the same booking
        verifyPaymentReadAccess(payments.get(0));

        return payments.stream()
                       .map(this::mapToResponseDTO)
                       .toList();
    }

    // =========================
    // GET BY STATUS
    // =========================

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponseDTO> getPaymentsByStatus(
            PaymentStatus status) {

        return paymentRepository.findByStatus(status)
                .stream()
                .filter(this::hasPaymentReadAccess)
                .map(this::mapToResponseDTO)
                .toList();
    }

    // =========================
    // MARK SUCCESS
    // =========================

    @Override
    @Transactional
    public PaymentResponseDTO markPaymentSuccess(
            String paymentId) {

        Payment payment = paymentRepository.findByPaymentIdForUpdate(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        
        verifyPaymentMutationAccess(payment);

        if (payment.getStatus() != PaymentStatus.INITIATED) {
            throw new IllegalArgumentException(
                    "Only INITIATED payments can be marked SUCCESS");
        }

        Booking booking = bookingRepository.findByBookingIdForUpdate(payment.getBooking().getBookingId())
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));

        // Enforce 1-minute hold at confirmation time as well
        if (booking.getStatus() == BookingStatus.PENDING
                && booking.getHoldExpiresAt() != null
                && !booking.getHoldExpiresAt().isAfter(LocalDateTime.now())) {
            boolean hasSuccessfulPayment = paymentRepository.findByBookingBookingId(booking.getBookingId()).stream()
                    .anyMatch(p -> p.getStatus() == PaymentStatus.SUCCESS && !p.getPaymentId().equals(paymentId));
            if (!hasSuccessfulPayment) {
                payment.setStatus(PaymentStatus.FAILED);
                paymentRepository.save(payment);
                booking.setStatus(BookingStatus.CANCELLED);
                booking.setUpdatedAt(LocalDateTime.now());
                bookingRepository.save(booking);
                throw new IllegalArgumentException("Booking hold expired. Payment cannot be confirmed; the slot has been released.");
            }
        }
        
        // Ensure no other payment succeeded
        boolean alreadySuccess = paymentRepository.findByBookingBookingId(booking.getBookingId()).stream()
                .anyMatch(p -> p.getStatus() == PaymentStatus.SUCCESS && !p.getPaymentId().equals(paymentId));
                
        if (alreadySuccess || booking.getStatus() == BookingStatus.CONFIRMED) {
            throw new IllegalArgumentException("Booking already confirmed by another payment");
        }

        payment.setStatus(PaymentStatus.SUCCESS);

        Payment savedPayment =
                paymentRepository.save(payment);

        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);

        /*
         * If the player requested a coach, automatically
         * start the coach-request workflow after successful payment.
         */
        if (Boolean.TRUE.equals(booking.getNeedCoach())) {

            var coachRequests = notificationRequestService
                    .createCoachRequestsForBooking(
                            booking.getBookingId());

            if (coachRequests.isEmpty()) {
                com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CancellationRequestDTO cancelReq = 
                    new com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CancellationRequestDTO();
                cancelReq.setBookingId(booking.getBookingId());
                cancelReq.setReason("Coach Unavailable");
                cancellationService.cancelBooking(cancelReq);
                
                sendNotification(booking.getPlayer().getUser().getUserId(), "Coach Unavailable", "Sorry, no eligible coaches are available. Your booking has been cancelled and refunded.", "COACH_UNAVAILABLE");
                
                Payment reloadedPayment = paymentRepository.findById(payment.getPaymentId()).orElse(savedPayment);
                return mapToResponseDTO(reloadedPayment);
            }
        }

        // Add missing lifecycle notifications and audit
        sendNotification(booking.getPlayer().getUser().getUserId(), "Payment Success", "Payment " + payment.getPaymentId() + " was successful.", "PAYMENT_SUCCESS");
        sendNotification(booking.getPlayer().getUser().getUserId(), "Booking Confirmed", "Booking " + booking.getBookingId() + " is now confirmed.", "BOOKING_CONFIRMED");
        
        logAudit("PAYMENT", payment.getPaymentId(), "SUCCESS", "INITIATED", "SUCCESS");

        return mapToResponseDTO(savedPayment);
    }
    // =========================
    // MARK FAILED
    // =========================

    @Override
    @Transactional
    public PaymentResponseDTO markPaymentFailed(
            String paymentId) {

        Payment payment = paymentRepository.findByPaymentIdForUpdate(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        
        verifyPaymentMutationAccess(payment);

        if (payment.getStatus() != PaymentStatus.INITIATED) {
            throw new IllegalArgumentException(
                    "Only INITIATED payments can be marked FAILED");
        }

        payment.setStatus(PaymentStatus.FAILED);

        Payment savedPayment =
                paymentRepository.save(payment);

        sendNotification(payment.getBooking().getPlayer().getUser().getUserId(), "Payment Failed", "Payment " + payment.getPaymentId() + " has failed.", "PAYMENT_FAILED");
        logAudit("PAYMENT", payment.getPaymentId(), "FAILED", "INITIATED", "FAILED");

        return mapToResponseDTO(savedPayment);
    }

    // =========================
    // REFUND
    // =========================

    @Override
    @Transactional
    public PaymentResponseDTO refundPayment(
            String paymentId, Double refundAmount) {

        Payment payment = paymentRepository.findByPaymentIdForUpdate(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        
        verifyPaymentMutationAccess(payment);

        if (payment.getStatus() != PaymentStatus.SUCCESS && payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new IllegalArgumentException(
                    "Only SUCCESS or PARTIALLY_REFUNDED payments can be refunded");
        }
        
        Double currentRefund = payment.getRefundAmount() != null ? payment.getRefundAmount() : 0.0;
        double remainingRefundable = payment.getAmount() - currentRefund;
        if (remainingRefundable <= 0) {
            throw new IllegalArgumentException("Payment has already been fully refunded");
        }

        if (refundAmount == null) {
            refundAmount = remainingRefundable;
        }

        if (refundAmount <= 0) {
            throw new IllegalArgumentException("Refund amount must be greater than 0");
        }
        
        if (refundAmount > remainingRefundable) {
            throw new IllegalArgumentException("Refund amount exceeds remaining refundable amount");
        }

        double newRefundAmount = currentRefund + refundAmount;
        payment.setRefundAmount(newRefundAmount);
        
        Booking booking = bookingRepository.findByBookingIdForUpdate(payment.getBooking().getBookingId())
                .orElse(payment.getBooking());

        PaymentStatus oldPaymentStatus = payment.getStatus();
        if (Double.compare(newRefundAmount, payment.getAmount()) >= 0) {
            payment.setStatus(PaymentStatus.REFUNDED);
            // Cancel booking if payment is fully refunded
            if (booking.getStatus() != BookingStatus.CANCELLED) {
                booking.setStatus(BookingStatus.CANCELLED);
                bookingRepository.save(booking);
            }
        } else {
            payment.setStatus(PaymentStatus.PARTIALLY_REFUNDED);
        }

        Payment savedPayment =
                paymentRepository.save(payment);

        sendNotification(booking.getPlayer().getUser().getUserId(), "Payment Refunded", "Payment " + payment.getPaymentId() + " was refunded: " + refundAmount, "PAYMENT_REFUND");
        logAudit("PAYMENT", payment.getPaymentId(), payment.getStatus().name(), oldPaymentStatus.name(), payment.getStatus().name());

        return mapToResponseDTO(savedPayment);
    }

    // =========================
    // GET ENTITY
    // =========================

    private Payment getPaymentEntity(
            String paymentId) {

        return paymentRepository.findById(paymentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Payment not found"));
    }

    // =========================
    // MAPPER
    // =========================

    private PaymentResponseDTO mapToResponseDTO(
            Payment payment) {

        PaymentResponseDTO response =
                new PaymentResponseDTO();

        response.setPaymentId(
                payment.getPaymentId());

        response.setBookingId(
                payment.getBooking()
                        .getBookingId());

        response.setAmount(
                payment.getAmount());

        response.setPaymentMethod(
                payment.getPaymentMethod());

        response.setPaymentDate(
                payment.getPaymentDate());

        response.setStatus(
                payment.getStatus());

        response.setTransactionReference(
                payment.getTransactionReference());

        response.setRefundAmount(
                payment.getRefundAmount());

        return response;
    }

    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("Unable to verify user identity.");
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private void verifyBookingOwnerOrAdmin(Booking booking) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }

        String currentUserId = userDetails.getUser().getUserId();
        boolean isCoach = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_COACH"));
        if (isCoach && Boolean.TRUE.equals(booking.getNeedCoach())) {
            return;
        }

        if (!booking.getPlayer().getUser().getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("Only the primary booking owner can modify payments for this booking.");
        }
    }

    private void verifyPaymentMutationAccess(Payment payment) {
        verifyBookingOwnerOrAdmin(payment.getBooking());
    }

    private void verifyPaymentReadAccess(Payment payment) {
        if (!hasPaymentReadAccess(payment)) {
            throw new AccessDeniedException("You do not have permission to access this payment.");
        }
    }

    private boolean hasPaymentReadAccess(Payment payment) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return true;
        }

        String currentUserId = userDetails.getUser().getUserId();
        boolean isPlayer = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PLAYER"));
        if (isPlayer) {
            if (payment.getBooking().getPlayer().getUser().getUserId().equals(currentUserId)) {
                return true;
            }
        }

        boolean isOwner = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OWNER"));
        if (isOwner) {
            if (payment.getBooking().getSlot().getPlayingArea().getFacility().getOwner() != null &&
                payment.getBooking().getSlot().getPlayingArea().getFacility().getOwner().getUser().getUserId().equals(currentUserId)) {
                return true;
            }
        }

        boolean isManager = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));
        if (isManager) {
            if (payment.getBooking().getSlot().getPlayingArea().getFacility().getManager() != null &&
                payment.getBooking().getSlot().getPlayingArea().getFacility().getManager().getUser().getUserId().equals(currentUserId)) {
                return true;
            }
        }

        return false;
    }

    private void logAudit(String entityName, String entityId, String action, String details) {
        logAudit(entityName, entityId, action, null, details);
    }

    private void logAudit(String entityName, String entityId, String action, String oldValue, String newValue) {
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        com.crimsonlogic.turfmanagementsystem.entity.User actor = null;
        if (auth != null && auth.getPrincipal() instanceof com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails) {
            actor = ((com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails) auth.getPrincipal()).getUser();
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

    private void sendNotification(String userId, String title, String message, String type) {
        com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO notif = 
                new com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO();
        notif.setUserId(userId);
        notif.setTitle(title);
        notif.setMessage(message);
        notif.setType(type);
        notificationService.createNotification(notif);
    }
}