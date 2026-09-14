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
import com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.MockOrderRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PaymentRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IPaymentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class Phase6Subphase6CTest {

    @Mock
    private MockOrderRepository mockOrderRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private IPaymentService paymentService;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private MockGatewayServiceImpl mockGatewayService;

    private User authUser;
    private Player authPlayer;
    private Booking pendingBooking;

    @BeforeEach
    void setUp() {
        authUser = new User("USR_P6C_01", "P6C Player", "p6c.player@test.local", "9998887776", UserStatus.ACTIVE, "Pass@123");

        authPlayer = new Player("PLY_P6C_01", "P6C Player", "p6c.player@test.local", "9998887776", UserStatus.ACTIVE, authUser, "Indiranagar", "INTERMEDIATE", "Football");

        Role playerRole = new Role("role-ply", "PLAYER");
        UserRole userRole = new UserRole("ur-p6c", authUser, playerRole);
        userRole.setStatus(UserStatus.ACTIVE);

        pendingBooking = new Booking();
        pendingBooking.setBookingId("BKI_P6C_TEST_01");
        pendingBooking.setPlayer(authPlayer);
        pendingBooking.setStatus(BookingStatus.PENDING);
        pendingBooking.setTotalAmount(1800.0);

        CustomUserDetails userDetails = new CustomUserDetails(authUser, List.of(userRole));
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("P6-21 / P6-22: Create Mock Order succeeds and mirrors authoritative booking amount")
    void testCreateOrder_Success() {
        when(bookingRepository.findByBookingIdForUpdate("BKI_P6C_TEST_01"))
                .thenReturn(Optional.of(pendingBooking));
        when(playerRepository.findById("PLY_P6C_01")).thenReturn(Optional.of(authPlayer));
        when(paymentRepository.findByBookingBookingId("BKI_P6C_TEST_01"))
                .thenReturn(Collections.emptyList());
        when(mockOrderRepository.findByBookingIdAndStatus("BKI_P6C_TEST_01", "CREATED"))
                .thenReturn(Collections.emptyList());

        when(mockOrderRepository.save(any(MockOrder.class))).thenAnswer(invocation -> {
            MockOrder order = invocation.getArgument(0);
            return order;
        });

        MockOrderRequestDTO req = new MockOrderRequestDTO();
        req.setBookingId("BKI_P6C_TEST_01");

        MockOrderResponseDTO response = mockGatewayService.createOrder(req);

        assertNotNull(response);
        assertEquals("BKI_P6C_TEST_01", response.getBookingId());
        assertEquals(1800.0, response.getAmount());
        assertEquals("CREATED", response.getStatus());
        assertNotNull(response.getOrderId());
        assertNotNull(response.getTransactionReference());
        verify(mockOrderRepository, times(1)).save(any(MockOrder.class));
    }

    @Test
    @DisplayName("P6-27: Create Mock Order is idempotent when open CREATED order exists")
    void testCreateOrder_Idempotency() {
        when(bookingRepository.findByBookingIdForUpdate("BKI_P6C_TEST_01"))
                .thenReturn(Optional.of(pendingBooking));
        when(playerRepository.findById("PLY_P6C_01")).thenReturn(Optional.of(authPlayer));
        when(paymentRepository.findByBookingBookingId("BKI_P6C_TEST_01"))
                .thenReturn(Collections.emptyList());

        MockOrder existingOrder = new MockOrder();
        existingOrder.setOrderId("ORD_EXISTING_123");
        existingOrder.setBookingId("BKI_P6C_TEST_01");
        existingOrder.setPlayerId("PLY_P6C_01");
        existingOrder.setAmount(1800.0);
        existingOrder.setStatus("CREATED");
        existingOrder.setTransactionReference("TXN_EXISTING_123");

        when(mockOrderRepository.findByBookingIdAndStatus("BKI_P6C_TEST_01", "CREATED"))
                .thenReturn(List.of(existingOrder));

        MockOrderRequestDTO req = new MockOrderRequestDTO();
        req.setBookingId("BKI_P6C_TEST_01");

        MockOrderResponseDTO response = mockGatewayService.createOrder(req);

        assertNotNull(response);
        assertEquals("ORD_EXISTING_123", response.getOrderId());
        assertEquals("TXN_EXISTING_123", response.getTransactionReference());
        verify(mockOrderRepository, never()).save(any(MockOrder.class));
    }

    @Test
    @DisplayName("P6-23: Supported payment methods are configured and returned authoritatively")
    void testGetSupportedPaymentMethods() {
        List<String> methods = mockGatewayService.getSupportedPaymentMethods();
        assertNotNull(methods);
        assertTrue(methods.contains("UPI"));
        assertTrue(methods.contains("CARD"));
        assertTrue(methods.contains("NET_BANKING"));
        assertTrue(methods.contains("WALLET"));
    }

    @Test
    @DisplayName("P6-24: Checkout SUCCESS transitions order to SUCCESS, sets payment method, and confirms booking")
    void testProcessCheckout_Success() {
        MockOrder order = new MockOrder();
        order.setOrderId("ORD_101");
        order.setBookingId("BKI_P6C_TEST_01");
        order.setPlayerId("PLY_P6C_01");
        order.setAmount(1800.0);
        order.setStatus("CREATED");
        order.setTransactionReference("TXN_ORD_101");

        when(mockOrderRepository.findByOrderIdForUpdate("ORD_101")).thenReturn(Optional.of(order));
        when(playerRepository.findById("PLY_P6C_01")).thenReturn(Optional.of(authPlayer));

        PaymentResponseDTO initiatedPayment = new PaymentResponseDTO();
        initiatedPayment.setPaymentId("PAY_INITIATED_01");
        initiatedPayment.setBookingId("BKI_P6C_TEST_01");
        initiatedPayment.setAmount(1800.0);
        initiatedPayment.setStatus(PaymentStatus.INITIATED);
        initiatedPayment.setPaymentMethod("UPI");
        initiatedPayment.setTransactionReference("TXN_ORD_101");

        PaymentResponseDTO successPayment = new PaymentResponseDTO();
        successPayment.setPaymentId("PAY_INITIATED_01");
        successPayment.setBookingId("BKI_P6C_TEST_01");
        successPayment.setAmount(1800.0);
        successPayment.setStatus(PaymentStatus.SUCCESS);
        successPayment.setPaymentMethod("UPI");
        successPayment.setTransactionReference("TXN_ORD_101");

        when(paymentService.createPaymentInternal(any(PaymentRequestDTO.class))).thenReturn(initiatedPayment);
        when(paymentService.markPaymentSuccess("PAY_INITIATED_01")).thenReturn(successPayment);

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ORD_101");
        checkoutReq.setOutcome("SUCCESS");
        checkoutReq.setPaymentMethod("UPI");

        PaymentResponseDTO response = mockGatewayService.processCheckout(checkoutReq);

        assertEquals("SUCCESS", order.getStatus());
        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
        assertEquals("UPI", response.getPaymentMethod());
        assertEquals("TXN_ORD_101", response.getTransactionReference());
        verify(mockOrderRepository, times(1)).save(order);
        verify(paymentService, times(1)).markPaymentSuccess("PAY_INITIATED_01");
    }

    @Test
    @DisplayName("P6-27: Repeated SUCCESS checkout on already successful order is idempotent")
    void testProcessCheckout_Success_Idempotent() {
        MockOrder order = new MockOrder();
        order.setOrderId("ORD_ALREADY_SUCCESS");
        order.setBookingId("BKI_P6C_TEST_01");
        order.setPlayerId("PLY_P6C_01");
        order.setAmount(1800.0);
        order.setStatus("SUCCESS");
        order.setTransactionReference("TXN_ORD_SUCCESS");

        when(mockOrderRepository.findByOrderIdForUpdate("ORD_ALREADY_SUCCESS")).thenReturn(Optional.of(order));
        when(playerRepository.findById("PLY_P6C_01")).thenReturn(Optional.of(authPlayer));

        Payment existingPayment = new Payment();
        existingPayment.setPaymentId("PAY_EXISTING_SUCCESS");
        existingPayment.setBooking(pendingBooking);
        existingPayment.setAmount(1800.0);
        existingPayment.setStatus(PaymentStatus.SUCCESS);
        existingPayment.setPaymentMethod("UPI");
        existingPayment.setTransactionReference("TXN_ORD_SUCCESS");
        existingPayment.setPaymentDate(LocalDateTime.now());

        when(paymentRepository.findByBookingBookingId("BKI_P6C_TEST_01"))
                .thenReturn(List.of(existingPayment));

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ORD_ALREADY_SUCCESS");
        checkoutReq.setOutcome("SUCCESS");

        PaymentResponseDTO response = mockGatewayService.processCheckout(checkoutReq);

        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
        assertEquals("PAY_EXISTING_SUCCESS", response.getPaymentId());
        verify(paymentService, never()).createPaymentInternal(any());
        verify(paymentService, never()).markPaymentSuccess(any());
    }

    @Test
    @DisplayName("P6-25: Checkout FAILED marks order and payment FAILED without confirming booking")
    void testProcessCheckout_Failed() {
        MockOrder order = new MockOrder();
        order.setOrderId("ORD_FAILED_01");
        order.setBookingId("BKI_P6C_TEST_01");
        order.setPlayerId("PLY_P6C_01");
        order.setAmount(1800.0);
        order.setStatus("CREATED");
        order.setTransactionReference("TXN_ORD_FAILED_01");

        when(mockOrderRepository.findByOrderIdForUpdate("ORD_FAILED_01")).thenReturn(Optional.of(order));
        when(playerRepository.findById("PLY_P6C_01")).thenReturn(Optional.of(authPlayer));

        PaymentResponseDTO initiatedPayment = new PaymentResponseDTO();
        initiatedPayment.setPaymentId("PAY_FAILED_01");
        initiatedPayment.setBookingId("BKI_P6C_TEST_01");
        initiatedPayment.setAmount(1800.0);
        initiatedPayment.setStatus(PaymentStatus.INITIATED);
        initiatedPayment.setPaymentMethod("CARD");

        PaymentResponseDTO failedPayment = new PaymentResponseDTO();
        failedPayment.setPaymentId("PAY_FAILED_01");
        failedPayment.setBookingId("BKI_P6C_TEST_01");
        failedPayment.setAmount(1800.0);
        failedPayment.setStatus(PaymentStatus.FAILED);
        failedPayment.setPaymentMethod("CARD");

        when(paymentService.createPaymentInternal(any(PaymentRequestDTO.class))).thenReturn(initiatedPayment);
        when(paymentService.markPaymentFailed("PAY_FAILED_01")).thenReturn(failedPayment);

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ORD_FAILED_01");
        checkoutReq.setOutcome("FAILED");
        checkoutReq.setPaymentMethod("CARD");

        PaymentResponseDTO response = mockGatewayService.processCheckout(checkoutReq);

        assertEquals("FAILED", order.getStatus());
        assertEquals(PaymentStatus.FAILED, response.getStatus());
        verify(paymentService, times(1)).markPaymentFailed("PAY_FAILED_01");
        verify(paymentService, never()).markPaymentSuccess(any());
    }

    @Test
    @DisplayName("P6-26: Checkout CANCELLED updates order to CANCELLED and creates no payment record")
    void testProcessCheckout_Cancelled() {
        MockOrder order = new MockOrder();
        order.setOrderId("ORD_CANCEL_01");
        order.setBookingId("BKI_P6C_TEST_01");
        order.setPlayerId("PLY_P6C_01");
        order.setAmount(1800.0);
        order.setStatus("CREATED");
        order.setTransactionReference("TXN_CANCEL_01");

        when(mockOrderRepository.findByOrderIdForUpdate("ORD_CANCEL_01")).thenReturn(Optional.of(order));
        when(playerRepository.findById("PLY_P6C_01")).thenReturn(Optional.of(authPlayer));

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ORD_CANCEL_01");
        checkoutReq.setOutcome("CANCELLED");

        PaymentResponseDTO response = mockGatewayService.processCheckout(checkoutReq);

        assertEquals("CANCELLED", order.getStatus());
        assertEquals("TXN_CANCEL_01", response.getTransactionReference());
        verify(paymentService, never()).createPaymentInternal(any());
        verify(mockOrderRepository, times(1)).save(order);
    }
}
