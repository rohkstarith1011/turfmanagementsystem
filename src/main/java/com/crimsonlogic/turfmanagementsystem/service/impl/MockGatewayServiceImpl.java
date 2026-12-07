package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.MockCheckoutRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.MockOrderRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PaymentRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.MockOrderResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.PaymentResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.MockOrder;
import com.crimsonlogic.turfmanagementsystem.entity.Payment;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.MockOrderRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PaymentRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IMockGatewayService;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IPaymentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Service
public class MockGatewayServiceImpl implements IMockGatewayService {

    private final MockOrderRepository mockOrderRepository;
    private final BookingRepository bookingRepository;
    private final IPaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository playerRepository;
    private final com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository;

    public MockGatewayServiceImpl(MockOrderRepository mockOrderRepository, 
                                  BookingRepository bookingRepository, 
                                  IPaymentService paymentService,
                                  PaymentRepository paymentRepository,
                                  com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository playerRepository,
                                  com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository) {
        this.mockOrderRepository = mockOrderRepository;
        this.bookingRepository = bookingRepository;
        this.paymentService = paymentService;
        this.paymentRepository = paymentRepository;
        this.playerRepository = playerRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    @Transactional
    public MockOrderResponseDTO createOrder(MockOrderRequestDTO requestDTO) {
        Booking booking = bookingRepository.findByBookingIdForUpdate(requestDTO.getBookingId())
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
                
        verifyOrderAccess(booking.getPlayer().getPlayerId());

        // Enforce 1-minute booking hold: release if expired and unpaid
        if (booking.getStatus() == BookingStatus.PENDING
                && booking.getHoldExpiresAt() != null
                && !booking.getHoldExpiresAt().isAfter(java.time.LocalDateTime.now())) {
            boolean hasSuccessfulPayment = paymentRepository.findByBookingBookingId(booking.getBookingId()).stream()
                    .anyMatch(p -> p.getStatus() == com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus.SUCCESS);
            if (!hasSuccessfulPayment) {
                booking.setStatus(BookingStatus.CANCELLED);
                booking.setUpdatedAt(java.time.LocalDateTime.now());
                bookingRepository.save(booking);
                throw new IllegalArgumentException("Booking hold expired. Please create a new booking to proceed with payment.");
            }
        }

        if (booking.getStatus() == BookingStatus.CONFIRMED ||
            booking.getStatus() == BookingStatus.CANCELLED ||
            booking.getStatus() == BookingStatus.COMPLETED ||
            booking.getStatus() == BookingStatus.NO_SHOW) {
            throw new IllegalArgumentException(
                    "Booking is not in a payable state: " + booking.getStatus());
        }

        boolean hasSuccessPayment = paymentRepository.findByBookingBookingId(booking.getBookingId()).stream()
                .anyMatch(p -> p.getStatus() == com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus.SUCCESS);
        if (hasSuccessPayment) {
            throw new IllegalArgumentException("Booking is already paid for");
        }

        // Idempotency: Return existing open CREATED order if present for this booking
        java.util.List<MockOrder> existingCreated = mockOrderRepository.findByBookingIdAndStatus(booking.getBookingId(), "CREATED");
        if (!existingCreated.isEmpty()) {
            MockOrder existing = existingCreated.get(0);
            MockOrderResponseDTO response = new MockOrderResponseDTO();
            response.setOrderId(existing.getOrderId());
            response.setBookingId(existing.getBookingId());
            response.setAmount(existing.getAmount());
            response.setStatus(existing.getStatus());
            response.setTransactionReference(existing.getTransactionReference());
            return response;
        }
        
        // Validation: Ensure amount is derived authoritatively from server side
        Double amount = booking.getTotalAmount();
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("Booking amount is invalid");
        }

        MockOrder order = new MockOrder();
        order.setBookingId(booking.getBookingId());
        order.setPlayerId(booking.getPlayer().getPlayerId());
        order.setAmount(amount);
        order.setStatus("CREATED");

        MockOrder saved = mockOrderRepository.save(order);
        logAudit("MOCK_ORDER", saved.getOrderId(), "CREATE", null, "CREATED");

        MockOrderResponseDTO response = new MockOrderResponseDTO();
        response.setOrderId(saved.getOrderId());
        response.setBookingId(saved.getBookingId());
        response.setAmount(saved.getAmount());
        response.setStatus(saved.getStatus());
        response.setTransactionReference(saved.getTransactionReference());
        return response;
    }

