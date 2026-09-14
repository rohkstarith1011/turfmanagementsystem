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
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.BookingRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CancellationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CoachingClassRegistrationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.MockCheckoutRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.BookingResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.CancellationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.CoachingClassRegistrationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.NotificationRequestResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.NotificationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.PaymentResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Cancellation;
import com.crimsonlogic.turfmanagementsystem.entity.CancellationPolicy;
import com.crimsonlogic.turfmanagementsystem.entity.Coach;
import com.crimsonlogic.turfmanagementsystem.entity.CoachingClass;
import com.crimsonlogic.turfmanagementsystem.entity.CoachingClassRegistration;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.MockOrder;
import com.crimsonlogic.turfmanagementsystem.entity.Notification;
import com.crimsonlogic.turfmanagementsystem.entity.NotificationRequest;
import com.crimsonlogic.turfmanagementsystem.entity.Payment;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.Sport;
import com.crimsonlogic.turfmanagementsystem.entity.Team;
import com.crimsonlogic.turfmanagementsystem.entity.TurfSport;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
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
import com.crimsonlogic.turfmanagementsystem.repository.TeamPlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TeamRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfSportRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRoleRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ICancellationService;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationRequestService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class Subphase2HCorrectiveTest {

    // Notification Service & Dependencies
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private UserRepository userRepository;

    private NotificationServiceImpl notificationService;

    // Payment Service & Dependencies
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private INotificationRequestService notificationRequestService;
    @Mock
    private ICancellationService cancellationService;
    @Mock
    private AuditLogRepository auditLogRepository;

    private PaymentServiceImpl paymentService;

    // Booking Service & Dependencies
    @Mock
    private PlayerRepository playerRepository;
    @Mock
    private SlotRepository slotRepository;
    @Mock
    private UserRoleRepository userRoleRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private SlotBlockRepository slotBlockRepository;
    @Mock
    private PlayingAreaRepository playingAreaRepository;
    @Mock
    private BookingPlayerRepository bookingPlayerRepository;

    private BookingServiceImpl bookingService;

    // Cancellation Service & Dependencies
    @Mock
    private CancellationRepository cancellationRepository;
    @Mock
    private CancellationPolicyRepository cancellationPolicyRepository;

    private CancellationServiceImpl cancellationServiceImpl;

    // Notification Request Service & Dependencies
    @Mock
    private NotificationRequestRepository notificationRequestRepository;
    @Mock
    private TeamPlayerRepository teamPlayerRepository;
    @Mock
    private TeamRepository teamRepository;
    @Mock
    private CoachRepository coachRepository;

    private NotificationRequestServiceImpl notificationRequestServiceImpl;

    // Coaching Registration Service & Dependencies
    @Mock
    private CoachingClassRepository coachingClassRepository;
    @Mock
    private CoachingClassRegistrationRepository coachingRegistrationRepository;
    @Mock
    private TurfSportRepository turfSportRepository;

    private CoachingClassRegistrationServiceImpl coachingClassRegistrationService;

    // Mock Gateway Service
    @Mock
    private MockOrderRepository mockOrderRepository;
    private MockGatewayServiceImpl mockGatewayService;

    // Shared mock users and details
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

    @BeforeEach
    void setUp() {
        notificationService = new NotificationServiceImpl(notificationRepository, userRepository);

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

        coachingClassRegistrationService = new CoachingClassRegistrationServiceImpl(
                coachingRegistrationRepository,
                coachingClassRepository,
                playerRepository,
                userRoleRepository,
                roleRepository,
                auditLogRepository,
                notificationService);

        mockGatewayService = new MockGatewayServiceImpl(
                mockOrderRepository,
                bookingRepository,
                paymentService,
                paymentRepository,
                playerRepository,
                auditLogRepository);

        // Setup User A (Player)
        mockUserA = new User();
        mockUserA.setUserId("USR-PLAYER-A");
        mockUserA.setName("Alice Player");
        mockUserA.setEmail("alice@test.com");
        mockUserA.setStatus(UserStatus.ACTIVE);

        Role rolePlayer = new Role();
        rolePlayer.setRoleId("ROLE_PLAYER_ID");
        rolePlayer.setRoleName("PLAYER");

        UserRole userRoleA = new UserRole();
        userRoleA.setUser(mockUserA);
        userRoleA.setRole(rolePlayer);
        userRoleA.setStatus(UserStatus.ACTIVE);

        userDetailsA = new CustomUserDetails(mockUserA, List.of(userRoleA));

        // Setup User B (Player)
        mockUserB = new User();
        mockUserB.setUserId("USR-PLAYER-B");
        mockUserB.setName("Bob Player");
        mockUserB.setEmail("bob@test.com");
        mockUserB.setStatus(UserStatus.ACTIVE);

        UserRole userRoleB = new UserRole();
        userRoleB.setUser(mockUserB);
        userRoleB.setRole(rolePlayer);
        userRoleB.setStatus(UserStatus.ACTIVE);

        userDetailsB = new CustomUserDetails(mockUserB, List.of(userRoleB));

        // Setup Admin User
        mockAdminUser = new User();
        mockAdminUser.setUserId("USR-ADMIN");
        mockAdminUser.setName("Admin User");
        mockAdminUser.setEmail("admin@test.com");
        mockAdminUser.setStatus(UserStatus.ACTIVE);

        Role roleAdmin = new Role();
        roleAdmin.setRoleId("ROLE_ADMIN_ID");
        roleAdmin.setRoleName("ADMIN");

        UserRole userRoleAdmin = new UserRole();
        userRoleAdmin.setUser(mockAdminUser);
        userRoleAdmin.setRole(roleAdmin);
        userRoleAdmin.setStatus(UserStatus.ACTIVE);

        userDetailsAdmin = new CustomUserDetails(mockAdminUser, List.of(userRoleAdmin));

        // Setup Coach User
        mockCoachUser = new User();
        mockCoachUser.setUserId("USR-COACH");
        mockCoachUser.setName("Charlie Coach");
        mockCoachUser.setEmail("coach@test.com");
        mockCoachUser.setStatus(UserStatus.ACTIVE);

        Role roleCoach = new Role();
        roleCoach.setRoleId("ROLE_COACH_ID");
        roleCoach.setRoleName("COACH");

        UserRole userRoleCoach = new UserRole();
        userRoleCoach.setUser(mockCoachUser);
        userRoleCoach.setRole(roleCoach);
        userRoleCoach.setStatus(UserStatus.ACTIVE);

        userDetailsCoach = new CustomUserDetails(mockCoachUser, List.of(userRoleCoach));

        // Players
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
    // P2-43: EVENT GENERATION & AUTHORITATIVE EMISSION
    // =========================================================================

    @Test
    void test1_BookingConfirmationNotification_GeneratedOnPaymentSuccess() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-001");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.PENDING);
        booking.setNeedCoach(false);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-001");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.INITIATED);
        payment.setAmount(100.0);

        when(paymentRepository.findByPaymentIdForUpdate("PAY-001")).thenReturn(Optional.of(payment));
        when(bookingRepository.findByBookingIdForUpdate("BKG-001")).thenReturn(Optional.of(booking));
        when(paymentRepository.findByBookingBookingId("BKG-001")).thenReturn(List.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        when(userRepository.findById("USR-PLAYER-A")).thenReturn(Optional.of(mockUserA));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> {
            Notification n = i.getArgument(0);
            n.setNotificationId("NOT-001");
            return n;
        });

        PaymentResponseDTO response = paymentService.markPaymentSuccess("PAY-001");

        assertNotNull(response);
        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());

        // Verify both PAYMENT_SUCCESS and BOOKING_CONFIRMED were emitted to user A
        verify(notificationRepository, atLeastOnce()).save(argThat(n ->
                n.getUser().getUserId().equals("USR-PLAYER-A") &&
                "BOOKING_CONFIRMED".equals(n.getType()) &&
                n.getTitle().equals("Booking Confirmed")));

        verify(notificationRepository, atLeastOnce()).save(argThat(n ->
                n.getUser().getUserId().equals("USR-PLAYER-A") &&
                "PAYMENT_SUCCESS".equals(n.getType()) &&
                n.getTitle().equals("Payment Success")));
    }

    @Test
    void test2_BookingCancelledNotification_GeneratedOnCancellation() {
        setSecurityContext(userDetailsA);

        Facility facility = new Facility();
        facility.setFacilityId("FAC-001");

        PlayingArea pa = new PlayingArea();
        pa.setFacility(facility);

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
        policy.setPartialRefundHours(12);
        policy.setPartialRefundPercentage(50.0);
        policy.setLimitedRefundHours(6);
        policy.setLimitedRefundPercentage(25.0);
        policy.setMinimumRefundPercentage(0.0);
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
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));
        when(slotRepository.save(any(Slot.class))).thenAnswer(i -> i.getArgument(0));

        when(userRepository.findById("USR-PLAYER-A")).thenReturn(Optional.of(mockUserA));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        CancellationResponseDTO response = cancellationServiceImpl.cancelBooking(req);

        assertNotNull(response);
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());

        // Verify BOOKING_CANCELLED notification emitted to player A
        verify(notificationRepository, times(1)).save(argThat(n ->
                n.getUser().getUserId().equals("USR-PLAYER-A") &&
                "BOOKING_CANCELLED".equals(n.getType()) &&
                n.getTitle().equals("Booking Cancelled")));
    }

    @Test
    void test3_BookingRescheduledNotification_GeneratedOnReschedule() {
        setSecurityContext(userDetailsA);

        Facility facility = new Facility();
        facility.setFacilityId("FAC-001");
        facility.setStatus("ACTIVE");
        facility.setAvailability(true);
        facility.setCapacity(10);

        PlayingArea pa = new PlayingArea();
        pa.setPlayingAreaId("PA-001");
        pa.setFacility(facility);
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
        booking.setBookingId("BKG-001");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setSlot(oldSlot);
        booking.setBookingDate(oldSlot.getSlotDate());
        booking.setStartTime(oldSlot.getStartTime());
        booking.setEndTime(oldSlot.getEndTime());
        booking.setNumberOfPlayers(4);

        when(bookingRepository.findByBookingIdForUpdate("BKG-001")).thenReturn(Optional.of(booking));
        when(slotRepository.findByIdForUpdate("SLOT-NEW")).thenReturn(Optional.of(newSlot));
        when(playingAreaRepository.findByIdForUpdate("PA-001")).thenReturn(Optional.of(pa));
        when(slotRepository.save(any(Slot.class))).thenAnswer(i -> i.getArgument(0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        when(userRepository.findById("USR-PLAYER-A")).thenReturn(Optional.of(mockUserA));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        BookingResponseDTO response = bookingService.rescheduleBooking("BKG-001", "SLOT-NEW");

        assertNotNull(response);
        assertEquals(BookingStatus.RESCHEDULED, booking.getStatus());

        // Verify BOOKING_RESCHEDULED notification emitted to player A
        verify(notificationRepository, times(1)).save(argThat(n ->
                n.getUser().getUserId().equals("USR-PLAYER-A") &&
                "BOOKING_RESCHEDULED".equals(n.getType()) &&
                n.getTitle().equals("Booking Rescheduled")));
    }

    @Test
    void test4_PaymentFailedNotification_GeneratedOnPaymentFailure() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-001");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.PENDING);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-FAIL-01");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.INITIATED);

        when(paymentRepository.findByPaymentIdForUpdate("PAY-FAIL-01")).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        when(userRepository.findById("USR-PLAYER-A")).thenReturn(Optional.of(mockUserA));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        PaymentResponseDTO response = paymentService.markPaymentFailed("PAY-FAIL-01");

        assertNotNull(response);
        assertEquals(PaymentStatus.FAILED, response.getStatus());

        // Verify PAYMENT_FAILED notification emitted to player A
        verify(notificationRepository, times(1)).save(argThat(n ->
                n.getUser().getUserId().equals("USR-PLAYER-A") &&
                "PAYMENT_FAILED".equals(n.getType()) &&
                n.getTitle().equals("Payment Failed")));
    }

    // =========================================================================
    // P2-46: TEAM INVITATION & COACHING NOTIFICATIONS
    // =========================================================================

    @Test
    void test5_TeamInvitationNotification_GeneratedOnInvite() {
        setSecurityContext(userDetailsA); // Captain

        Team team = new Team();
        team.setTeamId("TEAM-001");
        team.setName("Thunderbolts");
        team.setStatus("ACTIVE");
        team.setCreatedBy(mockPlayerA);

        NotificationRequestRequestDTO reqDTO = new NotificationRequestRequestDTO();
        reqDTO.setSenderUserId("USR-PLAYER-A");
        reqDTO.setReceiverUserId("USR-PLAYER-B");
        reqDTO.setTeamId("TEAM-001");
        reqDTO.setRequestType("PLAYER_INVITATION");
        reqDTO.setMessage("Join our team!");

        when(userRepository.findById("USR-PLAYER-A")).thenReturn(Optional.of(mockUserA));
        when(userRepository.findById("USR-PLAYER-B")).thenReturn(Optional.of(mockUserB));
        when(teamRepository.findById("TEAM-001")).thenReturn(Optional.of(team));
        when(playerRepository.findByUserUserId("USR-PLAYER-A")).thenReturn(Optional.of(mockPlayerA));
        when(playerRepository.findByUserUserId("USR-PLAYER-B")).thenReturn(Optional.of(mockPlayerB));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEAM-001", "PLR-B")).thenReturn(Optional.empty());
        when(notificationRequestRepository.findByReceiverUserIdAndStatus("USR-PLAYER-B", "PENDING")).thenReturn(Collections.emptyList());
        when(notificationRequestRepository.saveAndFlush(any(NotificationRequest.class))).thenAnswer(i -> i.getArgument(0));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        NotificationRequestResponseDTO response = notificationRequestServiceImpl.createPlayerInvitation(reqDTO);

        assertNotNull(response);
        assertEquals("PENDING", response.getStatus());

        // Recipient must be invited player (User B)
        verify(notificationRepository, times(1)).save(argThat(n ->
                n.getUser().getUserId().equals("USR-PLAYER-B") &&
                "PLAYER_INVITATION".equals(n.getType()) &&
                n.getTitle().equals("Team Invitation")));
    }

    @Test
    void test6_InvitationAcceptedNotification_GeneratedToTeamCaptain() {
        setSecurityContext(userDetailsB); // Invited player accepting

        Team team = new Team();
        team.setTeamId("TEAM-001");
        team.setName("Thunderbolts");
        team.setStatus("ACTIVE");
        team.setCreatedBy(mockPlayerA);

        NotificationRequest req = new NotificationRequest();
        req.setNotificationRequestId("REQ-INV-01");
        req.setRequestType("PLAYER_INVITATION");
        req.setSender(mockUserA);
        req.setReceiver(mockUserB);
        req.setTeam(team);
        req.setStatus("PENDING");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-INV-01", "USR-PLAYER-B"))
                .thenReturn(Optional.of(req));
        when(playerRepository.findByUserUserId("USR-PLAYER-B")).thenReturn(Optional.of(mockPlayerB));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEAM-001", "PLR-B")).thenReturn(Optional.empty());
        when(teamPlayerRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(notificationRequestRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        NotificationRequestResponseDTO response = notificationRequestServiceImpl.acceptPlayerInvitation("REQ-INV-01", "USR-PLAYER-B");

        assertNotNull(response);
        assertEquals("ACCEPTED", response.getStatus());

        // Recipient must be team captain (mockPlayerA -> User A)
        verify(notificationRepository, times(1)).save(argThat(n ->
                n.getUser().getUserId().equals("USR-PLAYER-A") &&
                "PLAYER_INVITATION_ACCEPTED".equals(n.getType()) &&
                n.getTitle().equals("Player Joined Team")));
    }

    @Test
    void test7_InvitationRejectedNotification_GeneratedToTeamCaptain() {
        setSecurityContext(userDetailsB); // Invited player rejecting

        Team team = new Team();
        team.setTeamId("TEAM-001");
        team.setName("Thunderbolts");
        team.setStatus("ACTIVE");
        team.setCreatedBy(mockPlayerA);

        NotificationRequest req = new NotificationRequest();
        req.setNotificationRequestId("REQ-INV-02");
        req.setRequestType("PLAYER_INVITATION");
        req.setSender(mockUserA);
        req.setReceiver(mockUserB);
        req.setTeam(team);
        req.setStatus("PENDING");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-INV-02", "USR-PLAYER-B"))
                .thenReturn(Optional.of(req));
        when(notificationRequestRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        NotificationRequestResponseDTO response = notificationRequestServiceImpl.rejectPlayerInvitation("REQ-INV-02", "USR-PLAYER-B");

        assertNotNull(response);
        assertEquals("REJECTED", response.getStatus());

        // Recipient must be team captain (mockPlayerA -> User A)
        verify(notificationRepository, times(1)).save(argThat(n ->
                n.getUser().getUserId().equals("USR-PLAYER-A") &&
                "PLAYER_INVITATION_REJECTED".equals(n.getType()) &&
                n.getTitle().equals("Team Invitation Rejected")));
    }

    @Test
    void test8_CoachingRegistrationNotification_GeneratedToPlayer() {
        setSecurityContext(userDetailsA);

        CoachingClass cc = new CoachingClass();
        cc.setCoachingClassId("CLASS-001");
        cc.setName("Football Camp");
        cc.setStatus("ACTIVE");
        cc.setRegistrationLimit(20);

        CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
        req.setCoachingClassId("CLASS-001");
        req.setPlayerId("PLR-A");

        Role playerRole = new Role();
        playerRole.setRoleId("ROLE_PLAYER_ID");
        playerRole.setRoleName("PLAYER");
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));

        UserRole userRoleA = new UserRole();
        userRoleA.setUser(mockUserA);
        userRoleA.setRole(playerRole);
        userRoleA.setStatus(UserStatus.ACTIVE);
        when(userRoleRepository.findByUserUserId("USR-PLAYER-A")).thenReturn(List.of(userRoleA));

        when(coachingClassRepository.findByIdForUpdate("CLASS-001")).thenReturn(Optional.of(cc));
        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));
        when(coachingRegistrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId("CLASS-001", "PLR-A"))
                .thenReturn(Optional.empty());
        when(coachingRegistrationRepository.countActiveByCoachingClassId("CLASS-001")).thenReturn(5L);
        when(coachingRegistrationRepository.saveAndFlush(any(CoachingClassRegistration.class))).thenAnswer(i -> {
            CoachingClassRegistration r = i.getArgument(0);
            r.setCoachingClassRegistrationId("REG-001");
            return r;
        });

        when(userRepository.findById("USR-PLAYER-A")).thenReturn(Optional.of(mockUserA));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        CoachingClassRegistrationResponseDTO response = coachingClassRegistrationService.createRegistration(req);

        assertNotNull(response);
        assertEquals("ACTIVE", response.getStatus());

        // Recipient must be registered player (User A)
        verify(notificationRepository, times(1)).save(argThat(n ->
                n.getUser().getUserId().equals("USR-PLAYER-A") &&
                "COACHING_REGISTRATION".equals(n.getType()) &&
                n.getTitle().equals("Coaching Class Registration")));
    }

    @Test
    void test9_CoachAcceptNotification_GeneratedToPlayer() {
        setSecurityContext(userDetailsCoach);

        Coach coach = new Coach();
        coach.setCoachId("COACH-001");
        coach.setUser(mockCoachUser);
        coach.setName("Charlie Coach");
        coach.setStatus(UserStatus.ACTIVE);

        Booking booking = new Booking();
        booking.setBookingId("BKG-001");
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
        when(coachRepository.findByUserUserId("USR-COACH")).thenReturn(Optional.of(coach));
        when(bookingRepository.findByBookingIdForUpdate("BKG-001")).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));
        when(notificationRequestRepository.save(any(NotificationRequest.class))).thenAnswer(i -> i.getArgument(0));
        when(notificationRequestRepository.findByBookingBookingIdAndStatus("BKG-001", "PENDING")).thenReturn(Collections.emptyList());
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        NotificationRequestResponseDTO response = notificationRequestServiceImpl.acceptCoachRequest("REQ-COACH-01", "USR-COACH");

        assertNotNull(response);
        assertEquals("ACCEPTED", response.getStatus());

        // Recipient must be booking player (User A)
        verify(notificationRepository, times(1)).save(argThat(n ->
                n.getUser().getUserId().equals("USR-PLAYER-A") &&
                "COACH_ASSIGNED".equals(n.getType()) &&
                n.getTitle().equals("Coach Assigned")));
    }

    @Test
    void test10_CoachRejectNotification_GeneratedToPlayer() {
        setSecurityContext(userDetailsCoach);

        Booking booking = new Booking();
        booking.setBookingId("BKG-001");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);

        NotificationRequest req = new NotificationRequest();
        req.setNotificationRequestId("REQ-COACH-02");
        req.setRequestType("COACH_REQUEST");
        req.setReceiver(mockCoachUser);
        req.setBooking(booking);
        req.setStatus("PENDING");

        // Another coach request remains pending
        NotificationRequest pendingOther = new NotificationRequest();
        pendingOther.setStatus("PENDING");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-COACH-02", "USR-COACH"))
                .thenReturn(Optional.of(req));
        when(bookingRepository.findByBookingIdForUpdate("BKG-001")).thenReturn(Optional.of(booking));
        when(notificationRequestRepository.save(any(NotificationRequest.class))).thenAnswer(i -> i.getArgument(0));
        when(notificationRequestRepository.findByBookingBookingIdAndStatus("BKG-001", "PENDING"))
                .thenReturn(List.of(pendingOther));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        NotificationRequestResponseDTO response = notificationRequestServiceImpl.rejectCoachRequest("REQ-COACH-02", "USR-COACH");

        assertNotNull(response);
        assertEquals("REJECTED", response.getStatus());

        // Recipient must be booking player (User A)
        verify(notificationRepository, times(1)).save(argThat(n ->
                n.getUser().getUserId().equals("USR-PLAYER-A") &&
                "COACH_REQUEST_REJECTED".equals(n.getType()) &&
                n.getTitle().equals("Coach Request Rejected")));
    }

    // =========================================================================
    // P2-44: NOTIFICATION CONSISTENCY & DUPLICATE PROTECTION
    // =========================================================================

    @Test
    void test11_RepeatedPaymentSuccess_Rejected_NoDuplicateNotification() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-001");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-001");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.SUCCESS); // Already SUCCESS

        when(paymentRepository.findByPaymentIdForUpdate("PAY-001")).thenReturn(Optional.of(payment));

        // Repeated attempt must throw IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> paymentService.markPaymentSuccess("PAY-001"));

        // No new notifications saved
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void test12_RepeatedPaymentFailed_Rejected_NoDuplicateNotification() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-001");
        booking.setPlayer(mockPlayerA);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-002");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.FAILED); // Already FAILED

        when(paymentRepository.findByPaymentIdForUpdate("PAY-002")).thenReturn(Optional.of(payment));

        assertThrows(IllegalArgumentException.class, () -> paymentService.markPaymentFailed("PAY-002"));

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void test13_RepeatedMockGatewayCheckout_Idempotent_NoDuplicateNotification() {
        setSecurityContext(userDetailsA);

        MockOrder order = new MockOrder();
        order.setOrderId("ORD-001");
        order.setBookingId("BKG-001");
        order.setPlayerId("PLR-A");
        order.setStatus("SUCCESS");
        order.setTransactionReference("TXN-123");

        Booking booking = new Booking();
        booking.setBookingId("BKG-001");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-001");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setTransactionReference("TXN-123");

        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));
        when(mockOrderRepository.findByOrderIdForUpdate("ORD-001")).thenReturn(Optional.of(order));
        when(paymentRepository.findByBookingBookingId("BKG-001")).thenReturn(List.of(payment));

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("ORD-001");
        checkoutReq.setOutcome("SUCCESS");

        PaymentResponseDTO response = mockGatewayService.processCheckout(checkoutReq);

        assertNotNull(response);
        assertEquals("PAY-001", response.getPaymentId());

        // Verified: existing payment returned idempotently, no new notification sent
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void test14_RepeatedInvitationDecision_Rejected_NoDuplicateNotification() {
        setSecurityContext(userDetailsB);

        NotificationRequest req = new NotificationRequest();
        req.setNotificationRequestId("REQ-INV-01");
        req.setRequestType("PLAYER_INVITATION");
        req.setStatus("ACCEPTED"); // Already finalized

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-INV-01", "USR-PLAYER-B"))
                .thenReturn(Optional.of(req));

        assertThrows(IllegalArgumentException.class, () ->
                notificationRequestServiceImpl.acceptPlayerInvitation("REQ-INV-01", "USR-PLAYER-B"));

        assertThrows(IllegalArgumentException.class, () ->
                notificationRequestServiceImpl.rejectPlayerInvitation("REQ-INV-01", "USR-PLAYER-B"));

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void test15_NoCoachUnavailable_Immediate_DoesNotEmitFalseBookingConfirmedOrPaymentSuccess() {
        setSecurityContext(userDetailsA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-COACH-01");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.PENDING);
        booking.setNeedCoach(true);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-COACH-01");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.INITIATED);
        payment.setAmount(150.0);

        when(paymentRepository.findByPaymentIdForUpdate("PAY-COACH-01")).thenReturn(Optional.of(payment));
        when(bookingRepository.findByBookingIdForUpdate("BKG-COACH-01")).thenReturn(Optional.of(booking));
        when(paymentRepository.findByBookingBookingId("BKG-COACH-01")).thenReturn(List.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        // 0 eligible coaches available!
        when(notificationRequestService.createCoachRequestsForBooking("BKG-COACH-01"))
                .thenReturn(Collections.emptyList());

        when(userRepository.findById("USR-PLAYER-A")).thenReturn(Optional.of(mockUserA));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        PaymentResponseDTO response = paymentService.markPaymentSuccess("PAY-COACH-01");

        assertNotNull(response);
        verify(cancellationService, times(1)).cancelBooking(argThat(c ->
                "BKG-COACH-01".equals(c.getBookingId()) && "Coach Unavailable".equals(c.getReason())));

        // Verified: BOOKING_CONFIRMED and PAYMENT_SUCCESS were NOT emitted!
        verify(notificationRepository, never()).save(argThat(n ->
                "BOOKING_CONFIRMED".equals(n.getType()) || "PAYMENT_SUCCESS".equals(n.getType())));

        // Only COACH_UNAVAILABLE notification emitted
        verify(notificationRepository, times(1)).save(argThat(n ->
                "COACH_UNAVAILABLE".equals(n.getType())));
    }

    @Test
    void test16_NoCoachUnavailable_AllCoachesReject_PurgesFalseNotifications() {
        setSecurityContext(userDetailsCoach);

        Facility fac = new Facility();
        fac.setFacilityId("FAC-001");

        PlayingArea pa = new PlayingArea();
        pa.setFacility(fac);

        Slot slot = new Slot();
        slot.setSlotId("SLOT-001");
        slot.setPlayingArea(pa);
        slot.setSlotDate(LocalDate.now().plusDays(2));
        slot.setStartTime(LocalTime.of(10, 0));

        Booking booking = new Booking();
        booking.setBookingId("BKG-COACH-02");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setNeedCoach(true);
        booking.setSlot(slot);
        booking.setBookingDate(slot.getSlotDate());
        booking.setStartTime(slot.getStartTime());
        booking.setTotalAmount(150.0);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-002");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setAmount(150.0);

        NotificationRequest req = new NotificationRequest();
        req.setNotificationRequestId("REQ-COACH-03");
        req.setRequestType("COACH_REQUEST");
        req.setReceiver(mockCoachUser);
        req.setBooking(booking);
        req.setStatus("PENDING");

        CancellationPolicy policy = new CancellationPolicy();
        policy.setFullRefundHours(24);
        policy.setFullRefundPercentage(100.0);
        policy.setStatus("ACTIVE");

        // Existing notifications that were emitted prior to coach rejection
        Notification falseConfirmedNotif = new Notification();
        falseConfirmedNotif.setNotificationId("NOT-FALSE-CONF");
        falseConfirmedNotif.setUser(mockUserA);
        falseConfirmedNotif.setType("BOOKING_CONFIRMED");
        falseConfirmedNotif.setMessage("Booking BKG-COACH-02 is now confirmed.");

        Notification falsePaymentNotif = new Notification();
        falsePaymentNotif.setNotificationId("NOT-FALSE-PAY");
        falsePaymentNotif.setUser(mockUserA);
        falsePaymentNotif.setType("PAYMENT_SUCCESS");
        falsePaymentNotif.setMessage("Payment PAY-002 was successful.");

        List<Notification> userNotifications = new ArrayList<>(List.of(falseConfirmedNotif, falsePaymentNotif));

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-COACH-03", "USR-COACH"))
                .thenReturn(Optional.of(req));
        when(bookingRepository.findByBookingIdForUpdate("BKG-COACH-02")).thenReturn(Optional.of(booking));
        when(notificationRequestRepository.save(any(NotificationRequest.class))).thenAnswer(i -> i.getArgument(0));

        // No more pending requests remaining (all rejected)
        when(notificationRequestRepository.findByBookingBookingIdAndStatus("BKG-COACH-02", "PENDING"))
                .thenReturn(Collections.emptyList());

        when(cancellationPolicyRepository.findByFacilityFacilityId("FAC-001")).thenReturn(Optional.of(policy));
        when(cancellationRepository.findByBookingBookingId("BKG-COACH-02")).thenReturn(Optional.empty());
        when(cancellationRepository.save(any(Cancellation.class))).thenAnswer(i -> {
            Cancellation c = i.getArgument(0);
            c.setCancellationId("CAN-002");
            return c;
        });
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));
        when(slotRepository.save(any(Slot.class))).thenAnswer(i -> i.getArgument(0));
        when(userRepository.findById("USR-PLAYER-A")).thenReturn(Optional.of(mockUserA));

        when(notificationRepository.findByUserUserId("USR-PLAYER-A")).thenReturn(userNotifications);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> {
            Notification n = i.getArgument(0);
            if (n.getNotificationId() == null) {
                n.setNotificationId("NOT-GEN");
            }
            return n;
        });
        when(paymentRepository.findByBookingBookingId("BKG-COACH-02")).thenReturn(List.of(payment));
        when(paymentRepository.findByPaymentIdForUpdate("PAY-002")).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        NotificationRequestResponseDTO response = notificationRequestServiceImpl.rejectCoachRequest("REQ-COACH-03", "USR-COACH");

        assertNotNull(response);

        // Verify false notifications were purged from notificationRepository
        verify(notificationRepository, atLeastOnce()).deleteAll(any());

        // Verify COACH_UNAVAILABLE notification was sent
        verify(notificationRepository, times(1)).save(argThat(n ->
                n.getUser().getUserId().equals("USR-PLAYER-A") &&
                "COACH_UNAVAILABLE".equals(n.getType())));
    }

    // =========================================================================
    // P2-45: READ/UNREAD PRIVACY & IDOR PROTECTION
    // =========================================================================

    @Test
    void test17_ReadUnreadPrivacy_UserCanAccessOwnNotification() {
        setSecurityContext(userDetailsA);

        Notification notif = new Notification();
        notif.setNotificationId("NOT-A-01");
        notif.setUser(mockUserA);
        notif.setTitle("Test Title");
        notif.setMessage("Test Message");
        notif.setType("TEST_TYPE");
        notif.setIsRead(false);
        notif.setCreatedAt(LocalDateTime.now());

        when(notificationRepository.findById("NOT-A-01")).thenReturn(Optional.of(notif));
        when(userRepository.existsById("USR-PLAYER-A")).thenReturn(true);
        when(notificationRepository.findByUserUserId("USR-PLAYER-A")).thenReturn(List.of(notif));
        when(notificationRepository.findByUserUserIdAndIsReadFalse("USR-PLAYER-A")).thenReturn(List.of(notif));

        // Get by ID
        NotificationResponseDTO byId = notificationService.getNotificationById("NOT-A-01");
        assertNotNull(byId);
        assertEquals("NOT-A-01", byId.getNotificationId());

        // Get by User
        List<NotificationResponseDTO> byUser = notificationService.getNotificationsByUser("USR-PLAYER-A");
        assertEquals(1, byUser.size());

        // Get Unread by User
        List<NotificationResponseDTO> unread = notificationService.getUnreadNotificationsByUser("USR-PLAYER-A");
        assertEquals(1, unread.size());
    }

    @Test
    void test18_ReadUnreadPrivacy_CrossUserRetrieval_Rejected() {
        setSecurityContext(userDetailsA); // User A authenticated

        Notification notifB = new Notification();
        notifB.setNotificationId("NOT-B-01");
        notifB.setUser(mockUserB); // Belongs to User B

        when(notificationRepository.findById("NOT-B-01")).thenReturn(Optional.of(notifB));
        when(userRepository.existsById("USR-PLAYER-B")).thenReturn(true);

        // User A cannot get User B's notification by ID
        assertThrows(AccessDeniedException.class, () ->
                notificationService.getNotificationById("NOT-B-01"));

        // User A cannot list User B's notifications
        assertThrows(AccessDeniedException.class, () ->
                notificationService.getNotificationsByUser("USR-PLAYER-B"));

        // User A cannot list User B's unread notifications
        assertThrows(AccessDeniedException.class, () ->
                notificationService.getUnreadNotificationsByUser("USR-PLAYER-B"));
    }

    @Test
    void test19_ReadUnreadPrivacy_CrossUserMarkRead_Rejected() {
        setSecurityContext(userDetailsA); // User A authenticated

        Notification notifB = new Notification();
        notifB.setNotificationId("NOT-B-01");
        notifB.setUser(mockUserB); // Belongs to User B
        notifB.setIsRead(false);

        when(notificationRepository.findById("NOT-B-01")).thenReturn(Optional.of(notifB));

        // User A cannot mark User B's notification as read
        assertThrows(AccessDeniedException.class, () ->
                notificationService.markNotificationAsRead("NOT-B-01"));

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void test20_ReadUnreadPrivacy_CrossUserMarkUnread_Rejected() {
        setSecurityContext(userDetailsA); // User A authenticated

        Notification notifB = new Notification();
        notifB.setNotificationId("NOT-B-01");
        notifB.setUser(mockUserB); // Belongs to User B
        notifB.setIsRead(true);

        when(notificationRepository.findById("NOT-B-01")).thenReturn(Optional.of(notifB));

        // User A cannot mark User B's notification as unread
        assertThrows(AccessDeniedException.class, () ->
                notificationService.markNotificationAsUnread("NOT-B-01"));

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void test21_ReadUnread_OwnNotification_MarkReadAndUnread_Succeeds() {
        setSecurityContext(userDetailsA);

        Notification notifA = new Notification();
        notifA.setNotificationId("NOT-A-01");
        notifA.setUser(mockUserA);
        notifA.setIsRead(false);

        when(notificationRepository.findById("NOT-A-01")).thenReturn(Optional.of(notifA));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        // Mark as Read
        NotificationResponseDTO readResp = notificationService.markNotificationAsRead("NOT-A-01");
        assertTrue(readResp.getIsRead());
        assertTrue(notifA.getIsRead());

        // Mark as Unread
        NotificationResponseDTO unreadResp = notificationService.markNotificationAsUnread("NOT-A-01");
        assertFalse(unreadResp.getIsRead());
        assertFalse(notifA.getIsRead());
    }

    @Test
    void test22_Admin_CanAccessAllAndUserNotifications() {
        setSecurityContext(userDetailsAdmin);

        Notification notifA = new Notification();
        notifA.setNotificationId("NOT-A-01");
        notifA.setUser(mockUserA);
        notifA.setIsRead(false);

        when(notificationRepository.findById("NOT-A-01")).thenReturn(Optional.of(notifA));
        when(userRepository.existsById("USR-PLAYER-A")).thenReturn(true);
        when(notificationRepository.findByUserUserId("USR-PLAYER-A")).thenReturn(List.of(notifA));
        when(notificationRepository.findAll()).thenReturn(List.of(notifA));

        // Admin can get by ID
        NotificationResponseDTO byId = notificationService.getNotificationById("NOT-A-01");
        assertNotNull(byId);

        // Admin can list all
        List<NotificationResponseDTO> all = notificationService.getAllNotifications();
        assertEquals(1, all.size());

        // Admin can list User A's notifications
        List<NotificationResponseDTO> byUser = notificationService.getNotificationsByUser("USR-PLAYER-A");
        assertEquals(1, byUser.size());
    }

    @Test
    void test23_InvalidOrMissingNotification_FailsClearly() {
        setSecurityContext(userDetailsA);

        when(notificationRepository.findById("NOT-NONEXISTENT")).thenReturn(Optional.empty());
        when(userRepository.existsById("USR-NONEXISTENT")).thenReturn(false);

        // Non-existent notification ID -> IllegalArgumentException
        IllegalArgumentException exGet = assertThrows(IllegalArgumentException.class, () ->
                notificationService.getNotificationById("NOT-NONEXISTENT"));
        assertEquals("Notification not found", exGet.getMessage());

        IllegalArgumentException exRead = assertThrows(IllegalArgumentException.class, () ->
                notificationService.markNotificationAsRead("NOT-NONEXISTENT"));
        assertEquals("Notification not found", exRead.getMessage());

        IllegalArgumentException exUnread = assertThrows(IllegalArgumentException.class, () ->
                notificationService.markNotificationAsUnread("NOT-NONEXISTENT"));
        assertEquals("Notification not found", exUnread.getMessage());

        // Non-existent user ID -> IllegalArgumentException
        IllegalArgumentException exUser = assertThrows(IllegalArgumentException.class, () ->
                notificationService.getNotificationsByUser("USR-NONEXISTENT"));
        assertEquals("User not found", exUser.getMessage());
    }

    @Test
    void test24_NotificationCreation_CrossUserSpoofingByPlayer_Rejected() {
        setSecurityContext(userDetailsA); // Regular player A

        NotificationRequestDTO dto = new NotificationRequestDTO();
        dto.setUserId("USR-PLAYER-B"); // Target User B
        dto.setTitle("Spoofed Title");
        dto.setMessage("Spoofed Message");
        dto.setType("SPOOFED");

        when(userRepository.findById("USR-PLAYER-B")).thenReturn(Optional.of(mockUserB));

        // Player A cannot create arbitrary notifications for Player B
        assertThrows(AccessDeniedException.class, () ->
                notificationService.createNotification(dto));

        verify(notificationRepository, never()).save(any());
    }
}
