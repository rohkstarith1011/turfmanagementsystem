package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.MockCheckoutRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.MockOrderRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PaymentRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.MockOrderResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.PaymentResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.*;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.*;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ICancellationService;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationRequestService;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Subphase2C2DCorrectiveTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private MockOrderRepository mockOrderRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private INotificationRequestService notificationRequestService;
    @Mock private INotificationService notificationService;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private ICancellationService cancellationService;

    private PaymentServiceImpl paymentService;
    private MockGatewayServiceImpl mockGatewayService;

    private User playerUser;
    private Player player;
    private CustomUserDetails playerUserDetails;

    private User otherUser;
    private Player otherPlayer;

    private Booking standardBooking;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentServiceImpl(
                paymentRepository, bookingRepository,
                notificationRequestService, notificationService,
                auditLogRepository, cancellationService);

        mockGatewayService = new MockGatewayServiceImpl(
                mockOrderRepository, bookingRepository,
                paymentService, paymentRepository,
                playerRepository, auditLogRepository);

        playerUser = new User();
        playerUser.setUserId("user-player-1");
        playerUser.setEmail("player1@test.com");
        playerUser.setStatus(UserStatus.ACTIVE);

        Role playerRole = new Role("ROL-PLAYER", "PLAYER");
        UserRole userRole = new UserRole();
        userRole.setUser(playerUser);
        userRole.setRole(playerRole);
        userRole.setStatus(UserStatus.ACTIVE);

        player = new Player();
        player.setPlayerId("player-1");
        player.setUser(playerUser);
        player.setStatus(UserStatus.ACTIVE);

        playerUserDetails = new CustomUserDetails(playerUser, List.of(userRole));

        otherUser = new User();
        otherUser.setUserId("user-player-2");
        otherUser.setEmail("player2@test.com");
        otherUser.setStatus(UserStatus.ACTIVE);

        otherPlayer = new Player();
        otherPlayer.setPlayerId("player-2");
        otherPlayer.setUser(otherUser);
        otherPlayer.setStatus(UserStatus.ACTIVE);

        Facility facility = new Facility();
        facility.setFacilityId("f-1");
        facility.setStatus("ACTIVE");
        facility.setAvailability(true);

        PlayingArea playingArea = new PlayingArea();
        playingArea.setPlayingAreaId("pa-1");
        playingArea.setStatus("ACTIVE");
        playingArea.setFacility(facility);

        Slot slot = new Slot();
        slot.setSlotId("slot-1");
        slot.setStatus("ACTIVE");
        slot.setSlotDate(LocalDate.now().plusDays(1));
        slot.setStartTime(LocalTime.of(10, 0));
        slot.setEndTime(LocalTime.of(11, 0));
        slot.setPlayingArea(playingArea);

        standardBooking = new Booking();
        standardBooking.setBookingId("b-1");
        standardBooking.setPlayer(player);
        standardBooking.setSlot(slot);
        standardBooking.setBookingDate(slot.getSlotDate());
        standardBooking.setStartTime(slot.getStartTime());
        standardBooking.setEndTime(slot.getEndTime());
        standardBooking.setTotalAmount(1000.0);
        standardBooking.setStatus(BookingStatus.PENDING);

        SecurityContext securityContext = mock(SecurityContext.class);
        Authentication authentication = mock(Authentication.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        lenient().when(authentication.getPrincipal()).thenReturn(playerUserDetails);
        SecurityContextHolder.setContext(securityContext);

        lenient().when(playerRepository.findById("player-1")).thenReturn(Optional.of(player));
        lenient().when(playerRepository.findById("player-2")).thenReturn(Optional.of(otherPlayer));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // =========================================================================
    // 1. PAYMENT STATE MACHINE TESTS (P2-16)
    // =========================================================================

    @Test
    void testPaymentLifecycle_InitiatedToSuccess_UpdatesBookingToConfirmed() {
        Payment payment = new Payment();
        payment.setPaymentId("pay-1");
        payment.setBooking(standardBooking);
        payment.setAmount(1000.0);
        payment.setStatus(PaymentStatus.INITIATED);

        when(paymentRepository.findByPaymentIdForUpdate("pay-1")).thenReturn(Optional.of(payment));
        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(standardBooking));
        when(paymentRepository.findByBookingBookingId("b-1")).thenReturn(List.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentResponseDTO response = paymentService.markPaymentSuccess("pay-1");

        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
        assertEquals(BookingStatus.CONFIRMED, standardBooking.getStatus());
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void testPaymentLifecycle_InitiatedToFailed_BookingRemainsPending() {
        Payment payment = new Payment();
        payment.setPaymentId("pay-1");
        payment.setBooking(standardBooking);
        payment.setAmount(1000.0);
        payment.setStatus(PaymentStatus.INITIATED);

        when(paymentRepository.findByPaymentIdForUpdate("pay-1")).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentResponseDTO response = paymentService.markPaymentFailed("pay-1");

        assertEquals(PaymentStatus.FAILED, response.getStatus());
        assertEquals(BookingStatus.PENDING, standardBooking.getStatus());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void testPaymentLifecycle_FailedToSuccess_IsRejected() {
        Payment payment = new Payment();
        payment.setPaymentId("pay-1");
        payment.setBooking(standardBooking);
        payment.setAmount(1000.0);
        payment.setStatus(PaymentStatus.FAILED);

        when(paymentRepository.findByPaymentIdForUpdate("pay-1")).thenReturn(Optional.of(payment));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> paymentService.markPaymentSuccess("pay-1"));
        assertTrue(ex.getMessage().contains("Only INITIATED payments can be marked SUCCESS"));
    }

    @Test
    void testPaymentLifecycle_SuccessToRefunded_FullRefundCancelsBooking() {
        standardBooking.setStatus(BookingStatus.CONFIRMED);
        Payment payment = new Payment();
        payment.setPaymentId("pay-1");
        payment.setBooking(standardBooking);
        payment.setAmount(1000.0);
        payment.setStatus(PaymentStatus.SUCCESS);

        when(paymentRepository.findByPaymentIdForUpdate("pay-1")).thenReturn(Optional.of(payment));
        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(standardBooking));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentResponseDTO response = paymentService.refundPayment("pay-1", 1000.0);

        assertEquals(PaymentStatus.REFUNDED, response.getStatus());
        assertEquals(1000.0, response.getRefundAmount());
        assertEquals(BookingStatus.CANCELLED, standardBooking.getStatus());
    }

    @Test
    void testPaymentLifecycle_SuccessToPartiallyRefunded_ThenFullyRefunded() {
        standardBooking.setStatus(BookingStatus.CONFIRMED);
        Payment payment = new Payment();
        payment.setPaymentId("pay-1");
        payment.setBooking(standardBooking);
        payment.setAmount(1000.0);
        payment.setStatus(PaymentStatus.SUCCESS);

        when(paymentRepository.findByPaymentIdForUpdate("pay-1")).thenReturn(Optional.of(payment));
        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(standardBooking));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        // 1. Partial refund of 400
        PaymentResponseDTO partialResponse = paymentService.refundPayment("pay-1", 400.0);
        assertEquals(PaymentStatus.PARTIALLY_REFUNDED, partialResponse.getStatus());
        assertEquals(400.0, partialResponse.getRefundAmount());
        assertEquals(BookingStatus.CONFIRMED, standardBooking.getStatus());

        // 2. Second refund of remaining 600
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
        PaymentResponseDTO fullResponse = paymentService.refundPayment("pay-1", 600.0);
        assertEquals(PaymentStatus.REFUNDED, fullResponse.getStatus());
        assertEquals(1000.0, fullResponse.getRefundAmount());
        assertEquals(BookingStatus.CANCELLED, standardBooking.getStatus());
    }

    @Test
    void testPaymentLifecycle_RefundOverrun_IsRejected() {
        Payment payment = new Payment();
        payment.setPaymentId("pay-1");
        payment.setBooking(standardBooking);
        payment.setAmount(1000.0);
        payment.setRefundAmount(800.0);
        payment.setStatus(PaymentStatus.PARTIALLY_REFUNDED);

        when(paymentRepository.findByPaymentIdForUpdate("pay-1")).thenReturn(Optional.of(payment));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> paymentService.refundPayment("pay-1", 300.0));
        assertTrue(ex.getMessage().contains("Refund amount exceeds remaining refundable amount"));
    }

    @Test
    void testPaymentLifecycle_RefundFailedPayment_IsRejected() {
        Payment payment = new Payment();
        payment.setPaymentId("pay-1");
        payment.setBooking(standardBooking);
        payment.setAmount(1000.0);
        payment.setStatus(PaymentStatus.FAILED);

        when(paymentRepository.findByPaymentIdForUpdate("pay-1")).thenReturn(Optional.of(payment));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> paymentService.refundPayment("pay-1", 500.0));
        assertTrue(ex.getMessage().contains("Only SUCCESS or PARTIALLY_REFUNDED payments can be refunded"));
    }

    // =========================================================================
    // 2. BOOKING-PAYMENT CONSISTENCY & SERVER-AUTHORITATIVE AMOUNT (P2-17, P2-19)
    // =========================================================================

    @Test
    void testCreatePayment_WhenBookingIsAlreadyConfirmed_ThrowsIllegalArgumentException() {
        standardBooking.setStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(standardBooking));

        PaymentRequestDTO req = new PaymentRequestDTO();
        req.setBookingId("b-1");
        req.setAmount(1000.0);
        req.setPaymentMethod("CREDIT_CARD");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> paymentService.createPayment(req));
        assertTrue(ex.getMessage().contains("Cannot create payment for a terminal or already confirmed booking"));
    }

    @Test
    void testCreatePayment_DerivesAmountAuthoritativelyFromServerBooking() {
        standardBooking.setTotalAmount(1500.0);
        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(standardBooking));
        when(paymentRepository.findByBookingBookingId("b-1")).thenReturn(Collections.emptyList());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentRequestDTO req = new PaymentRequestDTO();
        req.setBookingId("b-1");
        req.setAmount(1.0); // Client attempts to underpay
        req.setPaymentMethod("CREDIT_CARD");

        PaymentResponseDTO response = paymentService.createPayment(req);

        assertEquals(1500.0, response.getAmount(), "Payment amount must strictly equal booking.totalAmount");
    }

    @Test
    void testMarkPaymentSuccess_WhenCoachUnavailable_ReturnsRefundedState() {
        standardBooking.setNeedCoach(true);
        Payment payment = new Payment();
        payment.setPaymentId("pay-1");
        payment.setBooking(standardBooking);
        payment.setAmount(1000.0);
        payment.setStatus(PaymentStatus.INITIATED);

        when(paymentRepository.findByPaymentIdForUpdate("pay-1")).thenReturn(Optional.of(payment));
        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(standardBooking));
        when(paymentRepository.findByBookingBookingId("b-1")).thenReturn(List.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        // No coaches available
        when(notificationRequestService.createCoachRequestsForBooking("b-1")).thenReturn(Collections.emptyList());

        Payment refundedPayment = new Payment();
        refundedPayment.setPaymentId("pay-1");
        refundedPayment.setBooking(standardBooking);
        refundedPayment.setAmount(1000.0);
        refundedPayment.setRefundAmount(1000.0);
        refundedPayment.setStatus(PaymentStatus.REFUNDED);

        when(paymentRepository.findById("pay-1")).thenReturn(Optional.of(refundedPayment));

        PaymentResponseDTO response = paymentService.markPaymentSuccess("pay-1");

        verify(cancellationService).cancelBooking(any());
        assertEquals(PaymentStatus.REFUNDED, response.getStatus(), "Final returned DTO must represent the true post-cancellation status");
    }

    // =========================================================================
    // 3. OWNERSHIP & SCOPE TESTS (P2-18)
    // =========================================================================

    @Test
    void testCreatePayment_WhenPlayerDoesNotOwnBooking_ThrowsAccessDeniedException() {
        standardBooking.setPlayer(otherPlayer); // Belongs to user-player-2
        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(standardBooking));

        PaymentRequestDTO req = new PaymentRequestDTO();
        req.setBookingId("b-1");
        req.setAmount(1000.0);
        req.setPaymentMethod("CREDIT_CARD");

        assertThrows(AccessDeniedException.class, () -> paymentService.createPayment(req));
    }

    @Test
    void testGetPaymentById_WhenPlayerDoesNotOwnPayment_ThrowsAccessDeniedException() {
        standardBooking.setPlayer(otherPlayer);
        Payment payment = new Payment();
        payment.setPaymentId("pay-1");
        payment.setBooking(standardBooking);

        when(paymentRepository.findById("pay-1")).thenReturn(Optional.of(payment));

        assertThrows(AccessDeniedException.class, () -> paymentService.getPaymentById("pay-1"));
    }

    // =========================================================================
    // 4. MOCK GATEWAY LIFECYCLE & OUTCOMES (P2-22, P2-24, P2-25, P2-26, P2-27)
    // =========================================================================

    @Test
    void testMockGateway_CreateOrder_GeneratesUniqueReferenceAndServerAmount() {
        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(standardBooking));
        when(paymentRepository.findByBookingBookingId("b-1")).thenReturn(Collections.emptyList());
        when(mockOrderRepository.findByBookingIdAndStatus("b-1", "CREATED")).thenReturn(Collections.emptyList());
        when(mockOrderRepository.save(any(MockOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        MockOrderRequestDTO req = new MockOrderRequestDTO();
        req.setBookingId("b-1");

        MockOrderResponseDTO response = mockGatewayService.createOrder(req);

        assertNotNull(response.getOrderId());
        assertNotNull(response.getTransactionReference());
        assertTrue(response.getTransactionReference().startsWith("TXN-"));
        assertEquals(1000.0, response.getAmount());
        assertEquals("CREATED", response.getStatus());
    }

    @Test
    void testMockGateway_CreateOrder_WhenCreatedOrderAlreadyExists_ReturnsItIdempotently() {
        MockOrder existingOrder = new MockOrder();
        existingOrder.setOrderId("ord-existing");
        existingOrder.setBookingId("b-1");
        existingOrder.setAmount(1000.0);
        existingOrder.setStatus("CREATED");
        existingOrder.setTransactionReference("TXN-EXISTING");

        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(standardBooking));
        when(paymentRepository.findByBookingBookingId("b-1")).thenReturn(Collections.emptyList());
        when(mockOrderRepository.findByBookingIdAndStatus("b-1", "CREATED")).thenReturn(List.of(existingOrder));

        MockOrderRequestDTO req = new MockOrderRequestDTO();
        req.setBookingId("b-1");

        MockOrderResponseDTO response = mockGatewayService.createOrder(req);

        assertEquals("ord-existing", response.getOrderId());
        assertEquals("TXN-EXISTING", response.getTransactionReference());
        verify(mockOrderRepository, never()).save(any(MockOrder.class));
    }

    @Test
    void testMockGateway_CheckoutSuccess_ConfirmsBookingAndReturnsPayment() {
        MockOrder order = new MockOrder();
        order.setOrderId("ord-1");
        order.setBookingId("b-1");
        order.setPlayerId("player-1");
        order.setAmount(1000.0);
        order.setStatus("CREATED");
        order.setTransactionReference("TXN-TEST-123");

        when(mockOrderRepository.findByOrderIdForUpdate("ord-1")).thenReturn(Optional.of(order));
        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(standardBooking));
        when(paymentRepository.findByBookingBookingId("b-1")).thenReturn(Collections.emptyList());

        Payment savedPayment = new Payment();
        savedPayment.setPaymentId("pay-mock-1");
        savedPayment.setBooking(standardBooking);
        savedPayment.setAmount(1000.0);
        savedPayment.setPaymentMethod("MOCK_GATEWAY");
        savedPayment.setStatus(PaymentStatus.INITIATED);
        savedPayment.setTransactionReference(order.getTransactionReference());

        when(paymentRepository.save(any(Payment.class))).thenReturn(savedPayment);
        when(paymentRepository.findByPaymentIdForUpdate("pay-mock-1")).thenReturn(Optional.of(savedPayment));

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ord-1");
        checkoutReq.setOutcome("SUCCESS");

        PaymentResponseDTO response = mockGatewayService.processCheckout(checkoutReq);

        assertEquals("SUCCESS", order.getStatus());
        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
        assertEquals(BookingStatus.CONFIRMED, standardBooking.getStatus());
        assertEquals("TXN-TEST-123", response.getTransactionReference());
    }

    @Test
    void testMockGateway_CheckoutSuccess_RepeatedCallIsIdempotent() {
        MockOrder order = new MockOrder();
        order.setOrderId("ord-1");
        order.setBookingId("b-1");
        order.setPlayerId("player-1");
        order.setAmount(1000.0);
        order.setStatus("SUCCESS");
        order.setTransactionReference("TXN-TEST-123");

        Payment existingPayment = new Payment();
        existingPayment.setPaymentId("pay-1");
        existingPayment.setBooking(standardBooking);
        existingPayment.setAmount(1000.0);
        existingPayment.setStatus(PaymentStatus.SUCCESS);
        existingPayment.setTransactionReference("TXN-TEST-123");

        when(mockOrderRepository.findByOrderIdForUpdate("ord-1")).thenReturn(Optional.of(order));
        when(paymentRepository.findByBookingBookingId("b-1")).thenReturn(List.of(existingPayment));

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ord-1");
        checkoutReq.setOutcome("SUCCESS");

        PaymentResponseDTO response = mockGatewayService.processCheckout(checkoutReq);

        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
        assertEquals("pay-1", response.getPaymentId());
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void testMockGateway_CheckoutFailed_LeavesBookingPendingAndOrderFailed() {
        MockOrder order = new MockOrder();
        order.setOrderId("ord-1");
        order.setBookingId("b-1");
        order.setPlayerId("player-1");
        order.setAmount(1000.0);
        order.setStatus("CREATED");
        order.setTransactionReference("TXN-TEST-456");

        when(mockOrderRepository.findByOrderIdForUpdate("ord-1")).thenReturn(Optional.of(order));
        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(standardBooking));
        when(paymentRepository.findByBookingBookingId("b-1")).thenReturn(Collections.emptyList());

        Payment savedPayment = new Payment();
        savedPayment.setPaymentId("pay-mock-failed");
        savedPayment.setBooking(standardBooking);
        savedPayment.setAmount(1000.0);
        savedPayment.setPaymentMethod("MOCK_GATEWAY");
        savedPayment.setStatus(PaymentStatus.INITIATED);
        savedPayment.setTransactionReference(order.getTransactionReference());

        when(paymentRepository.save(any(Payment.class))).thenReturn(savedPayment);
        when(paymentRepository.findByPaymentIdForUpdate("pay-mock-failed")).thenReturn(Optional.of(savedPayment));

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ord-1");
        checkoutReq.setOutcome("FAILED");

        PaymentResponseDTO response = mockGatewayService.processCheckout(checkoutReq);

        assertEquals("FAILED", order.getStatus());
        assertEquals(PaymentStatus.FAILED, response.getStatus());
        assertEquals(BookingStatus.PENDING, standardBooking.getStatus(), "Booking must not be confirmed on failed checkout");
    }

    @Test
    void testMockGateway_CheckoutFailed_RepeatedCallIsIdempotent() {
        MockOrder order = new MockOrder();
        order.setOrderId("ord-1");
        order.setBookingId("b-1");
        order.setPlayerId("player-1");
        order.setAmount(1000.0);
        order.setStatus("FAILED");
        order.setTransactionReference("TXN-TEST-456");

        Payment existingPayment = new Payment();
        existingPayment.setPaymentId("pay-failed");
        existingPayment.setBooking(standardBooking);
        existingPayment.setAmount(1000.0);
        existingPayment.setStatus(PaymentStatus.FAILED);
        existingPayment.setTransactionReference("TXN-TEST-456");

        when(mockOrderRepository.findByOrderIdForUpdate("ord-1")).thenReturn(Optional.of(order));
        when(paymentRepository.findByBookingBookingId("b-1")).thenReturn(List.of(existingPayment));

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ord-1");
        checkoutReq.setOutcome("FAILED");

        PaymentResponseDTO response = mockGatewayService.processCheckout(checkoutReq);

        assertEquals(PaymentStatus.FAILED, response.getStatus());
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void testMockGateway_CheckoutCancelled_LeavesBookingPendingAndOrderCancelled() {
        MockOrder order = new MockOrder();
        order.setOrderId("ord-1");
        order.setBookingId("b-1");
        order.setPlayerId("player-1");
        order.setAmount(1000.0);
        order.setStatus("CREATED");
        order.setTransactionReference("TXN-TEST-789");

        when(mockOrderRepository.findByOrderIdForUpdate("ord-1")).thenReturn(Optional.of(order));

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ord-1");
        checkoutReq.setOutcome("CANCELLED");

        PaymentResponseDTO response = mockGatewayService.processCheckout(checkoutReq);

        assertEquals("CANCELLED", order.getStatus());
        assertEquals("TXN-TEST-789", response.getTransactionReference());
        assertEquals(BookingStatus.PENDING, standardBooking.getStatus());
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void testMockGateway_CheckoutSuccessOnFailedOrder_IsRejected() {
        MockOrder order = new MockOrder();
        order.setOrderId("ord-1");
        order.setBookingId("b-1");
        order.setPlayerId("player-1");
        order.setStatus("FAILED");

        when(mockOrderRepository.findByOrderIdForUpdate("ord-1")).thenReturn(Optional.of(order));

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ord-1");
        checkoutReq.setOutcome("SUCCESS");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> mockGatewayService.processCheckout(checkoutReq));
        assertTrue(ex.getMessage().contains("Cannot convert FAILED or CANCELLED order to SUCCESS"));
    }
}