    @Override
    @Transactional
    public PaymentResponseDTO processCheckout(MockCheckoutRequestDTO requestDTO) {
        MockOrder order = mockOrderRepository.findByOrderIdForUpdate(requestDTO.getOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Mock Order not found"));

        verifyOrderAccess(order.getPlayerId());

        // Enforce 1-minute booking hold before processing a successful checkout.
        // If hold expired and no successful payment exists, release booking and reject payment.
        if ("SUCCESS".equalsIgnoreCase(requestDTO.getOutcome())) {
            Booking bookingForHold = bookingRepository.findByBookingIdForUpdate(order.getBookingId())
                    .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
            if (bookingForHold.getStatus() == BookingStatus.PENDING
                    && bookingForHold.getHoldExpiresAt() != null
                    && !bookingForHold.getHoldExpiresAt().isAfter(java.time.LocalDateTime.now())) {
                boolean hasSuccessfulPayment = paymentRepository.findByBookingBookingId(bookingForHold.getBookingId()).stream()
                        .anyMatch(p -> p.getStatus() == com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus.SUCCESS);
                if (!hasSuccessfulPayment) {
                    bookingForHold.setStatus(BookingStatus.CANCELLED);
                    bookingForHold.setUpdatedAt(java.time.LocalDateTime.now());
                    bookingRepository.save(bookingForHold);
                    order.setStatus("CANCELLED");
                    mockOrderRepository.save(order);
                    logAudit("MOCK_ORDER", order.getOrderId(), "HOLD_EXPIRED", "CREATED", "CANCELLED");
                    throw new IllegalArgumentException("Booking hold expired. Payment cannot be processed; the slot has been released.");
                }
            }
            if (bookingForHold.getStatus() == BookingStatus.CANCELLED
                    || bookingForHold.getStatus() == BookingStatus.COMPLETED
                    || bookingForHold.getStatus() == BookingStatus.NO_SHOW) {
                order.setStatus("CANCELLED");
                mockOrderRepository.save(order);
                throw new IllegalArgumentException("Booking is no longer payable. Payment cannot be processed.");
            }
        }

        if ("SUCCESS".equals(order.getStatus()) || "FAILED".equals(order.getStatus()) || "CANCELLED".equals(order.getStatus())) {
            if ("SUCCESS".equalsIgnoreCase(requestDTO.getOutcome()) && !"SUCCESS".equals(order.getStatus())) {
                throw new IllegalArgumentException("Cannot convert FAILED or CANCELLED order to SUCCESS");
            }
            if ("SUCCESS".equals(order.getStatus()) && "SUCCESS".equalsIgnoreCase(requestDTO.getOutcome())) {
                // Idempotency: Return existing payment if already successful
                java.util.List<Payment> payments = paymentRepository.findByBookingBookingId(order.getBookingId());
                Payment payment = payments.stream()
                        .filter(p -> p.getStatus() == com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus.SUCCESS)
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("Payment missing for successful order"));
                        
                PaymentResponseDTO response = new PaymentResponseDTO();
                response.setPaymentId(payment.getPaymentId());
                response.setBookingId(payment.getBooking().getBookingId());
                response.setAmount(payment.getAmount());
                response.setPaymentMethod(payment.getPaymentMethod());
                response.setPaymentDate(payment.getPaymentDate());
                response.setStatus(payment.getStatus());
                response.setTransactionReference(payment.getTransactionReference());
                return response;
            }
            if ("FAILED".equalsIgnoreCase(order.getStatus()) && "FAILED".equalsIgnoreCase(requestDTO.getOutcome())) {
                Payment payment = paymentRepository.findByBookingBookingId(order.getBookingId()).stream()
                        .filter(p -> order.getTransactionReference().equals(p.getTransactionReference()))
                        .findFirst()
                        .orElse(null);
                PaymentResponseDTO response = new PaymentResponseDTO();
                if (payment != null) {
                    response.setPaymentId(payment.getPaymentId());
                    response.setBookingId(payment.getBooking().getBookingId());
                    response.setAmount(payment.getAmount());
                    response.setPaymentMethod(payment.getPaymentMethod());
                    response.setPaymentDate(payment.getPaymentDate());
                    response.setStatus(payment.getStatus());
                    response.setTransactionReference(payment.getTransactionReference());
                } else {
                    response.setTransactionReference(order.getTransactionReference());
                }
                return response;
            }
            if ("CANCELLED".equalsIgnoreCase(order.getStatus()) && "CANCELLED".equalsIgnoreCase(requestDTO.getOutcome())) {
                PaymentResponseDTO cancelledResponse = new PaymentResponseDTO();
                cancelledResponse.setTransactionReference(order.getTransactionReference());
                return cancelledResponse;
            }
            throw new IllegalArgumentException("Order already processed with status: " + order.getStatus());
        }
        
        String paymentMethod = (requestDTO.getPaymentMethod() != null && !requestDTO.getPaymentMethod().isBlank())
                ? requestDTO.getPaymentMethod().toUpperCase()
                : "MOCK_GATEWAY";

        if ("SUCCESS".equalsIgnoreCase(requestDTO.getOutcome())) {
            order.setStatus("SUCCESS");
            mockOrderRepository.save(order);
            logAudit("MOCK_ORDER", order.getOrderId(), "SUCCESS", "CREATED", "SUCCESS");

            PaymentRequestDTO payReq = new PaymentRequestDTO();
            payReq.setBookingId(order.getBookingId());
            payReq.setAmount(order.getAmount());
            payReq.setPaymentMethod(paymentMethod);
            payReq.setTransactionReference(order.getTransactionReference());

            PaymentResponseDTO initiated = paymentService.createPaymentInternal(payReq);
            
            return paymentService.markPaymentSuccess(initiated.getPaymentId());
            
        } else if ("FAILED".equalsIgnoreCase(requestDTO.getOutcome())) {
            order.setStatus("FAILED");
            mockOrderRepository.save(order);
            logAudit("MOCK_ORDER", order.getOrderId(), "FAILED", "CREATED", "FAILED");

            PaymentRequestDTO payReq = new PaymentRequestDTO();
            payReq.setBookingId(order.getBookingId());
            payReq.setAmount(order.getAmount());
            payReq.setPaymentMethod(paymentMethod);
            payReq.setTransactionReference(order.getTransactionReference());

            PaymentResponseDTO initiated = paymentService.createPaymentInternal(payReq);
            return paymentService.markPaymentFailed(initiated.getPaymentId());
            
        } else if ("CANCELLED".equalsIgnoreCase(requestDTO.getOutcome())) {
            order.setStatus("CANCELLED");
            mockOrderRepository.save(order);
            logAudit("MOCK_ORDER", order.getOrderId(), "CANCELLED", "CREATED", "CANCELLED");
            // Cancelled mock checkout does not create a Payment entity, allows retry
            PaymentResponseDTO cancelledResponse = new PaymentResponseDTO();
            cancelledResponse.setTransactionReference(order.getTransactionReference());
            return cancelledResponse;
        } else {
            throw new IllegalArgumentException("Invalid outcome specified");
        }
    }

