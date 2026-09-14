package com.crimsonlogic.turfmanagementsystem.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.BookingRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CancellationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CoachingClassRegistrationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CoachingClassRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.FacilityRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.MockCheckoutRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.ReviewRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TeamPlayerRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TeamRequestDTO;
import com.crimsonlogic.turfmanagementsystem.entity.AuditLog;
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
import com.crimsonlogic.turfmanagementsystem.entity.Review;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.SlotBlock;
import com.crimsonlogic.turfmanagementsystem.entity.Sport;
import com.crimsonlogic.turfmanagementsystem.entity.Team;
import com.crimsonlogic.turfmanagementsystem.entity.TeamPlayer;
import com.crimsonlogic.turfmanagementsystem.entity.TurfManager;
import com.crimsonlogic.turfmanagementsystem.entity.TurfOwner;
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
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.MockOrderRepository;
import com.crimsonlogic.turfmanagementsystem.repository.NotificationRepository;
import com.crimsonlogic.turfmanagementsystem.repository.NotificationRequestRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PaymentRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayingAreaRepository;
import com.crimsonlogic.turfmanagementsystem.repository.ReviewRepository;
import com.crimsonlogic.turfmanagementsystem.repository.RoleRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotBlockRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SportRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TeamPlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TeamRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfManagerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfOwnerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfSportRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRoleRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ICancellationService;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationRequestService;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class Subphase2JCorrectiveTest {

    // Repositories
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private CancellationRepository cancellationRepository;
    @Mock private CancellationPolicyRepository cancellationPolicyRepository;
    @Mock private MockOrderRepository mockOrderRepository;
    @Mock private TeamRepository teamRepository;
    @Mock private TeamPlayerRepository teamPlayerRepository;
    @Mock private NotificationRequestRepository notificationRequestRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private CoachingClassRepository coachingClassRepository;
    @Mock private CoachingClassRegistrationRepository coachingRegistrationRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private PlayingAreaRepository playingAreaRepository;
    @Mock private SlotBlockRepository slotBlockRepository;
    @Mock private BookingPlayerRepository bookingPlayerRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private CoachRepository coachRepository;
    @Mock private TurfSportRepository turfSportRepository;
    @Mock private SportRepository sportRepository;
    @Mock private FacilityRepository facilityRepository;
    @Mock private TurfOwnerRepository turfOwnerRepository;
    @Mock private TurfManagerRepository turfManagerRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private com.crimsonlogic.turfmanagementsystem.service.interfaces.FacilityImageService facilityImageService;

    // Services
    @Mock private INotificationService notificationService;
    @Mock private INotificationRequestService notificationRequestService;
    @Mock private ICancellationService cancellationService;

    private BookingServiceImpl bookingService;
    private PaymentServiceImpl paymentService;
    private CancellationServiceImpl cancellationServiceImpl;
    private MockGatewayServiceImpl mockGatewayService;
    private TeamServiceImpl teamService;
    private TeamPlayerServiceImpl teamPlayerService;
    private NotificationRequestServiceImpl notificationRequestServiceImpl;
    private NotificationServiceImpl notificationServiceImpl;
    private CoachingClassServiceImpl coachingClassService;
    private CoachingClassRegistrationServiceImpl coachingClassRegistrationService;
    private FacilityServiceImpl facilityService;
    private ReviewServiceImpl reviewService;

    private GlobalExceptionHandler globalExceptionHandler;

    // Test Users & Roles
    private User mockUserPlayerA;
    private User mockUserPlayerB;
    private User mockUserOwner1;
    private User mockUserOwner2;
    private User mockUserManager1;
    private User mockUserCoach1;
    private User mockUserAdmin;

    private CustomUserDetails userDetailsPlayerA;
    private CustomUserDetails userDetailsPlayerB;
    private CustomUserDetails userDetailsOwner1;
    private CustomUserDetails userDetailsOwner2;
    private CustomUserDetails userDetailsManager1;
    private CustomUserDetails userDetailsCoach1;
    private CustomUserDetails userDetailsAdmin;

    private Player mockPlayerA;
    private Player mockPlayerB;
    private TurfOwner mockOwner1;
    private TurfOwner mockOwner2;
    private TurfManager mockManager1;
    private Coach mockCoach1;

    @BeforeEach
    void setUp() {
        globalExceptionHandler = new GlobalExceptionHandler();

        // Users
        mockUserPlayerA = new User();
        mockUserPlayerA.setUserId("USR-PLR-A");
        mockUserPlayerA.setName("Player Alice");
        mockUserPlayerA.setStatus(UserStatus.ACTIVE);

        mockUserPlayerB = new User();
        mockUserPlayerB.setUserId("USR-PLR-B");
        mockUserPlayerB.setName("Player Bob");
        mockUserPlayerB.setStatus(UserStatus.ACTIVE);

        mockUserOwner1 = new User();
        mockUserOwner1.setUserId("USR-OWNER-1");
        mockUserOwner1.setName("Owner One");
        mockUserOwner1.setStatus(UserStatus.ACTIVE);

        mockUserOwner2 = new User();
        mockUserOwner2.setUserId("USR-OWNER-2");
        mockUserOwner2.setName("Owner Two");
        mockUserOwner2.setStatus(UserStatus.ACTIVE);

        mockUserManager1 = new User();
        mockUserManager1.setUserId("USR-MGR-1");
        mockUserManager1.setName("Manager One");
        mockUserManager1.setStatus(UserStatus.ACTIVE);

        mockUserCoach1 = new User();
        mockUserCoach1.setUserId("USR-COACH-1");
        mockUserCoach1.setName("Coach One");
        mockUserCoach1.setStatus(UserStatus.ACTIVE);

        mockUserAdmin = new User();
        mockUserAdmin.setUserId("USR-ADMIN");
        mockUserAdmin.setName("Admin");
        mockUserAdmin.setStatus(UserStatus.ACTIVE);

        // Roles & Details
        Role rolePlayer = new Role();
        rolePlayer.setRoleId("R-PLR");
        rolePlayer.setRoleName("PLAYER");

        Role roleOwner = new Role();
        roleOwner.setRoleId("R-OWN");
        roleOwner.setRoleName("OWNER");

        Role roleManager = new Role();
        roleManager.setRoleId("R-MGR");
        roleManager.setRoleName("MANAGER");

        Role roleCoach = new Role();
        roleCoach.setRoleId("R-CCH");
        roleCoach.setRoleName("COACH");

        Role roleAdmin = new Role();
        roleAdmin.setRoleId("R-ADM");
        roleAdmin.setRoleName("ADMIN");

        UserRole urPlayerA = new UserRole();
        urPlayerA.setUser(mockUserPlayerA);
        urPlayerA.setRole(rolePlayer);
        urPlayerA.setStatus(UserStatus.ACTIVE);

        UserRole urPlayerB = new UserRole();
        urPlayerB.setUser(mockUserPlayerB);
        urPlayerB.setRole(rolePlayer);
        urPlayerB.setStatus(UserStatus.ACTIVE);

        UserRole urOwner1 = new UserRole();
        urOwner1.setUser(mockUserOwner1);
        urOwner1.setRole(roleOwner);
        urOwner1.setStatus(UserStatus.ACTIVE);

        UserRole urOwner2 = new UserRole();
        urOwner2.setUser(mockUserOwner2);
        urOwner2.setRole(roleOwner);
        urOwner2.setStatus(UserStatus.ACTIVE);

        UserRole urManager1 = new UserRole();
        urManager1.setUser(mockUserManager1);
        urManager1.setRole(roleManager);
        urManager1.setStatus(UserStatus.ACTIVE);

        UserRole urCoach1 = new UserRole();
        urCoach1.setUser(mockUserCoach1);
        urCoach1.setRole(roleCoach);
        urCoach1.setStatus(UserStatus.ACTIVE);

        UserRole urAdmin = new UserRole();
        urAdmin.setUser(mockUserAdmin);
        urAdmin.setRole(roleAdmin);
        urAdmin.setStatus(UserStatus.ACTIVE);

        userDetailsPlayerA = new CustomUserDetails(mockUserPlayerA, List.of(urPlayerA));
        userDetailsPlayerB = new CustomUserDetails(mockUserPlayerB, List.of(urPlayerB));
        userDetailsOwner1 = new CustomUserDetails(mockUserOwner1, List.of(urOwner1));
        userDetailsOwner2 = new CustomUserDetails(mockUserOwner2, List.of(urOwner2));
        userDetailsManager1 = new CustomUserDetails(mockUserManager1, List.of(urManager1));
        userDetailsCoach1 = new CustomUserDetails(mockUserCoach1, List.of(urCoach1));
        userDetailsAdmin = new CustomUserDetails(mockUserAdmin, List.of(urAdmin));

        // Domain Actors
        mockPlayerA = new Player();
        mockPlayerA.setPlayerId("PLR-A");
        mockPlayerA.setUser(mockUserPlayerA);
        mockPlayerA.setStatus(UserStatus.ACTIVE);

        mockPlayerB = new Player();
        mockPlayerB.setPlayerId("PLR-B");
        mockPlayerB.setUser(mockUserPlayerB);
        mockPlayerB.setStatus(UserStatus.ACTIVE);

        mockOwner1 = new TurfOwner();
        mockOwner1.setTurfOwnerId("OWNER-01");
        mockOwner1.setUser(mockUserOwner1);
        mockOwner1.setStatus(UserStatus.ACTIVE);

        mockOwner2 = new TurfOwner();
        mockOwner2.setTurfOwnerId("OWNER-02");
        mockOwner2.setUser(mockUserOwner2);
        mockOwner2.setStatus(UserStatus.ACTIVE);

        mockManager1 = new TurfManager();
        mockManager1.setTurfManagerId("MGR-01");
        mockManager1.setUser(mockUserManager1);
        mockManager1.setStatus(UserStatus.ACTIVE);

        mockCoach1 = new Coach();
        mockCoach1.setCoachId("COACH-01");
        mockCoach1.setUser(mockUserCoach1);
        mockCoach1.setStatus(UserStatus.ACTIVE);

        // Service Instantiations
        paymentService = new PaymentServiceImpl(
                paymentRepository, bookingRepository, notificationRequestService,
                notificationService, auditLogRepository, cancellationService);

        bookingService = new BookingServiceImpl(
                bookingRepository, playerRepository, slotRepository,
                userRoleRepository, roleRepository, slotBlockRepository,
                notificationService, auditLogRepository, playingAreaRepository,
                bookingPlayerRepository);

        cancellationServiceImpl = new CancellationServiceImpl(
                bookingRepository, cancellationRepository, cancellationPolicyRepository,
                paymentRepository, paymentService, notificationService,
                auditLogRepository, notificationRepository);

        mockGatewayService = new MockGatewayServiceImpl(
                mockOrderRepository, bookingRepository, paymentService,
                paymentRepository, playerRepository, auditLogRepository);

        teamService = new TeamServiceImpl(
                teamRepository, playerRepository, sportRepository,
                teamPlayerRepository, auditLogRepository);

        teamPlayerService = new TeamPlayerServiceImpl(
                teamPlayerRepository, teamRepository, playerRepository,
                auditLogRepository);

        notificationRequestServiceImpl = new NotificationRequestServiceImpl(
                notificationRequestRepository, notificationRepository, teamPlayerRepository,
                teamRepository, playerRepository, userRepository,
                bookingRepository, coachRepository, paymentRepository,
                auditLogRepository, cancellationServiceImpl);

        notificationServiceImpl = new NotificationServiceImpl(
                notificationRepository, userRepository);

        coachingClassService = new CoachingClassServiceImpl(
                coachingClassRepository, coachRepository, turfSportRepository,
                auditLogRepository);

        coachingClassRegistrationService = new CoachingClassRegistrationServiceImpl(
                coachingRegistrationRepository, coachingClassRepository, playerRepository,
                userRoleRepository, roleRepository, auditLogRepository,
                notificationService);

        facilityService = new FacilityServiceImpl(
                facilityRepository, turfOwnerRepository, turfManagerRepository,
                facilityImageService, auditLogRepository);

        reviewService = new ReviewServiceImpl(
                reviewRepository, playerRepository, facilityRepository, bookingRepository);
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
    // CATEGORY 1: AUTHORIZATION / SCOPE NEGATIVE CASES
    // =========================================================================

    @Test
    void test1_Negative_CrossUserBookingAccess_Rejected() {
        setSecurityContext(userDetailsPlayerB);

        Facility fac = new Facility();
        fac.setFacilityId("FAC-1");
        fac.setStatus("ACTIVE");
        PlayingArea pa = new PlayingArea();
        pa.setFacility(fac);
        Slot slot = new Slot();
        slot.setPlayingArea(pa);

        Booking bookingA = new Booking();
        bookingA.setBookingId("BKG-A");
        bookingA.setPlayer(mockPlayerA); // owned by Player A
        bookingA.setSlot(slot);

        when(bookingRepository.findById("BKG-A")).thenReturn(Optional.of(bookingA));

        // Player B attempts to read Player A's booking
        assertThrows(AccessDeniedException.class, () -> bookingService.getBookingById("BKG-A"));
    }

    @Test
    void test2_Negative_PlayerActingForAnotherPlayerInBookingCreate_Rejected() {
        setSecurityContext(userDetailsPlayerB);

        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));

        BookingRequestDTO req = new BookingRequestDTO();
        req.setPlayerId("PLR-A"); // Player B attempting to create booking for Player A
        req.setSlotId("SLOT-1");
        req.setNumberOfPlayers(4);

        assertThrows(AccessDeniedException.class, () -> bookingService.createBooking(req));
    }

    @Test
    void test3_Negative_CrossOwnerFacilityModification_Rejected() {
        setSecurityContext(userDetailsOwner2);

        Facility fac1 = new Facility();
        fac1.setFacilityId("FAC-01");
        fac1.setName("Arena 1");
        fac1.setOwner(mockOwner1); // owned by Owner 1
        fac1.setStatus("ACTIVE");

        when(facilityRepository.findById("FAC-01")).thenReturn(Optional.of(fac1));

        FacilityRequestDTO updateReq = new FacilityRequestDTO();
        updateReq.setName("Hijacked Arena");
        updateReq.setOwnerId("OWNER-02");
        updateReq.setOpeningTime(LocalTime.of(6, 0));
        updateReq.setClosingTime(LocalTime.of(22, 0));

        // Owner 2 attempts to update Owner 1's facility
        assertThrows(AccessDeniedException.class, () -> facilityService.updateFacility("FAC-01", updateReq));
    }

    @Test
    void test4_Negative_ManagerOutsideAssignedFacility_Rejected() {
        setSecurityContext(userDetailsManager1);

        TurfManager otherManager = new TurfManager();
        otherManager.setTurfManagerId("MGR-OTHER");
        User otherUser = new User();
        otherUser.setUserId("USR-OTHER-MGR");
        otherManager.setUser(otherUser);

        Facility fac = new Facility();
        fac.setFacilityId("FAC-OTHER");
        fac.setOwner(mockOwner1);
        fac.setManager(otherManager); // managed by another manager

        when(facilityRepository.findById("FAC-OTHER")).thenReturn(Optional.of(fac));

        FacilityRequestDTO updateReq = new FacilityRequestDTO();
        updateReq.setName("Unauthorized Update");
        updateReq.setOpeningTime(LocalTime.of(6, 0));
        updateReq.setClosingTime(LocalTime.of(22, 0));

        assertThrows(AccessDeniedException.class, () -> facilityService.updateFacility("FAC-OTHER", updateReq));
    }

    @Test
    void test5_Negative_CrossUserNotificationReadAndMark_Rejected() {
        setSecurityContext(userDetailsPlayerB);

        Notification notifA = new Notification();
        notifA.setNotificationId("NOTIF-A");
        notifA.setUser(mockUserPlayerA); // owned by Player A
        notifA.setIsRead(false);

        when(notificationRepository.findById("NOTIF-A")).thenReturn(Optional.of(notifA));

        // Player B attempts to view Player A's notification
        assertThrows(AccessDeniedException.class, () -> notificationServiceImpl.getNotificationById("NOTIF-A"));

        // Player B attempts to mark Player A's notification as read
        assertThrows(AccessDeniedException.class, () -> notificationServiceImpl.markNotificationAsRead("NOTIF-A"));

        // Player B attempts to mark Player A's notification as unread
        assertThrows(AccessDeniedException.class, () -> notificationServiceImpl.markNotificationAsUnread("NOTIF-A"));
    }

    @Test
    void test6_Negative_UnauthorizedNotificationSpoofing_Rejected() {
        setSecurityContext(userDetailsPlayerB);

        when(userRepository.findById("USR-PLR-A")).thenReturn(Optional.of(mockUserPlayerA));

        com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO req = 
                new com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO();
        req.setUserId("USR-PLR-A"); // Player B attempts to inject into Player A's inbox
        req.setTitle("Spoofed Title");
        req.setMessage("Spoofed Message");

        assertThrows(AccessDeniedException.class, () -> notificationServiceImpl.createNotification(req));
    }

    @Test
    void test7_Negative_NonCaptainTeamMutation_Rejected() {
        setSecurityContext(userDetailsPlayerB);

        Team team = new Team();
        team.setTeamId("TEAM-1");
        team.setCreatedBy(mockPlayerA); // Captain is Player A

        when(teamRepository.findById("TEAM-1")).thenReturn(Optional.of(team));

        TeamRequestDTO updateReq = new TeamRequestDTO();
        updateReq.setName("Hijacked Team");
        updateReq.setCreatedBy("PLR-B");

        assertThrows(AccessDeniedException.class, () -> teamService.updateTeam("TEAM-1", updateReq));
        assertThrows(AccessDeniedException.class, () -> teamService.deactivateTeam("TEAM-1"));
    }

    @Test
    void test8_Negative_CoachActingOutsideClassScope_Rejected() {
        setSecurityContext(userDetailsCoach1);

        Coach otherCoach = new Coach();
        otherCoach.setCoachId("COACH-OTHER");
        User otherCoachUser = new User();
        otherCoachUser.setUserId("USR-COACH-OTHER");
        otherCoach.setUser(otherCoachUser);

        CoachingClass otherClass = new CoachingClass();
        otherClass.setCoachingClassId("CLS-OTHER");
        otherClass.setCoach(otherCoach); // owned by different coach
        otherClass.setStatus("ACTIVE");

        when(coachingClassRepository.findById("CLS-OTHER")).thenReturn(Optional.of(otherClass));

        assertThrows(AccessDeniedException.class, () -> coachingClassService.deactivateCoachingClass("CLS-OTHER"));
    }

    // =========================================================================
    // CATEGORY 2: MISSING / INCONSISTENT ENTITIES NEGATIVE CASES
    // =========================================================================

    @Test
    void test9_Negative_MissingEntities_FailFastWithClearErrors() {
        setSecurityContext(userDetailsAdmin);

        when(bookingRepository.findById("BKG-MISSING")).thenReturn(Optional.empty());
        when(paymentRepository.findById("PAY-MISSING")).thenReturn(Optional.empty());
        when(mockOrderRepository.findByOrderId("ORD-MISSING")).thenReturn(Optional.empty());
        when(facilityRepository.findById("FAC-MISSING")).thenReturn(Optional.empty());
        when(teamRepository.findById("TEAM-MISSING")).thenReturn(Optional.empty());
        when(coachingClassRepository.findById("CLS-MISSING")).thenReturn(Optional.empty());
        when(notificationRepository.findById("NOTIF-MISSING")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> bookingService.getBookingById("BKG-MISSING"));
        assertThrows(IllegalArgumentException.class, () -> paymentService.getPaymentById("PAY-MISSING"));
        assertThrows(IllegalArgumentException.class, () -> mockGatewayService.getOrderById("ORD-MISSING"));
        assertThrows(IllegalArgumentException.class, () -> facilityService.getFacilityById("FAC-MISSING"));
        assertThrows(IllegalArgumentException.class, () -> teamService.getTeamById("TEAM-MISSING"));
        assertThrows(IllegalArgumentException.class, () -> coachingClassService.getCoachingClassById("CLS-MISSING"));
        assertThrows(IllegalArgumentException.class, () -> notificationServiceImpl.getNotificationById("NOTIF-MISSING"));
    }

    // =========================================================================
    // CATEGORY 3: INVALID LIFECYCLE & RETRY SAFETY NEGATIVE CASES
    // =========================================================================

    @Test
    void test10_Negative_RepeatedBookingCancellation_Rejected_NoSideEffects() {
        setSecurityContext(userDetailsPlayerA);

        Booking booking = new Booking();
        booking.setBookingId("BKG-01");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CANCELLED); // Already CANCELLED

        when(bookingRepository.findByBookingIdForUpdate("BKG-01")).thenReturn(Optional.of(booking));

        CancellationRequestDTO req = new CancellationRequestDTO();
        req.setBookingId("BKG-01");

        assertThrows(IllegalArgumentException.class, () -> cancellationServiceImpl.cancelBooking(req));
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        verify(cancellationRepository, never()).save(any());
        verify(paymentRepository, never()).save(any());
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void test11_Negative_RescheduleCancelledOrCompletedBooking_Rejected() {
        setSecurityContext(userDetailsPlayerA);

        Booking bookingCancelled = new Booking();
        bookingCancelled.setBookingId("BKG-C");
        bookingCancelled.setPlayer(mockPlayerA);
        bookingCancelled.setStatus(BookingStatus.CANCELLED);

        Booking bookingCompleted = new Booking();
        bookingCompleted.setBookingId("BKG-D");
        bookingCompleted.setPlayer(mockPlayerA);
        bookingCompleted.setStatus(BookingStatus.COMPLETED);

        when(bookingRepository.findByBookingIdForUpdate("BKG-C")).thenReturn(Optional.of(bookingCancelled));
        when(bookingRepository.findByBookingIdForUpdate("BKG-D")).thenReturn(Optional.of(bookingCompleted));

        assertThrows(IllegalArgumentException.class, () -> bookingService.rescheduleBooking("BKG-C", "SLOT-2"));
        assertThrows(IllegalArgumentException.class, () -> bookingService.rescheduleBooking("BKG-D", "SLOT-2"));
    }

    @Test
    void test12_Negative_CompletionOrNoShowOnNonConfirmedBooking_Rejected() {
        setSecurityContext(userDetailsAdmin);

        Booking bookingPending = new Booking();
        bookingPending.setBookingId("BKG-P");
        bookingPending.setStatus(BookingStatus.PENDING); // PENDING cannot be completed or no-showed

        when(bookingRepository.findByBookingIdForUpdate("BKG-P")).thenReturn(Optional.of(bookingPending));

        assertThrows(IllegalArgumentException.class, () -> bookingService.completeBooking("BKG-P"));
        assertThrows(IllegalArgumentException.class, () -> bookingService.noShowBooking("BKG-P"));
    }

    @Test
    void test13_Negative_RefundBeyondRemainingAmount_Rejected() {
        setSecurityContext(userDetailsPlayerA);

        Booking booking = new Booking();
        booking.setPlayer(mockPlayerA);

        Payment payment = new Payment();
        payment.setPaymentId("PAY-01");
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setAmount(100.0);
        payment.setRefundAmount(80.0); // Only 20.0 remaining

        when(paymentRepository.findByPaymentIdForUpdate("PAY-01")).thenReturn(Optional.of(payment));

        // Attempting to refund 50.0 when only 20.0 remains
        assertThrows(IllegalArgumentException.class, () -> paymentService.refundPayment("PAY-01", 50.0));
    }

    @Test
    void test14_Negative_MockGatewayContradictoryTerminalCallback_Rejected() {
        setSecurityContext(userDetailsPlayerA);

        MockOrder order = new MockOrder();
        order.setOrderId("ORD-100");
        order.setPlayerId("PLR-A");
        order.setStatus("SUCCESS"); // Terminal SUCCESS

        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));
        when(mockOrderRepository.findByOrderIdForUpdate("ORD-100")).thenReturn(Optional.of(order));

        MockCheckoutRequestDTO req = new MockCheckoutRequestDTO();
        req.setOrderId("ORD-100");
        req.setOutcome("FAILED"); // Contradictory outcome!

        assertThrows(IllegalArgumentException.class, () -> mockGatewayService.processCheckout(req));
    }

    @Test
    void test15_Negative_DuplicateTeamMembership_Rejected() {
        setSecurityContext(userDetailsPlayerA);

        Team team = new Team();
        team.setTeamId("TEAM-1");
        team.setCreatedBy(mockPlayerA);

        TeamPlayer activeMember = new TeamPlayer();
        activeMember.setStatus("ACTIVE"); // Already ACTIVE

        when(teamRepository.findById("TEAM-1")).thenReturn(Optional.of(team));
        when(playerRepository.findById("PLR-B")).thenReturn(Optional.of(mockPlayerB));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEAM-1", "PLR-B"))
                .thenReturn(Optional.of(activeMember));

        TeamPlayerRequestDTO req = new TeamPlayerRequestDTO();
        req.setTeamId("TEAM-1");
        req.setPlayerId("PLR-B");

        assertThrows(IllegalArgumentException.class, () -> teamPlayerService.addPlayerToTeam(req));
    }

    @Test
    void test16_Negative_DuplicateCoachingRegistration_Rejected() {
        setSecurityContext(userDetailsPlayerA);

        CoachingClass cClass = new CoachingClass();
        cClass.setCoachingClassId("CLS-1");
        cClass.setStatus("ACTIVE");
        cClass.setRegistrationLimit(10);

        Role rolePlayer = new Role();
        rolePlayer.setRoleId("R-PLR");
        rolePlayer.setRoleName("PLAYER");

        UserRole ur = new UserRole();
        ur.setUser(mockUserPlayerA);
        ur.setRole(rolePlayer);
        ur.setStatus(UserStatus.ACTIVE);

        CoachingClassRegistration activeReg = new CoachingClassRegistration();
        activeReg.setStatus("ACTIVE");

        when(coachingClassRepository.findByIdForUpdate("CLS-1")).thenReturn(Optional.of(cClass));
        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(rolePlayer));
        when(userRoleRepository.findByUserUserId("USR-PLR-A")).thenReturn(List.of(ur));
        when(coachingRegistrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId("CLS-1", "PLR-A"))
                .thenReturn(Optional.of(activeReg));

        CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
        req.setCoachingClassId("CLS-1");
        req.setPlayerId("PLR-A");

        assertThrows(IllegalArgumentException.class, () -> coachingClassRegistrationService.createRegistration(req));
    }

    // =========================================================================
    // CATEGORY 4: RESOURCE CONFLICTS & VALIDATIONS
    // =========================================================================

    @Test
    void test17_Negative_RescheduleToDifferentFacilityOrSport_Rejected() {
        setSecurityContext(userDetailsPlayerA);

        Facility fac1 = new Facility();
        fac1.setFacilityId("FAC-1");
        fac1.setStatus("ACTIVE");
        fac1.setAvailability(true);
        Facility fac2 = new Facility();
        fac2.setFacilityId("FAC-2");
        fac2.setStatus("ACTIVE");
        fac2.setAvailability(true);

        Sport sportA = new Sport();
        sportA.setSportId("SP-1");
        sportA.setName("Football");
        sportA.setStatus("ACTIVE");

        Sport sportB = new Sport();
        sportB.setSportId("SP-2");
        sportB.setName("Cricket");
        sportB.setStatus("ACTIVE");

        TurfSport ts1 = new TurfSport();
        ts1.setTurfSportId("TS-1");
        ts1.setFacility(fac1);
        ts1.setSport(sportA);
        ts1.setStatus("ACTIVE");

        TurfSport ts2 = new TurfSport();
        ts2.setTurfSportId("TS-2");
        ts2.setFacility(fac1);
        ts2.setSport(sportB);
        ts2.setStatus("ACTIVE");

        PlayingArea pa1 = new PlayingArea();
        pa1.setPlayingAreaId("PA-1");
        pa1.setFacility(fac1);
        pa1.setTurfSport(ts1);
        pa1.setStatus("ACTIVE");

        PlayingArea paDifferentFac = new PlayingArea();
        paDifferentFac.setPlayingAreaId("PA-2");
        paDifferentFac.setFacility(fac2);
        paDifferentFac.setTurfSport(ts1);
        paDifferentFac.setStatus("ACTIVE");

        PlayingArea paDifferentSport = new PlayingArea();
        paDifferentSport.setPlayingAreaId("PA-3");
        paDifferentSport.setFacility(fac1);
        paDifferentSport.setTurfSport(ts2);
        paDifferentSport.setStatus("ACTIVE");

        Slot currentSlot = new Slot();
        currentSlot.setSlotId("SLOT-1");
        currentSlot.setPlayingArea(pa1);
        currentSlot.setSlotDate(LocalDate.now().plusDays(2));
        currentSlot.setStartTime(LocalTime.of(10, 0));
        currentSlot.setEndTime(LocalTime.of(11, 0));
        currentSlot.setStatus("ACTIVE");

        Slot slotDifferentFac = new Slot();
        slotDifferentFac.setSlotId("SLOT-DIFF-FAC");
        slotDifferentFac.setPlayingArea(paDifferentFac);
        slotDifferentFac.setSlotDate(LocalDate.now().plusDays(3));
        slotDifferentFac.setStartTime(LocalTime.of(10, 0));
        slotDifferentFac.setEndTime(LocalTime.of(11, 0));
        slotDifferentFac.setStatus("ACTIVE");

        Slot slotDifferentSport = new Slot();
        slotDifferentSport.setSlotId("SLOT-DIFF-SPORT");
        slotDifferentSport.setPlayingArea(paDifferentSport);
        slotDifferentSport.setSlotDate(LocalDate.now().plusDays(3));
        slotDifferentSport.setStartTime(LocalTime.of(10, 0));
        slotDifferentSport.setEndTime(LocalTime.of(11, 0));
        slotDifferentSport.setStatus("ACTIVE");

        Booking booking = new Booking();
        booking.setBookingId("BKG-RESCHEDULE");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setSlot(currentSlot);
        booking.setBookingDate(currentSlot.getSlotDate());
        booking.setStartTime(currentSlot.getStartTime());

        when(bookingRepository.findByBookingIdForUpdate("BKG-RESCHEDULE")).thenReturn(Optional.of(booking));
        when(slotRepository.findByIdForUpdate("SLOT-DIFF-FAC")).thenReturn(Optional.of(slotDifferentFac));
        when(slotRepository.findByIdForUpdate("SLOT-DIFF-SPORT")).thenReturn(Optional.of(slotDifferentSport));
        when(playingAreaRepository.findByIdForUpdate("PA-2")).thenReturn(Optional.of(paDifferentFac));
        when(playingAreaRepository.findByIdForUpdate("PA-3")).thenReturn(Optional.of(paDifferentSport));

        // Cross-facility rejected
        IllegalArgumentException exFac = assertThrows(IllegalArgumentException.class,
                () -> bookingService.rescheduleBooking("BKG-RESCHEDULE", "SLOT-DIFF-FAC"));
        assertTrue(exFac.getMessage().contains("same facility"));

        // Cross-sport rejected
        IllegalArgumentException exSport = assertThrows(IllegalArgumentException.class,
                () -> bookingService.rescheduleBooking("BKG-RESCHEDULE", "SLOT-DIFF-SPORT"));
        assertTrue(exSport.getMessage().contains("same sport"));
    }

    @Test
    void test18_Negative_RescheduleToAlreadyBookedSlot_Rejected() {
        setSecurityContext(userDetailsPlayerA);

        Facility fac1 = new Facility();
        fac1.setFacilityId("FAC-1");
        fac1.setStatus("ACTIVE");
        fac1.setAvailability(true);
        fac1.setCapacity(10);

        Sport sportA = new Sport();
        sportA.setSportId("SP-1");
        sportA.setName("Football");
        sportA.setStatus("ACTIVE");

        TurfSport ts1 = new TurfSport();
        ts1.setTurfSportId("TS-1");
        ts1.setFacility(fac1);
        ts1.setSport(sportA);
        ts1.setStatus("ACTIVE");

        PlayingArea pa1 = new PlayingArea();
        pa1.setPlayingAreaId("PA-1");
        pa1.setFacility(fac1);
        pa1.setTurfSport(ts1);
        pa1.setStatus("ACTIVE");

        Slot currentSlot = new Slot();
        currentSlot.setSlotId("SLOT-1");
        currentSlot.setPlayingArea(pa1);
        currentSlot.setSlotDate(LocalDate.now().plusDays(2));
        currentSlot.setStartTime(LocalTime.of(10, 0));
        currentSlot.setEndTime(LocalTime.of(11, 0));
        currentSlot.setStatus("ACTIVE");

        Slot targetSlot = new Slot();
        targetSlot.setSlotId("SLOT-OCCUPIED");
        targetSlot.setPlayingArea(pa1);
        targetSlot.setSlotDate(LocalDate.now().plusDays(3));
        targetSlot.setStartTime(LocalTime.of(10, 0));
        targetSlot.setEndTime(LocalTime.of(11, 0));
        targetSlot.setStatus("ACTIVE");

        Booking booking = new Booking();
        booking.setBookingId("BKG-1");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setSlot(currentSlot);
        booking.setBookingDate(currentSlot.getSlotDate());
        booking.setStartTime(currentSlot.getStartTime());
        booking.setNumberOfPlayers(4);

        when(bookingRepository.findByBookingIdForUpdate("BKG-1")).thenReturn(Optional.of(booking));
        when(slotRepository.findByIdForUpdate("SLOT-OCCUPIED")).thenReturn(Optional.of(targetSlot));
        when(playingAreaRepository.findByIdForUpdate("PA-1")).thenReturn(Optional.of(pa1));
        when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());
        // Target slot is already booked!
        when(bookingRepository.existsBySlotSlotIdAndStatusIn(eq("SLOT-OCCUPIED"), anyList())).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> bookingService.rescheduleBooking("BKG-1", "SLOT-OCCUPIED"));
        assertTrue(ex.getMessage().contains("already booked"));
    }

    @Test
    void test19_Negative_CoachingCapacityExhaustion_Rejected() {
        setSecurityContext(userDetailsPlayerA);

        CoachingClass cClass = new CoachingClass();
        cClass.setCoachingClassId("CLS-FULL");
        cClass.setStatus("ACTIVE");
        cClass.setRegistrationLimit(5);

        Role rolePlayer = new Role();
        rolePlayer.setRoleId("R-PLR");
        rolePlayer.setRoleName("PLAYER");

        UserRole ur = new UserRole();
        ur.setUser(mockUserPlayerA);
        ur.setRole(rolePlayer);
        ur.setStatus(UserStatus.ACTIVE);

        when(coachingClassRepository.findByIdForUpdate("CLS-FULL")).thenReturn(Optional.of(cClass));
        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(rolePlayer));
        when(userRoleRepository.findByUserUserId("USR-PLR-A")).thenReturn(List.of(ur));
        when(coachingRegistrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId("CLS-FULL", "PLR-A"))
                .thenReturn(Optional.empty());
        // Already 5 active registrations out of 5!
        when(coachingRegistrationRepository.countActiveByCoachingClassId("CLS-FULL")).thenReturn(5L);

        CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
        req.setCoachingClassId("CLS-FULL");
        req.setPlayerId("PLR-A");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> coachingClassRegistrationService.createRegistration(req));
        assertTrue(ex.getMessage().contains("registration limit is full"));
    }

    // =========================================================================
    // CATEGORY 5: REVIEW VALIDATIONS & ERROR CONSISTENCY
    // =========================================================================

    @Test
    void test20_Negative_ReviewValidation_RatingRangeAndUniqueness_Rejected() {
        setSecurityContext(userDetailsPlayerA);

        Facility fac = new Facility();
        fac.setFacilityId("FAC-1");
        fac.setStatus("ACTIVE");

        Booking booking = new Booking();
        booking.setBookingId("BKG-1");
        booking.setPlayer(mockPlayerA);
        booking.setStatus(BookingStatus.COMPLETED);

        when(bookingRepository.findById("BKG-1")).thenReturn(Optional.of(booking));
        when(playerRepository.findById("PLR-A")).thenReturn(Optional.of(mockPlayerA));
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(fac));

        // Rating > 5 rejected
        ReviewRequestDTO reqHigh = new ReviewRequestDTO();
        reqHigh.setBookingId("BKG-1");
        reqHigh.setPlayerId("PLR-A");
        reqHigh.setFacilityId("FAC-1");
        reqHigh.setRating(6);
        assertThrows(IllegalArgumentException.class, () -> reviewService.createReview(reqHigh));

        // Rating < 1 rejected
        ReviewRequestDTO reqLow = new ReviewRequestDTO();
        reqLow.setBookingId("BKG-1");
        reqLow.setPlayerId("PLR-A");
        reqLow.setFacilityId("FAC-1");
        reqLow.setRating(0);
        assertThrows(IllegalArgumentException.class, () -> reviewService.createReview(reqLow));

        // Duplicate review on same booking rejected
        when(reviewRepository.findByBookingBookingId("BKG-1")).thenReturn(Optional.of(new Review()));
        ReviewRequestDTO reqDupe = new ReviewRequestDTO();
        reqDupe.setBookingId("BKG-1");
        reqDupe.setPlayerId("PLR-A");
        reqDupe.setFacilityId("FAC-1");
        reqDupe.setRating(5);
        assertThrows(IllegalArgumentException.class, () -> reviewService.createReview(reqDupe));
    }

    @Test
    void test21_Negative_DataIntegrityViolation_SanitizedTo409ConflictWithoutSqlLeak() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "Nested exception is org.hibernate.exception.ConstraintViolationException: could not execute statement [INSERT INTO payments ...]");

        ResponseEntity<Map<String, Object>> response = globalExceptionHandler.handleDataIntegrityViolation(ex);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().get("status"));
        assertEquals("Conflict", response.getBody().get("error"));
        assertEquals("Database constraint violation or duplicate record", response.getBody().get("message"));
        assertFalse(response.getBody().get("message").toString().contains("INSERT INTO"));
        assertFalse(response.getBody().get("message").toString().contains("hibernate"));
    }

    @Test
    void test22_Negative_MethodArgumentNotValid_ReturnsStructured400FieldErrors() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fe1 = new FieldError("bookingDTO", "slotId", "Slot ID must not be blank");
        FieldError fe2 = new FieldError("bookingDTO", "numberOfPlayers", "Players must be at least 1");

        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fe1, fe2));

        ResponseEntity<Map<String, Object>> response = globalExceptionHandler.handleValidationExceptions(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().get("status"));
        assertEquals("Validation Failed", response.getBody().get("error"));

        @SuppressWarnings("unchecked")
        Map<String, String> errors = (Map<String, String>) response.getBody().get("errors");
        assertEquals("Slot ID must not be blank", errors.get("slotId"));
        assertEquals("Players must be at least 1", errors.get("numberOfPlayers"));
    }
}
