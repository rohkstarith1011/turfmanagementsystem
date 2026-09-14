package com.crimsonlogic.turfmanagementsystem.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CancellationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CoachingClassRegistrationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CoachingClassRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.MockCheckoutRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.MockOrderRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TeamPlayerRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TeamRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.BookingResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.CancellationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.CoachingClassRegistrationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.CoachingClassResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.MockOrderResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.NotificationRequestResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.PaymentResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.TeamPlayerResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.TeamResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.AuditLog;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Cancellation;
import com.crimsonlogic.turfmanagementsystem.entity.CancellationPolicy;
import com.crimsonlogic.turfmanagementsystem.entity.Coach;
import com.crimsonlogic.turfmanagementsystem.entity.CoachingClass;
import com.crimsonlogic.turfmanagementsystem.entity.CoachingClassRegistration;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.MockOrder;
import com.crimsonlogic.turfmanagementsystem.entity.NotificationRequest;
import com.crimsonlogic.turfmanagementsystem.entity.Payment;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.Sport;
import com.crimsonlogic.turfmanagementsystem.entity.Team;
import com.crimsonlogic.turfmanagementsystem.entity.TeamPlayer;
import com.crimsonlogic.turfmanagementsystem.entity.TurfSport;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.exception.BadRequestException;
import com.crimsonlogic.turfmanagementsystem.exception.GlobalExceptionHandler;
import com.crimsonlogic.turfmanagementsystem.exception.ResourceNotFoundException;
import com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository;
import com.crimsonlogic.turfmanagementsystem.repository.BookingPlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.CancellationPolicyRepository;
import com.crimsonlogic.turfmanagementsystem.repository.CancellationRepository;
import com.crimsonlogic.turfmanagementsystem.repository.CoachRepository;
import com.crimsonlogic.turfmanagementsystem.repository.CoachingClassRegistrationRepository;
import com.crimsonlogic.turfmanagementsystem.repository.CoachingClassRepository;
import com.crimsonlogic.turfmanagementsystem.repository.MockOrderRepository;
import com.crimsonlogic.turfmanagementsystem.repository.NotificationRepository;
import com.crimsonlogic.turfmanagementsystem.repository.NotificationRequestRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PaymentRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayingAreaRepository;
import com.crimsonlogic.turfmanagementsystem.repository.RoleRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotBlockRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SportRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TeamPlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TeamRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfSportRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRoleRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ICancellationService;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationRequestService;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class Subphase2ICorrectiveTest {

    // Repositories
    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private CancellationRepository cancellationRepository;
    @Mock
    private CancellationPolicyRepository cancellationPolicyRepository;
    @Mock
    private MockOrderRepository mockOrderRepository;
    @Mock
    private TeamRepository teamRepository;
    @Mock
    private TeamPlayerRepository teamPlayerRepository;
    @Mock
    private NotificationRequestRepository notificationRequestRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private CoachingClassRepository coachingClassRepository;
    @Mock
    private CoachingClassRegistrationRepository coachingRegistrationRepository;
    @Mock
    private PlayerRepository playerRepository;
    @Mock
    private SlotRepository slotRepository;
    @Mock
    private PlayingAreaRepository playingAreaRepository;
    @Mock
    private SlotBlockRepository slotBlockRepository;
    @Mock
    private BookingPlayerRepository bookingPlayerRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UserRoleRepository userRoleRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private CoachRepository coachRepository;
    @Mock
    private TurfSportRepository turfSportRepository;
    @Mock
    private SportRepository sportRepository;

    // Services
    @Mock
    private INotificationService notificationService;
    @Mock
    private INotificationRequestService notificationRequestService;
    @Mock
    private ICancellationService cancellationService;

    private BookingServiceImpl bookingService;
    private PaymentServiceImpl paymentService;
    private CancellationServiceImpl cancellationServiceImpl;
    private MockGatewayServiceImpl mockGatewayService;
    private TeamServiceImpl teamService;
    private TeamPlayerServiceImpl teamPlayerService;
    private NotificationRequestServiceImpl notificationRequestServiceImpl;
    private CoachingClassServiceImpl coachingClassService;
    private CoachingClassRegistrationServiceImpl coachingClassRegistrationService;

    private GlobalExceptionHandler globalExceptionHandler;

    // Test identities
    private User mockUserA;
    private User mockUserB;
    private User mockAdminUser;
    private User mockCoachUser;

    private CustomUserDetails userDetailsA;
    private CustomUserDetails userDetailsB;
    private CustomUserDetails userDetailsAdmin;
    private CustomUserDetails userDetailsCoach;

    private Player mockPlayerA;
    private Player mockPlayerB;
    private Coach mockCoach;

    @BeforeEach
    void setUp() {
        globalExceptionHandler = new GlobalExceptionHandler();

        // Users
        mockUserA = new User();
        mockUserA.setUserId("USR-A");
        mockUserA.setName("Alice Player");
        mockUserA.setEmail("alice@test.com");
        mockUserA.setStatus(UserStatus.ACTIVE);

        mockUserB = new User();
        mockUserB.setUserId("USR-B");
        mockUserB.setName("Bob Player");
        mockUserB.setEmail("bob@test.com");
        mockUserB.setStatus(UserStatus.ACTIVE);

        mockAdminUser = new User();
        mockAdminUser.setUserId("USR-ADMIN");
        mockAdminUser.setName("Admin User");
        mockAdminUser.setStatus(UserStatus.ACTIVE);

        mockCoachUser = new User();
        mockCoachUser.setUserId("USR-COACH");
        mockCoachUser.setName("Coach Charlie");
        mockCoachUser.setStatus(UserStatus.ACTIVE);

        // Roles & UserDetails
        Role rolePlayer = new Role();
        rolePlayer.setRoleId("ROLE_PLAYER_ID");
        rolePlayer.setRoleName("PLAYER");

        UserRole urA = new UserRole();
        urA.setUser(mockUserA);
        urA.setRole(rolePlayer);
        urA.setStatus(UserStatus.ACTIVE);
        userDetailsA = new CustomUserDetails(mockUserA, List.of(urA));

        UserRole urB = new UserRole();
        urB.setUser(mockUserB);
        urB.setRole(rolePlayer);
        urB.setStatus(UserStatus.ACTIVE);
        userDetailsB = new CustomUserDetails(mockUserB, List.of(urB));

        Role roleAdmin = new Role();
        roleAdmin.setRoleId("ROLE_ADMIN_ID");
        roleAdmin.setRoleName("ADMIN");

        UserRole urAdmin = new UserRole();
        urAdmin.setUser(mockAdminUser);
        urAdmin.setRole(roleAdmin);
        urAdmin.setStatus(UserStatus.ACTIVE);
        userDetailsAdmin = new CustomUserDetails(mockAdminUser, List.of(urAdmin));

        Role roleCoach = new Role();
        roleCoach.setRoleId("ROLE_COACH_ID");
        roleCoach.setRoleName("COACH");

        UserRole urCoach = new UserRole();
        urCoach.setUser(mockCoachUser);
        urCoach.setRole(roleCoach);
        urCoach.setStatus(UserStatus.ACTIVE);
        userDetailsCoach = new CustomUserDetails(mockCoachUser, List.of(urCoach));

        // Players & Coach
        mockPlayerA = new Player();
        mockPlayerA.setPlayerId("PLR-A");
        mockPlayerA.setUser(mockUserA);
        mockPlayerA.setName("Alice Player");
        mockPlayerA.setStatus(UserStatus.ACTIVE);

        mockPlayerB = new Player();
        mockPlayerB.setPlayerId("PLR-B");
        mockPlayerB.setUser(mockUserB);
        mockPlayerB.setName("Bob Player");
        mockPlayerB.setStatus(UserStatus.ACTIVE);

        mockCoach = new Coach();
        mockCoach.setCoachId("COACH-01");
        mockCoach.setUser(mockCoachUser);
        mockCoach.setName("Coach Charlie");
        mockCoach.setStatus(UserStatus.ACTIVE);

        // Service Instantiations
        paymentService = new PaymentServiceImpl(
                paymentRepository,
                bookingRepository,
                notificationRequestService,
                notificationService,
                auditLogRepository,
                cancellationService);

        bookingService = new BookingServiceImpl(
                bookingRepository,
                playerRepository,
                slotRepository,
                userRoleRepository,
                roleRepository,
                slotBlockRepository,
                notificationService,
                auditLogRepository,
                playingAreaRepository,
                bookingPlayerRepository);

        cancellationServiceImpl = new CancellationServiceImpl(
                bookingRepository,
                cancellationRepository,
                cancellationPolicyRepository,
                paymentRepository,
                paymentService,
                notificationService,
                auditLogRepository,
                notificationRepository);

        mockGatewayService = new MockGatewayServiceImpl(
                mockOrderRepository,
                bookingRepository,
                paymentService,
                paymentRepository,
                playerRepository,
                auditLogRepository);

        teamService = new TeamServiceImpl(
                teamRepository,
                playerRepository,
                sportRepository,
                teamPlayerRepository,
                auditLogRepository);

        teamPlayerService = new TeamPlayerServiceImpl(
                teamPlayerRepository,
                teamRepository,
                playerRepository,
                auditLogRepository);

        notificationRequestServiceImpl = new NotificationRequestServiceImpl(
                notificationRequestRepository,
                notificationRepository,
                teamPlayerRepository,
                teamRepository,
                playerRepository,
                userRepository,
                bookingRepository,
                coachRepository,
                paymentRepository,
                auditLogRepository,
                cancellationServiceImpl);

        coachingClassService = new CoachingClassServiceImpl(
                coachingClassRepository,
                coachRepository,
                turfSportRepository,
                auditLogRepository);

        coachingClassRegistrationService = new CoachingClassRegistrationServiceImpl(
                coachingRegistrationRepository,
                coachingClassRepository,
                playerRepository,
                userRoleRepository,
                roleRepository,
                auditLogRepository,
                notificationService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setSecurityContext(CustomUserDetails userDetails) {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(userDetails);
        when(auth.isAuthenticated()).thenReturn(true);

        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(securityContext);
    }

    // =========================================================================
    // P2-47: AUDIT COVERAGE & TRANSACTION INTEGRITY
    // =========================================================================

    @Test
    void test1_Audit_BookingCancellation_Logged() {
        setSecurityContext(userDetailsA);

        Facility fac = new Facility();
        fac.setFacilityId("FAC-001");
        fac.setStatus("ACTIVE");

        PlayingArea pa = new PlayingArea();
        pa.setFacility(fac);

        Slot slot = new Slot();
        slot.setSlotDate(LocalDate.now().plusDays(2));
        slot.setStartTime(LocalTime.of(10, 0));
        slot.setPlayingArea(pa);

        Booking booking = new Booking();
        booking.setBookingId("BKG-001");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setSlot(slot);
        booking.setBookingDate(slot.getSlotDate());
        booking.setStartTime(slot.getStartTime());
        booking.setTotalAmount(100.0);

        CancellationPolicy policy = new CancellationPolicy();
        policy.setFullRefundHours(24);
        policy.setFullRefundPercentage(100.0);
        policy.setStatus("ACTIVE");

        CancellationRequestDTO req = new CancellationRequestDTO();
        req.setBookingId("BKG-001");
        req.setReason("Change of plans");

        when(bookingRepository.findByBookingIdForUpdate("BKG-001")).thenReturn(Optional.of(booking));
        when(cancellationRepository.findByBookingBookingId("BKG-001")).thenReturn(Optional.empty());
        when(cancellationPolicyRepository.findByFacilityFacilityId("FAC-001")).thenReturn(Optional.of(policy));
        when(cancellationRepository.save(any(Cancellation.class))).thenAnswer(i -> {
            Cancellation c = i.getArgument(0);
            c.setCancellationId("CAN-001");
            return c;
        });

        cancellationServiceImpl.cancelBooking(req);

        // Verify AuditLog captured cancellation with actor, entity, and old/new state
        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeastOnce()).save(logCaptor.capture());

        AuditLog log = logCaptor.getAllValues().stream()
                .filter(l -> "BOOKING_CANCELLATION".equals(l.getEntityType()))
                .findFirst().orElseThrow();

        assertEquals("CAN-001", log.getEntityId());
        assertEquals("CANCELLED", log.getAction());
        assertEquals("CONFIRMED", log.getOldValue());
        assertEquals("CANCELLED", log.getNewValue());
        assertEquals("USR-A", log.getPerformedBy().getUserId());
        assertNotNull(log.getTimestamp());
    }

    @Test
    void test2_Audit_BookingReschedule_Logged() {
        setSecurityContext(userDetailsA);

        Facility fac = new Facility();
        fac.setFacilityId("FAC-001");
        fac.setStatus("ACTIVE");
        fac.setAvailability(true);
        fac.setCapacity(10);

        PlayingArea pa = new PlayingArea();
        pa.setPlayingAreaId("PA-001");
        pa.setFacility(fac);
        pa.setStatus("ACTIVE");

        Sport sport = new Sport();
        sport.setSportId("SPORT-01");
        TurfSport ts = new TurfSport();
        ts.setTurfSportId("TS-01");
        ts.setSport(sport);
        pa.setTurfSport(ts);

        Slot oldSlot = new Slot();
        oldSlot.setSlotId("SLOT-OLD");
        oldSlot.setPlayingArea(pa);
        oldSlot.setSlotDate(LocalDate.now().plusDays(2));
        oldSlot.setStartTime(LocalTime.of(10, 0));
        oldSlot.setEndTime(LocalTime.of(11, 0));
        oldSlot.setStatus("ACTIVE");

        Slot newSlot = new Slot();
        newSlot.setSlotId("SLOT-NEW");
        newSlot.setPlayingArea(pa);
        newSlot.setSlotDate(LocalDate.now().plusDays(3));
        newSlot.setStartTime(LocalTime.of(14, 0));
        newSlot.setEndTime(LocalTime.of(15, 0));
        newSlot.setStatus("ACTIVE");

        Booking booking = new Booking();
        booking.setBookingId("BKG-002");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setSlot(oldSlot);
        booking.setBookingDate(oldSlot.getSlotDate());
        booking.setStartTime(oldSlot.getStartTime());
        booking.setEndTime(oldSlot.getEndTime());
        booking.setNumberOfPlayers(4);

        when(bookingRepository.findByBookingIdForUpdate("BKG-002")).thenReturn(Optional.of(booking));
        when(slotRepository.findByIdForUpdate("SLOT-NEW")).thenReturn(Optional.of(newSlot));
        when(playingAreaRepository.findByIdForUpdate("PA-001")).thenReturn(Optional.of(pa));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        bookingService.rescheduleBooking("BKG-002", "SLOT-NEW");

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeastOnce()).save(logCaptor.capture());

        AuditLog log = logCaptor.getAllValues().stream()
                .filter(l -> "BOOKING".equals(l.getEntityType()) && "RESCHEDULED".equals(l.getAction()))
                .findFirst().orElseThrow();

        assertEquals("BKG-002", log.getEntityId());
        assertEquals("SLOT-OLD", log.getOldValue());
        assertEquals("SLOT-NEW", log.getNewValue());
        assertEquals("USR-A", log.getPerformedBy().getUserId());
    }

    @Test
    void test3_Audit_BookingCompletion_Logged() {
        setSecurityContext(userDetailsAdmin);

        Slot slot3 = new Slot();
        slot3.setSlotId("SLOT-003");
        Booking booking = new Booking();
        booking.setBookingId("BKG-003");
        booking.setPlayer(mockPlayerA);
        booking.setSlot(slot3);
        booking.setBookingDate(LocalDate.now());
        booking.setStartTime(LocalTime.of(10, 0));
        booking.setEndTime(LocalTime.of(11, 0));
        booking.setStatus(BookingStatus.CONFIRMED);

        when(bookingRepository.findByBookingIdForUpdate("BKG-003")).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        bookingService.completeBooking("BKG-003");

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeastOnce()).save(logCaptor.capture());

        AuditLog log = logCaptor.getAllValues().stream()
                .filter(l -> "BOOKING".equals(l.getEntityType()) && "COMPLETED".equals(l.getAction()))
                .findFirst().orElseThrow();

        assertEquals("BKG-003", log.getEntityId());
        assertEquals("CONFIRMED", log.getOldValue());
        assertEquals("COMPLETED", log.getNewValue());
        assertEquals("USR-ADMIN", log.getPerformedBy().getUserId());
    }

    @Test
    void test4_Audit_BookingNoShow_Logged() {
        setSecurityContext(userDetailsAdmin);

        Slot slot4 = new Slot();
        slot4.setSlotId("SLOT-004");
        Booking booking = new Booking();
        booking.setBookingId("BKG-004");
        booking.setPlayer(mockPlayerA);
        booking.setSlot(slot4);
        booking.setBookingDate(LocalDate.now());
        booking.setStartTime(LocalTime.of(10, 0));
        booking.setEndTime(LocalTime.of(11, 0));
        booking.setStatus(BookingStatus.CONFIRMED);

        when(bookingRepository.findByBookingIdForUpdate("BKG-004")).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        bookingService.noShowBooking("BKG-004");

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeastOnce()).save(logCaptor.capture());

        AuditLog log = logCaptor.getAllValues().stream()
                .filter(l -> "BOOKING".equals(l.getEntityType()) && "NO_SHOW".equals(l.getAction()))
                .findFirst().orElseThrow();

        assertEquals("BKG-004", log.getEntityId());
        assertEquals("CONFIRMED", log.getOldValue());
        assertEquals("NO_SHOW", log.getNewValue());
    }

    @Test
    void test5_Audit_PaymentSuccess_Logged() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-005");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.PENDING);
        booking.setNeedCoach(false);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-005");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.INITIATED);
        payment.setAmount(200.0);

        when(paymentRepository.findByPaymentIdForUpdate("PAY-005")).thenReturn(Optional.of(payment));
        when(bookingRepository.findByBookingIdForUpdate("BKG-005")).thenReturn(Optional.of(booking));
        when(paymentRepository.findByBookingBookingId("BKG-005")).thenReturn(List.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        paymentService.markPaymentSuccess("PAY-005");

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeastOnce()).save(logCaptor.capture());

        AuditLog log = logCaptor.getAllValues().stream()
                .filter(l -> "PAYMENT".equals(l.getEntityType()) && "SUCCESS".equals(l.getAction()))
                .findFirst().orElseThrow();

        assertEquals("PAY-005", log.getEntityId());
        assertEquals("INITIATED", log.getOldValue());
        assertEquals("SUCCESS", log.getNewValue());
    }

    @Test
    void test6_Audit_PaymentFailed_Logged() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-006");
        booking.setPlayer(mockPlayerA);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-006");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.INITIATED);

        when(paymentRepository.findByPaymentIdForUpdate("PAY-006")).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        paymentService.markPaymentFailed("PAY-006");

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeastOnce()).save(logCaptor.capture());

        AuditLog log = logCaptor.getAllValues().stream()
                .filter(l -> "PAYMENT".equals(l.getEntityType()) && "FAILED".equals(l.getAction()))
                .findFirst().orElseThrow();

        assertEquals("PAY-006", log.getEntityId());
        assertEquals("INITIATED", log.getOldValue());
        assertEquals("FAILED", log.getNewValue());
    }

    @Test
    void test7_Audit_PaymentRefund_Logged() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-007");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-007");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setAmount(150.0);

        when(paymentRepository.findByPaymentIdForUpdate("PAY-007")).thenReturn(Optional.of(payment));
        when(bookingRepository.findByBookingIdForUpdate("BKG-007")).thenReturn(Optional.of(booking));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        paymentService.refundPayment("PAY-007", 150.0);

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeastOnce()).save(logCaptor.capture());

        AuditLog log = logCaptor.getAllValues().stream()
                .filter(l -> "PAYMENT".equals(l.getEntityType()) && "REFUNDED".equals(l.getAction()))
                .findFirst().orElseThrow();

        assertEquals("PAY-007", log.getEntityId());
        assertEquals("SUCCESS", log.getOldValue());
        assertEquals("REFUNDED", log.getNewValue());
    }

    @Test
    void test8_Audit_MockOrderLifecycle_Logged() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-008");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.PENDING);
        booking.setTotalAmount(100.0);

        when(bookingRepository.findByBookingIdForUpdate("BKG-008")).thenReturn(Optional.of(booking));
        when(mockOrderRepository.findByBookingIdAndStatus("BKG-008", "CREATED")).thenReturn(Collections.emptyList());
        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));
        when(mockOrderRepository.save(any(MockOrder.class))).thenAnswer(i -> {
            MockOrder o = i.getArgument(0);
            o.setOrderId("ORD-008");
            return o;
        });

        MockOrderRequestDTO orderReq = new MockOrderRequestDTO();
        orderReq.setBookingId("BKG-008");

        // 1. Create order
        MockOrderResponseDTO orderRes = mockGatewayService.createOrder(orderReq);
        assertNotNull(orderRes);

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeastOnce()).save(logCaptor.capture());

        AuditLog createLog = logCaptor.getAllValues().stream()
                .filter(l -> "MOCK_ORDER".equals(l.getEntityType()) && "CREATE".equals(l.getAction()))
                .findFirst().orElseThrow();
        assertEquals("ORD-008", createLog.getEntityId());
        assertNull(createLog.getOldValue());
        assertEquals("CREATED", createLog.getNewValue());
    }

    @Test
    void test9_Audit_TeamLifecycle_Logged() {
        setSecurityContext(userDetailsA);

        Sport sport = new Sport();
        sport.setSportId("SPORT-01");
        sport.setStatus("ACTIVE");

        Team team = new Team();
        team.setTeamId("TEAM-001");
        team.setName("FC Barcelona");
        team.setCreatedBy(mockPlayerA);
        team.setSport(sport);
        team.setStatus("ACTIVE");

        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));
        when(sportRepository.findById("SPORT-01")).thenReturn(Optional.of(sport));
        when(teamRepository.save(any(Team.class))).thenAnswer(i -> {
            Team t = i.getArgument(0);
            if (t.getTeamId() == null) t.setTeamId("TEAM-001");
            return t;
        });
        when(teamRepository.findById("TEAM-001")).thenReturn(Optional.of(team));

        // Create
        TeamRequestDTO createReq = new TeamRequestDTO();
        createReq.setName("FC Barcelona");
        createReq.setSportId("SPORT-01");
        createReq.setCreatedBy("PLR-A");
        teamService.createTeam(createReq);

        // Update
        TeamRequestDTO updateReq = new TeamRequestDTO();
        updateReq.setName("FC Barcelona Updated");
        updateReq.setSportId("SPORT-01");
        updateReq.setCreatedBy("PLR-A");
        teamService.updateTeam("TEAM-001", updateReq);

        // Deactivate
        teamService.deactivateTeam("TEAM-001");

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeast(3)).save(logCaptor.capture());

        List<AuditLog> teamLogs = logCaptor.getAllValues().stream()
                .filter(l -> "TEAM".equals(l.getEntityType()))
                .toList();

        assertTrue(teamLogs.stream().anyMatch(l -> "CREATE".equals(l.getAction()) && "ACTIVE".equals(l.getNewValue())));
        assertTrue(teamLogs.stream().anyMatch(l -> "UPDATE".equals(l.getAction()) && "FC Barcelona".equals(l.getOldValue()) && "FC Barcelona Updated".equals(l.getNewValue())));
        assertTrue(teamLogs.stream().anyMatch(l -> "DEACTIVATE".equals(l.getAction()) && "ACTIVE".equals(l.getOldValue()) && "INACTIVE".equals(l.getNewValue())));
    }

    @Test
    void test10_Audit_InvitationLifecycle_Logged() {
        setSecurityContext(userDetailsA);

        Team team = new Team();
        team.setTeamId("TEAM-001");
        team.setName("Team Alpha");
        team.setCreatedBy(mockPlayerA);

        team.setStatus("ACTIVE");
        when(userRepository.findById("USR-A")).thenReturn(Optional.of(mockUserA));
        when(userRepository.findById("USR-B")).thenReturn(Optional.of(mockUserB));
        when(playerRepository.findByUserUserId("USR-A")).thenReturn(Optional.of(mockPlayerA));
        when(playerRepository.findByUserUserId("USR-B")).thenReturn(Optional.of(mockPlayerB));
        when(teamRepository.findByTeamIdForUpdate("TEAM-001")).thenReturn(Optional.of(team));
        when(teamRepository.findById("TEAM-001")).thenReturn(Optional.of(team));
        when(notificationRequestRepository.findByReceiverUserIdAndStatus("USR-B", "PENDING")).thenReturn(Collections.emptyList());
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEAM-001", "PLR-B")).thenReturn(Optional.empty());
        when(notificationRequestRepository.saveAndFlush(any(NotificationRequest.class))).thenAnswer(i -> {
            NotificationRequest nr = i.getArgument(0);
            nr.setNotificationRequestId("REQ-INV-01");
            return nr;
        });

        NotificationRequestRequestDTO inviteReq = new NotificationRequestRequestDTO();
        inviteReq.setRequestType("PLAYER_INVITATION");
        inviteReq.setSenderUserId("USR-A");
        inviteReq.setReceiverUserId("USR-B");
        inviteReq.setTeamId("TEAM-001");
        inviteReq.setMessage("Join our team!");

        notificationRequestServiceImpl.createPlayerInvitation(inviteReq);

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeastOnce()).save(logCaptor.capture());

        AuditLog log = logCaptor.getAllValues().stream()
                .filter(l -> "PLAYER_INVITATION".equals(l.getEntityType()) && "CREATE".equals(l.getAction()))
                .findFirst().orElseThrow();

        assertEquals("REQ-INV-01", log.getEntityId());
        assertEquals("PENDING", log.getNewValue());
    }

    @Test
    void test11_Audit_MembershipLifecycle_Logged() {
        setSecurityContext(userDetailsA);

        Team team = new Team();
        team.setTeamId("TEAM-001");
        team.setStatus("ACTIVE");
        team.setCreatedBy(mockPlayerA);

        TeamPlayer existingInactive = new TeamPlayer();
        existingInactive.setTeamPlayerId("TP-001");
        existingInactive.setTeam(team);
        existingInactive.setPlayer(mockPlayerB);
        existingInactive.setStatus("INACTIVE");

        when(teamRepository.findById("TEAM-001")).thenReturn(Optional.of(team));
        when(playerRepository.findById("PLR-B")).thenReturn(Optional.of(mockPlayerB));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEAM-001", "PLR-B"))
                .thenReturn(Optional.of(existingInactive));
        when(teamPlayerRepository.save(any(TeamPlayer.class))).thenAnswer(i -> i.getArgument(0));

        TeamPlayerRequestDTO req = new TeamPlayerRequestDTO();
        req.setTeamId("TEAM-001");
        req.setPlayerId("PLR-B");

        // Reactivate
        teamPlayerService.addPlayerToTeam(req);

        // Remove
        when(teamPlayerRepository.findById("TP-001")).thenReturn(Optional.of(existingInactive));
        teamPlayerService.removePlayerFromTeam("TP-001");

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeast(2)).save(logCaptor.capture());

        List<AuditLog> memLogs = logCaptor.getAllValues().stream()
                .filter(l -> "TEAM_PLAYER".equals(l.getEntityType()))
                .toList();

        assertTrue(memLogs.stream().anyMatch(l -> "REACTIVATE".equals(l.getAction()) && "INACTIVE".equals(l.getOldValue()) && "ACTIVE".equals(l.getNewValue())));
        assertTrue(memLogs.stream().anyMatch(l -> "REMOVE".equals(l.getAction()) && "ACTIVE".equals(l.getOldValue()) && "INACTIVE".equals(l.getNewValue())));
    }

    @Test
    void test12_Audit_CoachingClassLifecycle_Logged() {
        setSecurityContext(userDetailsCoach);

        Facility fac = new Facility();
        fac.setFacilityId("FAC-001");
        fac.setStatus("ACTIVE");

        TurfSport ts = new TurfSport();
        ts.setTurfSportId("TS-01");
        ts.setStatus("ACTIVE");
        ts.setFacility(fac);

        mockCoach.setTurfSport(ts);

        CoachingClass cClass = new CoachingClass();
        cClass.setCoachingClassId("CLS-001");
        cClass.setName("Junior Football Camp");
        cClass.setCoach(mockCoach);
        cClass.setTurfSport(ts);
        cClass.setStatus("ACTIVE");

        when(coachRepository.findById("COACH-01")).thenReturn(Optional.of(mockCoach));
        when(turfSportRepository.findById("TS-01")).thenReturn(Optional.of(ts));
        when(coachingClassRepository.save(any(CoachingClass.class))).thenAnswer(i -> {
            CoachingClass c = i.getArgument(0);
            if (c.getCoachingClassId() == null) c.setCoachingClassId("CLS-001");
            return c;
        });
        when(coachingClassRepository.findById("CLS-001")).thenReturn(Optional.of(cClass));

        // Create
        CoachingClassRequestDTO createReq = new CoachingClassRequestDTO();
        createReq.setCoachId("COACH-01");
        createReq.setTurfSportId("TS-01");
        createReq.setName("Junior Football Camp");
        createReq.setClassType("GROUP");
        createReq.setRegistrationLimit(15);
        createReq.setFee(50.0);
        createReq.setStartDate(LocalDateTime.now().plusDays(5));
        createReq.setEndDate(LocalDateTime.now().plusDays(10));

        coachingClassService.createCoachingClass(createReq);

        // Deactivate
        coachingClassService.deactivateCoachingClass("CLS-001");

        // Activate
        coachingClassService.activateCoachingClass("CLS-001");

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeast(3)).save(logCaptor.capture());

        List<AuditLog> classLogs = logCaptor.getAllValues().stream()
                .filter(l -> "COACHING_CLASS".equals(l.getEntityType()))
                .toList();

        assertTrue(classLogs.stream().anyMatch(l -> "CREATE".equals(l.getAction()) && "ACTIVE".equals(l.getNewValue())));
        assertTrue(classLogs.stream().anyMatch(l -> "DEACTIVATE".equals(l.getAction()) && "ACTIVE".equals(l.getOldValue()) && "INACTIVE".equals(l.getNewValue())));
        assertTrue(classLogs.stream().anyMatch(l -> "ACTIVATE".equals(l.getAction()) && "INACTIVE".equals(l.getOldValue()) && "ACTIVE".equals(l.getNewValue())));
    }

    @Test
    void test13_Audit_CoachingRegistrationLifecycle_Logged() {
        setSecurityContext(userDetailsA);

        CoachingClass cClass = new CoachingClass();
        cClass.setCoachingClassId("CLS-001");
        cClass.setName("Pro Camp");
        cClass.setStatus("ACTIVE");
        cClass.setRegistrationLimit(10);

        Role rolePlayer = new Role();
        rolePlayer.setRoleId("ROLE_PLAYER_ID");
        rolePlayer.setRoleName("PLAYER");

        UserRole ur = new UserRole();
        ur.setUser(mockUserA);
        ur.setRole(rolePlayer);
        ur.setStatus(UserStatus.ACTIVE);

        when(coachingClassRepository.findByIdForUpdate("CLS-001")).thenReturn(Optional.of(cClass));
        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(rolePlayer));
        when(userRoleRepository.findByUserUserId("USR-A")).thenReturn(List.of(ur));
        when(coachingRegistrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId("CLS-001", "PLR-A"))
                .thenReturn(Optional.empty());
        when(coachingRegistrationRepository.countActiveByCoachingClassId("CLS-001")).thenReturn(2L);
        when(coachingRegistrationRepository.saveAndFlush(any(CoachingClassRegistration.class))).thenAnswer(i -> {
            CoachingClassRegistration r = i.getArgument(0);
            r.setCoachingClassRegistrationId("REG-001");
            return r;
        });

        CoachingClassRegistrationRequestDTO regReq = new CoachingClassRegistrationRequestDTO();
        regReq.setCoachingClassId("CLS-001");
        regReq.setPlayerId("PLR-A");

        coachingClassRegistrationService.createRegistration(regReq);

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeastOnce()).save(logCaptor.capture());

        AuditLog log = logCaptor.getAllValues().stream()
                .filter(l -> "COACHING_REGISTRATION".equals(l.getEntityType()) && "CREATE".equals(l.getAction()))
                .findFirst().orElseThrow();

        assertEquals("REG-001", log.getEntityId());
        assertEquals("ACTIVE", log.getNewValue());
    }

    @Test
    void test14_Audit_CoachDecision_Logged() {
        setSecurityContext(userDetailsCoach);

        Booking booking = new Booking();
        booking.setBookingId("BKG-010");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);

        NotificationRequest req = new NotificationRequest();
        req.setNotificationRequestId("REQ-COACH-01");
        req.setRequestType("COACH_REQUEST");
        req.setReceiver(mockCoachUser);
        req.setBooking(booking);
        req.setStatus("PENDING");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-COACH-01", "USR-COACH"))
                .thenReturn(Optional.of(req));
        when(bookingRepository.findByBookingIdForUpdate("BKG-010")).thenReturn(Optional.of(booking));
        when(coachRepository.findByUserUserId("USR-COACH")).thenReturn(Optional.of(mockCoach));
        when(notificationRequestRepository.save(any(NotificationRequest.class))).thenAnswer(i -> i.getArgument(0));

        notificationRequestServiceImpl.acceptCoachRequest("REQ-COACH-01", "USR-COACH");

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, atLeastOnce()).save(logCaptor.capture());

        AuditLog log = logCaptor.getAllValues().stream()
                .filter(l -> "COACH_REQUEST".equals(l.getEntityType()) && "ACCEPTED".equals(l.getAction()))
                .findFirst().orElseThrow();

        assertEquals("REQ-COACH-01", log.getEntityId());
        assertEquals("PENDING", log.getOldValue());
        assertEquals("ACCEPTED", log.getNewValue());
    }

    @Test
    void test15_Audit_NoAuditOnFailedOrRolledBackMutation() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-FAIL");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CANCELLED); // Already cancelled!

        CancellationRequestDTO req = new CancellationRequestDTO();
        req.setBookingId("BKG-FAIL");

        when(bookingRepository.findByBookingIdForUpdate("BKG-FAIL")).thenReturn(Optional.of(booking));

        // Attempting to cancel already-cancelled booking throws IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> cancellationServiceImpl.cancelBooking(req));

        // Verify zero audit logs created for failed mutation
        verify(auditLogRepository, never()).save(any());
    }

    // =========================================================================
    // P2-48: DUPLICATE-OPERATION SAFETY & RETRY IDEMPOTENCY
    // =========================================================================

    @Test
    void test16_Retry_BookingCancellation_Safe() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-011");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CANCELLED); // Already CANCELLED

        when(bookingRepository.findByBookingIdForUpdate("BKG-011")).thenReturn(Optional.of(booking));

        CancellationRequestDTO req = new CancellationRequestDTO();
        req.setBookingId("BKG-011");

        assertThrows(IllegalArgumentException.class, () -> cancellationServiceImpl.cancelBooking(req));
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        verify(cancellationRepository, never()).save(any());
    }

    @Test
    void test17_Retry_BookingCompletion_Safe() {
        setSecurityContext(userDetailsAdmin);

        Booking booking = new Booking();
        booking.setBookingId("BKG-012");
        booking.setStatus(BookingStatus.COMPLETED); // Already COMPLETED

        when(bookingRepository.findByBookingIdForUpdate("BKG-012")).thenReturn(Optional.of(booking));

        assertThrows(IllegalArgumentException.class, () -> bookingService.completeBooking("BKG-012"));
        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
    }

    @Test
    void test18_Retry_BookingNoShow_Safe() {
        setSecurityContext(userDetailsAdmin);

        Booking booking = new Booking();
        booking.setBookingId("BKG-013");
        booking.setStatus(BookingStatus.NO_SHOW); // Already NO_SHOW

        when(bookingRepository.findByBookingIdForUpdate("BKG-013")).thenReturn(Optional.of(booking));

        assertThrows(IllegalArgumentException.class, () -> bookingService.noShowBooking("BKG-013"));
        assertEquals(BookingStatus.NO_SHOW, booking.getStatus());
    }

    @Test
    void test19_Retry_BookingReschedule_Safe() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-014");
        booking.setPlayer(mockPlayerA);
        booking.setBookingDate(LocalDate.now().plusDays(2));
        booking.setStartTime(LocalTime.of(10, 0));
        booking.setStatus(BookingStatus.CANCELLED); // Cannot reschedule in CANCELLED status

        when(bookingRepository.findByBookingIdForUpdate("BKG-014")).thenReturn(Optional.of(booking));

        assertThrows(IllegalArgumentException.class, () -> bookingService.rescheduleBooking("BKG-014", "SLOT-X"));
    }

    @Test
    void test20_Retry_PaymentSuccess_Safe() {
        setSecurityContext(userDetailsA);

        Booking b20 = new Booking();
        b20.setPlayer(mockPlayerA);
        Payment payment = new Payment();
        payment.setPaymentId("PAY-015");
        payment.setBooking(b20);
        payment.setStatus(PaymentStatus.SUCCESS); // Already SUCCESS

        when(paymentRepository.findByPaymentIdForUpdate("PAY-015")).thenReturn(Optional.of(payment));

        assertThrows(IllegalArgumentException.class, () -> paymentService.markPaymentSuccess("PAY-015"));
        verify(auditLogRepository, never()).save(any());
        verify(notificationService, never()).createNotification(any());
    }

    @Test
    void test21_Retry_PaymentFailed_Safe() {
        setSecurityContext(userDetailsA);

        Booking b21 = new Booking();
        b21.setPlayer(mockPlayerA);
        Payment payment = new Payment();
        payment.setPaymentId("PAY-016");
        payment.setBooking(b21);
        payment.setStatus(PaymentStatus.FAILED); // Already FAILED

        when(paymentRepository.findByPaymentIdForUpdate("PAY-016")).thenReturn(Optional.of(payment));

        assertThrows(IllegalArgumentException.class, () -> paymentService.markPaymentFailed("PAY-016"));
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void test22_Retry_PaymentRefund_Safe() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setPlayer(mockPlayerA);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-017");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.REFUNDED); // Already REFUNDED
        payment.setAmount(100.0);
        payment.setRefundAmount(100.0);

        when(paymentRepository.findByPaymentIdForUpdate("PAY-017")).thenReturn(Optional.of(payment));

        assertThrows(IllegalArgumentException.class, () -> paymentService.refundPayment("PAY-017", 50.0));
    }

    @Test
    void test23_Retry_MockCheckoutSuccess_Idempotent() {
        setSecurityContext(userDetailsA);

        MockOrder order = new MockOrder();
        order.setOrderId("ORD-018");
        order.setBookingId("BKG-018");
        order.setPlayerId("PLR-A");
        order.setStatus("SUCCESS");
        order.setTransactionReference("TXN-12345");

        Booking booking = new Booking();
        booking.setBookingId("BKG-018");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-018");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setTransactionReference("TXN-12345");

        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));
        when(mockOrderRepository.findByOrderIdForUpdate("ORD-018")).thenReturn(Optional.of(order));
        when(paymentRepository.findByBookingBookingId("BKG-018")).thenReturn(List.of(payment));

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ORD-018");
        checkoutReq.setOutcome("SUCCESS");

        PaymentResponseDTO response = mockGatewayService.processCheckout(checkoutReq);

        assertNotNull(response);
        assertEquals("PAY-018", response.getPaymentId());
        // Idempotent: zero new audits or payments created
        verify(paymentRepository, never()).save(any());
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void test24_Retry_MockCheckoutContradictory_Rejected() {
        setSecurityContext(userDetailsA);

        MockOrder order = new MockOrder();
        order.setOrderId("ORD-019");
        order.setBookingId("BKG-019");
        order.setPlayerId("PLR-A");
        order.setStatus("SUCCESS"); // Already SUCCESS

        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));
        when(mockOrderRepository.findByOrderIdForUpdate("ORD-019")).thenReturn(Optional.of(order));

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ORD-019");
        checkoutReq.setOutcome("FAILED"); // Contradictory outcome!

        assertThrows(IllegalArgumentException.class, () -> mockGatewayService.processCheckout(checkoutReq));
    }

    @Test
    void test25_Retry_TeamInvitation_Rejected() {
        setSecurityContext(userDetailsA);

        Team team = new Team();
        team.setTeamId("TEAM-001");
        team.setStatus("ACTIVE");
        team.setCreatedBy(mockPlayerA);

        NotificationRequest existing = new NotificationRequest();
        existing.setRequestType("PLAYER_INVITATION");
        existing.setTeam(team);
        existing.setStatus("PENDING");

        when(userRepository.findById("USR-A")).thenReturn(Optional.of(mockUserA));
        when(userRepository.findById("USR-B")).thenReturn(Optional.of(mockUserB));
        when(playerRepository.findByUserUserId("USR-A")).thenReturn(Optional.of(mockPlayerA));
        when(playerRepository.findByUserUserId("USR-B")).thenReturn(Optional.of(mockPlayerB));
        when(teamRepository.findByTeamIdForUpdate("TEAM-001")).thenReturn(Optional.of(team));
        when(teamRepository.findById("TEAM-001")).thenReturn(Optional.of(team));
        when(notificationRequestRepository.findByReceiverUserIdAndStatus("USR-B", "PENDING"))
                .thenReturn(List.of(existing));

        NotificationRequestRequestDTO inviteReq = new NotificationRequestRequestDTO();
        inviteReq.setRequestType("PLAYER_INVITATION");
        inviteReq.setSenderUserId("USR-A");
        inviteReq.setReceiverUserId("USR-B");
        inviteReq.setTeamId("TEAM-001");

        assertThrows(IllegalArgumentException.class, () ->
                notificationRequestServiceImpl.createPlayerInvitation(inviteReq));
    }

    @Test
    void test26_Retry_InvitationDecision_Rejected() {
        setSecurityContext(userDetailsB);

        NotificationRequest req = new NotificationRequest();
        req.setNotificationRequestId("REQ-INV-02");
        req.setRequestType("PLAYER_INVITATION");
        req.setStatus("ACCEPTED"); // Already accepted

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-INV-02", "USR-B"))
                .thenReturn(Optional.of(req));

        assertThrows(IllegalArgumentException.class, () ->
                notificationRequestServiceImpl.acceptPlayerInvitation("REQ-INV-02", "USR-B"));

        assertThrows(IllegalArgumentException.class, () ->
                notificationRequestServiceImpl.rejectPlayerInvitation("REQ-INV-02", "USR-B"));
    }

    @Test
    void test27_Retry_TeamMembershipAdd_Rejected() {
        setSecurityContext(userDetailsA);

        Team team = new Team();
        team.setTeamId("TEAM-001");
        team.setCreatedBy(mockPlayerA);

        TeamPlayer activeMember = new TeamPlayer();
        activeMember.setStatus("ACTIVE"); // Already an ACTIVE member

        when(teamRepository.findById("TEAM-001")).thenReturn(Optional.of(team));
        when(playerRepository.findById("PLR-B")).thenReturn(Optional.of(mockPlayerB));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEAM-001", "PLR-B"))
                .thenReturn(Optional.of(activeMember));

        TeamPlayerRequestDTO req = new TeamPlayerRequestDTO();
        req.setTeamId("TEAM-001");
        req.setPlayerId("PLR-B");

        assertThrows(IllegalArgumentException.class, () -> teamPlayerService.addPlayerToTeam(req));
    }

    @Test
    void test28_Retry_TeamMembershipRemove_Rejected() {
        setSecurityContext(userDetailsA);

        Team team = new Team();
        team.setTeamId("TEAM-001");
        team.setCreatedBy(mockPlayerA);

        TeamPlayer inactiveMember = new TeamPlayer();
        inactiveMember.setStatus("INACTIVE"); // Already INACTIVE
        inactiveMember.setTeam(team);
        inactiveMember.setPlayer(mockPlayerB);

        when(teamPlayerRepository.findById("TP-002")).thenReturn(Optional.of(inactiveMember));

        assertThrows(IllegalArgumentException.class, () -> teamPlayerService.removePlayerFromTeam("TP-002"));
    }

    @Test
    void test29_Retry_CoachingRegistration_DuplicateRejected() {
        setSecurityContext(userDetailsA);

        CoachingClass cClass = new CoachingClass();
        cClass.setCoachingClassId("CLS-002");
        cClass.setStatus("ACTIVE");
        cClass.setRegistrationLimit(5);

        Role rolePlayer = new Role();
        rolePlayer.setRoleId("ROLE-PLR");
        rolePlayer.setRoleName("PLAYER");

        UserRole ur = new UserRole();
        ur.setUser(mockUserA);
        ur.setRole(rolePlayer);
        ur.setStatus(UserStatus.ACTIVE);

        CoachingClassRegistration existingActive = new CoachingClassRegistration();
        existingActive.setStatus("ACTIVE"); // Already registered

        when(coachingClassRepository.findByIdForUpdate("CLS-002")).thenReturn(Optional.of(cClass));
        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(rolePlayer));
        when(userRoleRepository.findByUserUserId("USR-A")).thenReturn(List.of(ur));
        when(coachingRegistrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId("CLS-002", "PLR-A"))
                .thenReturn(Optional.of(existingActive));

        CoachingClassRegistrationRequestDTO regReq = new CoachingClassRegistrationRequestDTO();
        regReq.setCoachingClassId("CLS-002");
        regReq.setPlayerId("PLR-A");

        assertThrows(IllegalArgumentException.class, () ->
                coachingClassRegistrationService.createRegistration(regReq));
    }

    @Test
    void test30_Retry_CoachingRegistrationDeactivation_Rejected() {
        setSecurityContext(userDetailsA);

        CoachingClassRegistration reg = new CoachingClassRegistration();
        reg.setPlayer(mockPlayerA);
        reg.setStatus("INACTIVE"); // Already INACTIVE

        when(coachingRegistrationRepository.findById("REG-002")).thenReturn(Optional.of(reg));

        assertThrows(IllegalArgumentException.class, () ->
                coachingClassRegistrationService.deactivateRegistration("REG-002"));
    }

    @Test
    void test31_Retry_CoachingClassLifecycle_Rejected() {
        setSecurityContext(userDetailsCoach);

        CoachingClass cClass = new CoachingClass();
        cClass.setCoach(mockCoach);
        cClass.setStatus("INACTIVE"); // Already INACTIVE

        when(coachingClassRepository.findById("CLS-003")).thenReturn(Optional.of(cClass));

        assertThrows(IllegalArgumentException.class, () ->
                coachingClassService.deactivateCoachingClass("CLS-003"));
    }

    @Test
    void test32_Retry_CoachDecision_Rejected() {
        setSecurityContext(userDetailsCoach);

        NotificationRequest req = new NotificationRequest();
        req.setNotificationRequestId("REQ-COACH-02");
        req.setRequestType("COACH_REQUEST");
        req.setReceiver(mockCoachUser);
        req.setStatus("ACCEPTED"); // Already ACCEPTED

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-COACH-02", "USR-COACH"))
                .thenReturn(Optional.of(req));

        assertThrows(IllegalArgumentException.class, () ->
                notificationRequestServiceImpl.acceptCoachRequest("REQ-COACH-02", "USR-COACH"));

        assertThrows(IllegalArgumentException.class, () ->
                notificationRequestServiceImpl.rejectCoachRequest("REQ-COACH-02", "USR-COACH"));
    }

    // =========================================================================
    // P2-49: INVALID-STATE & RELATIONSHIP VALIDATION
    // =========================================================================

    @Test
    void test33_InvalidState_MissingEntities_ThrowControlledExceptions() {
        setSecurityContext(userDetailsA);

        when(bookingRepository.findByBookingIdForUpdate("BKG-NONE")).thenReturn(Optional.empty());
        when(paymentRepository.findByPaymentIdForUpdate("PAY-NONE")).thenReturn(Optional.empty());
        when(mockOrderRepository.findByOrderIdForUpdate("ORD-NONE")).thenReturn(Optional.empty());
        when(teamRepository.findById("TEAM-NONE")).thenReturn(Optional.empty());
        when(coachingClassRepository.findById("CLS-NONE")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> bookingService.getBookingById("BKG-NONE"));
        assertThrows(IllegalArgumentException.class, () -> paymentService.getPaymentById("PAY-NONE"));
        assertThrows(IllegalArgumentException.class, () -> mockGatewayService.getOrderById("ORD-NONE"));
        assertThrows(IllegalArgumentException.class, () -> teamService.getTeamById("TEAM-NONE"));
        assertThrows(IllegalArgumentException.class, () -> coachingClassService.getCoachingClassById("CLS-NONE"));
    }

    @Test
    void test34_InvalidState_InactiveResource_Rejected() {
        setSecurityContext(userDetailsCoach);

        Facility inactiveFacility = new Facility();
        inactiveFacility.setFacilityId("FAC-INACTIVE");
        inactiveFacility.setStatus("INACTIVE"); // Inactive facility!

        TurfSport ts = new TurfSport();
        ts.setTurfSportId("TS-INACTIVE");
        ts.setStatus("ACTIVE");
        ts.setFacility(inactiveFacility);

        mockCoach.setTurfSport(ts);

        when(coachRepository.findById("COACH-01")).thenReturn(Optional.of(mockCoach));
        when(turfSportRepository.findById("TS-INACTIVE")).thenReturn(Optional.of(ts));

        CoachingClassRequestDTO req = new CoachingClassRequestDTO();
        req.setCoachId("COACH-01");
        req.setTurfSportId("TS-INACTIVE");
        req.setName("Summer Camp");
        req.setClassType("GROUP");
        req.setRegistrationLimit(10);
        req.setFee(50.0);
        req.setStartDate(LocalDateTime.now().plusDays(2));
        req.setEndDate(LocalDateTime.now().plusDays(5));

        assertThrows(IllegalArgumentException.class, () -> coachingClassService.createCoachingClass(req));
    }

    @Test
    void test35_InvalidState_CrossFacilityMismatch_Rejected() {
        setSecurityContext(userDetailsA);

        Facility fac1 = new Facility();
        fac1.setFacilityId("FAC-001");
        fac1.setStatus("ACTIVE");
        fac1.setAvailability(true);
        Facility fac2 = new Facility();
        fac2.setFacilityId("FAC-002"); // Different facility!
        fac2.setStatus("ACTIVE");
        fac2.setAvailability(true);

        PlayingArea pa1 = new PlayingArea();
        pa1.setPlayingAreaId("PA-1");
        pa1.setStatus("ACTIVE");
        pa1.setFacility(fac1);
        PlayingArea pa2 = new PlayingArea();
        pa2.setPlayingAreaId("PA-2");
        pa2.setStatus("ACTIVE");
        pa2.setFacility(fac2);

        Slot currentSlot = new Slot();
        currentSlot.setSlotId("SLOT-1");
        currentSlot.setPlayingArea(pa1);
        currentSlot.setSlotDate(LocalDate.now().plusDays(2));
        currentSlot.setStartTime(LocalTime.of(10, 0));

        Slot newSlot = new Slot();
        newSlot.setSlotId("SLOT-2");
        newSlot.setPlayingArea(pa2);
        newSlot.setSlotDate(LocalDate.now().plusDays(3));
        newSlot.setStartTime(LocalTime.of(12, 0));
        newSlot.setStatus("ACTIVE");

        Booking booking = new Booking();
        booking.setBookingId("BKG-020");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setSlot(currentSlot);
        booking.setBookingDate(currentSlot.getSlotDate());
        booking.setStartTime(currentSlot.getStartTime());

        when(bookingRepository.findByBookingIdForUpdate("BKG-020")).thenReturn(Optional.of(booking));
        when(slotRepository.findByIdForUpdate("SLOT-2")).thenReturn(Optional.of(newSlot));
        when(playingAreaRepository.findByIdForUpdate(any())).thenReturn(Optional.of(pa2));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                bookingService.rescheduleBooking("BKG-020", "SLOT-2"));

        assertTrue(ex.getMessage().contains("same facility"));
    }

    @Test
    void test36_InvalidState_CrossSportMismatch_Rejected() {
        setSecurityContext(userDetailsA);

        Facility fac = new Facility();
        fac.setFacilityId("FAC-001");
        fac.setStatus("ACTIVE");
        fac.setAvailability(true);

        Sport football = new Sport();
        football.setSportId("SPORT-FOOTBALL");
        Sport tennis = new Sport();
        tennis.setSportId("SPORT-TENNIS");

        TurfSport ts1 = new TurfSport();
        ts1.setSport(football);
        TurfSport ts2 = new TurfSport();
        ts2.setSport(tennis);

        PlayingArea pa1 = new PlayingArea();
        pa1.setPlayingAreaId("PA-1");
        pa1.setStatus("ACTIVE");
        pa1.setFacility(fac);
        pa1.setTurfSport(ts1);

        PlayingArea pa2 = new PlayingArea();
        pa2.setPlayingAreaId("PA-2");
        pa2.setStatus("ACTIVE");
        pa2.setFacility(fac);
        pa2.setTurfSport(ts2);

        Slot currentSlot = new Slot();
        currentSlot.setSlotId("SLOT-1");
        currentSlot.setPlayingArea(pa1);
        currentSlot.setSlotDate(LocalDate.now().plusDays(2));
        currentSlot.setStartTime(LocalTime.of(10, 0));

        Slot newSlot = new Slot();
        newSlot.setSlotId("SLOT-2");
        newSlot.setPlayingArea(pa2);
        newSlot.setSlotDate(LocalDate.now().plusDays(3));
        newSlot.setStartTime(LocalTime.of(12, 0));
        newSlot.setStatus("ACTIVE");

        Booking booking = new Booking();
        booking.setBookingId("BKG-021");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setSlot(currentSlot);
        booking.setBookingDate(currentSlot.getSlotDate());
        booking.setStartTime(currentSlot.getStartTime());

        when(bookingRepository.findByBookingIdForUpdate("BKG-021")).thenReturn(Optional.of(booking));
        when(slotRepository.findByIdForUpdate("SLOT-2")).thenReturn(Optional.of(newSlot));
        when(playingAreaRepository.findByIdForUpdate(any())).thenReturn(Optional.of(pa2));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                bookingService.rescheduleBooking("BKG-021", "SLOT-2"));

        assertTrue(ex.getMessage().contains("same sport"));
    }

    @Test
    void test37_InvalidState_InvalidLifecycleTransitions_Rejected() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setPlayer(mockPlayerA);

        Payment initiatedPayment = new Payment();
        initiatedPayment.setPaymentId("PAY-INIT");
        initiatedPayment.setBooking(booking);
        initiatedPayment.setStatus(PaymentStatus.INITIATED); // INITIATED cannot be refunded

        when(paymentRepository.findByPaymentIdForUpdate("PAY-INIT")).thenReturn(Optional.of(initiatedPayment));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                paymentService.refundPayment("PAY-INIT", 50.0));

        assertTrue(ex.getMessage().contains("Only SUCCESS or PARTIALLY_REFUNDED"));
    }

    // =========================================================================
    // P2-50: ERROR CONSISTENCY & GLOBAL EXCEPTION HANDLING
    // =========================================================================

    @Test
    void test38_ErrorConsistency_ResourceNotFound_Returns404() {
        ResourceNotFoundException ex = new ResourceNotFoundException("Facility not found with ID: FAC-999");
        ResponseEntity<Map<String, Object>> response = globalExceptionHandler.handleResourceNotFound(ex);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().get("status"));
        assertEquals("Not Found", response.getBody().get("error"));
        assertEquals("Facility not found with ID: FAC-999", response.getBody().get("message"));
        assertNotNull(response.getBody().get("timestamp"));
    }

    @Test
    void test39_ErrorConsistency_BadRequestAndIllegalArgument_Returns400() {
        IllegalArgumentException ex1 = new IllegalArgumentException("Slot start time must precede end time");
        ResponseEntity<Map<String, Object>> response1 = globalExceptionHandler.handleIllegalArgument(ex1);

        assertEquals(HttpStatus.BAD_REQUEST, response1.getStatusCode());
        assertEquals(400, response1.getBody().get("status"));
        assertEquals("Bad Request", response1.getBody().get("error"));
        assertEquals("Slot start time must precede end time", response1.getBody().get("message"));

        BadRequestException ex2 = new BadRequestException("Invalid payment amount");
        ResponseEntity<Map<String, Object>> response2 = globalExceptionHandler.handleBadRequest(ex2);

        assertEquals(HttpStatus.BAD_REQUEST, response2.getStatusCode());
        assertEquals(400, response2.getBody().get("status"));
        assertEquals("Bad Request", response2.getBody().get("error"));
        assertEquals("Invalid payment amount", response2.getBody().get("message"));
    }

    @Test
    void test40_ErrorConsistency_AccessDenied_Returns403() {
        AccessDeniedException ex = new AccessDeniedException("Only the primary booking owner can modify this booking.");
        ResponseEntity<Map<String, Object>> response = globalExceptionHandler.handleAccessDenied(ex);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals(403, response.getBody().get("status"));
        assertEquals("Forbidden", response.getBody().get("error"));
        assertEquals("Only the primary booking owner can modify this booking.", response.getBody().get("message"));
    }

    @Test
    void test41_ErrorConsistency_IllegalStateAndDataIntegrity_Returns409_NoSqlLeak() {
        IllegalStateException ex1 = new IllegalStateException("Slot is already booked for another confirmed match");
        ResponseEntity<Map<String, Object>> response1 = globalExceptionHandler.handleIllegalState(ex1);

        assertEquals(HttpStatus.CONFLICT, response1.getStatusCode());
        assertEquals(409, response1.getBody().get("status"));
        assertEquals("Conflict", response1.getBody().get("error"));
        assertEquals("Slot is already booked for another confirmed match", response1.getBody().get("message"));

        // DataIntegrityViolationException must NOT leak SQL statement or internal DB stack
        DataIntegrityViolationException ex2 = new DataIntegrityViolationException(
                "ORA-00001: unique constraint (TURF.UK_TEAM_PLAYER) violated. INSERT INTO team_players...");
        ResponseEntity<Map<String, Object>> response2 = globalExceptionHandler.handleDataIntegrityViolation(ex2);

        assertEquals(HttpStatus.CONFLICT, response2.getStatusCode());
        assertEquals(409, response2.getBody().get("status"));
        assertEquals("Conflict", response2.getBody().get("error"));
        assertFalse(response2.getBody().get("message").toString().contains("ORA-"));
        assertFalse(response2.getBody().get("message").toString().contains("INSERT INTO"));
        assertEquals("Database constraint violation or duplicate record", response2.getBody().get("message"));
    }

    @Test
    void test42_ErrorConsistency_MethodArgumentNotValid_Returns400WithErrors() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("bookingRequestDTO", "numberOfPlayers", "must be greater than 0");

        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));

        ResponseEntity<Map<String, Object>> response = globalExceptionHandler.handleValidationExceptions(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().get("status"));
        assertEquals("Validation Failed", response.getBody().get("error"));
        assertNotNull(response.getBody().get("errors"));

        @SuppressWarnings("unchecked")
        Map<String, String> errors = (Map<String, String>) response.getBody().get("errors");
        assertEquals("must be greater than 0", errors.get("numberOfPlayers"));
    }
}