    private void verifyOrderAccess(String playerId) {
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails)) {
            throw new org.springframework.security.access.AccessDeniedException("Unable to verify user identity.");
        }
        com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails userDetails = (com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails) auth.getPrincipal();

        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return;

        boolean isPlayer = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PLAYER"));
        
        if (isPlayer) {
            String currentUserId = userDetails.getUser().getUserId();
            com.crimsonlogic.turfmanagementsystem.entity.Player player = playerRepository.findById(playerId).orElse(null);
            
            if (player == null || !player.getUser().getUserId().equals(currentUserId)) {
                throw new org.springframework.security.access.AccessDeniedException("You do not have permission to modify this order.");
            }
            return;
        }

        throw new org.springframework.security.access.AccessDeniedException("You do not have permission to modify this order.");
    }

    private void logAudit(String entityType, String entityId, String action, String details) {
        logAudit(entityType, entityId, action, null, details);
    }

    private void logAudit(String entityType, String entityId, String action, String oldValue, String newValue) {
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        com.crimsonlogic.turfmanagementsystem.entity.User actor = null;
        if (auth != null && auth.getPrincipal() instanceof com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails) {
            actor = ((com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails) auth.getPrincipal()).getUser();
        }
        com.crimsonlogic.turfmanagementsystem.entity.AuditLog log = new com.crimsonlogic.turfmanagementsystem.entity.AuditLog();
        log.setEntityType(entityType);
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

    @Override
    @Transactional(readOnly = true)
    public MockOrderResponseDTO getOrderById(String orderId) {
        MockOrder order = mockOrderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Mock Order not found with id: " + orderId));
        verifyOrderAccess(order.getPlayerId());

        MockOrderResponseDTO response = new MockOrderResponseDTO();
        response.setOrderId(order.getOrderId());
        response.setBookingId(order.getBookingId());
        response.setAmount(order.getAmount());
        response.setStatus(order.getStatus());
        response.setTransactionReference(order.getTransactionReference());
        return response;
    }

    private static final java.util.List<String> SUPPORTED_PAYMENT_METHODS = java.util.List.of("UPI", "CARD", "NET_BANKING", "WALLET");

    @Override
    public java.util.List<String> getSupportedPaymentMethods() {
        return SUPPORTED_PAYMENT_METHODS;
    }
}
