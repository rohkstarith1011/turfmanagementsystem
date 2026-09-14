package com.crimsonlogic.turfmanagementsystem.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CoachingClassRegistrationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CoachingClassRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.CoachingClassRegistrationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.CoachingClassResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.NotificationRequestResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Coach;
import com.crimsonlogic.turfmanagementsystem.entity.CoachingClass;
import com.crimsonlogic.turfmanagementsystem.entity.CoachingClassRegistration;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.NotificationRequest;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.TurfSport;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.CoachRepository;
import com.crimsonlogic.turfmanagementsystem.repository.CoachingClassRegistrationRepository;
import com.crimsonlogic.turfmanagementsystem.repository.CoachingClassRepository;
import com.crimsonlogic.turfmanagementsystem.repository.NotificationRepository;
import com.crimsonlogic.turfmanagementsystem.repository.NotificationRequestRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PaymentRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.RoleRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfSportRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRoleRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ICancellationService;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class Subphase2GCorrectiveTest {

    @Mock
    private CoachingClassRepository coachingClassRepository;

    @Mock
    private CoachRepository coachRepository;

    @Mock
    private TurfSportRepository turfSportRepository;

    @Mock
    private CoachingClassRegistrationRepository registrationRepository;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private INotificationService notificationService;

    @Mock
    private NotificationRequestRepository notificationRequestRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private ICancellationService cancellationService;

    private CoachingClassServiceImpl coachingClassService;
    private CoachingClassRegistrationServiceImpl registrationService;
    private NotificationRequestServiceImpl notificationRequestService;

    private User mockUserCoach1;
    private User mockUserCoach2;
    private User mockUserPlayer1;
    private User mockUserPlayer2;
    private User mockUserAdmin;

    private CustomUserDetails userDetailsCoach1;
    private CustomUserDetails userDetailsCoach2;
    private CustomUserDetails userDetailsPlayer1;
    private CustomUserDetails userDetailsPlayer2;
    private CustomUserDetails userDetailsAdmin;

    private Coach mockCoach1;
    private Coach mockCoach2;
    private Player mockPlayer1;
    private Player mockPlayer2;

    private Facility mockFacilityActive;
    private Facility mockFacilityInactive;
    private TurfSport mockTurfSportActive;
    private TurfSport mockTurfSportInactiveFacility;

    private CoachingClass mockClass;
    private Role playerRole;

    @BeforeEach
    void setUp() {
        coachingClassService = new CoachingClassServiceImpl(
                coachingClassRepository, coachRepository, turfSportRepository, auditLogRepository);

        registrationService = new CoachingClassRegistrationServiceImpl(
                registrationRepository, coachingClassRepository, playerRepository,
                userRoleRepository, roleRepository, auditLogRepository, notificationService);

        notificationRequestService = new NotificationRequestServiceImpl(
                notificationRequestRepository, notificationRepository, null, null,
                playerRepository, userRepository, bookingRepository, coachRepository,
                paymentRepository, auditLogRepository, cancellationService);

        // Users
        mockUserCoach1 = new User();
        mockUserCoach1.setUserId("USR-COACH-1");
        mockUserCoach1.setName("Coach One");
        mockUserCoach1.setEmail("coach1@example.com");

        mockUserCoach2 = new User();
        mockUserCoach2.setUserId("USR-COACH-2");
        mockUserCoach2.setName("Coach Two");
        mockUserCoach2.setEmail("coach2@example.com");

        mockUserPlayer1 = new User();
        mockUserPlayer1.setUserId("USR-PLAYER-1");
        mockUserPlayer1.setName("Player One");
        mockUserPlayer1.setEmail("player1@example.com");

        mockUserPlayer2 = new User();
        mockUserPlayer2.setUserId("USR-PLAYER-2");
        mockUserPlayer2.setName("Player Two");
        mockUserPlayer2.setEmail("player2@example.com");

        mockUserAdmin = new User();
        mockUserAdmin.setUserId("USR-ADMIN");
        mockUserAdmin.setName("Admin User");
        mockUserAdmin.setEmail("admin@example.com");

        Role coachRole = new Role("ROL-COACH", "COACH");
        playerRole = new Role("ROL-PLAYER", "PLAYER");
        Role adminRole = new Role("ROL-ADMIN", "ADMIN");

        UserRole urCoach1 = new UserRole();
        urCoach1.setUser(mockUserCoach1);
        urCoach1.setRole(coachRole);
        urCoach1.setStatus(UserStatus.ACTIVE);
        userDetailsCoach1 = new CustomUserDetails(mockUserCoach1, List.of(urCoach1));

        UserRole urCoach2 = new UserRole();
        urCoach2.setUser(mockUserCoach2);
        urCoach2.setRole(coachRole);
        urCoach2.setStatus(UserStatus.ACTIVE);
        userDetailsCoach2 = new CustomUserDetails(mockUserCoach2, List.of(urCoach2));

        UserRole urPlayer1 = new UserRole();
        urPlayer1.setUser(mockUserPlayer1);
        urPlayer1.setRole(playerRole);
        urPlayer1.setStatus(UserStatus.ACTIVE);
        userDetailsPlayer1 = new CustomUserDetails(mockUserPlayer1, List.of(urPlayer1));

        UserRole urPlayer2 = new UserRole();
        urPlayer2.setUser(mockUserPlayer2);
        urPlayer2.setRole(playerRole);
        urPlayer2.setStatus(UserStatus.ACTIVE);
        userDetailsPlayer2 = new CustomUserDetails(mockUserPlayer2, List.of(urPlayer2));

        UserRole urAdmin = new UserRole();
        urAdmin.setUser(mockUserAdmin);
        urAdmin.setRole(adminRole);
        urAdmin.setStatus(UserStatus.ACTIVE);
        userDetailsAdmin = new CustomUserDetails(mockUserAdmin, List.of(urAdmin));

        // Facility
        mockFacilityActive = new Facility();
        mockFacilityActive.setFacilityId("FAC-001");
        mockFacilityActive.setName("Elite Sports Arena");
        mockFacilityActive.setStatus("ACTIVE");

        mockFacilityInactive = new Facility();
        mockFacilityInactive.setFacilityId("FAC-002");
        mockFacilityInactive.setName("Pending Arena");
        mockFacilityInactive.setStatus("PENDING_APPROVAL");

        // TurfSport
        mockTurfSportActive = new TurfSport();
        mockTurfSportActive.setTurfSportId("TS-001");
        mockTurfSportActive.setFacility(mockFacilityActive);
        mockTurfSportActive.setStatus("ACTIVE");

        mockTurfSportInactiveFacility = new TurfSport();
        mockTurfSportInactiveFacility.setTurfSportId("TS-002");
        mockTurfSportInactiveFacility.setFacility(mockFacilityInactive);
        mockTurfSportInactiveFacility.setStatus("ACTIVE");

        // Coaches
        mockCoach1 = new Coach();
        mockCoach1.setCoachId("COACH-001");
        mockCoach1.setUser(mockUserCoach1);
        mockCoach1.setName("Coach One");
        mockCoach1.setStatus(UserStatus.ACTIVE);
        mockCoach1.setTurfSport(mockTurfSportActive);

        mockCoach2 = new Coach();
        mockCoach2.setCoachId("COACH-002");
        mockCoach2.setUser(mockUserCoach2);
        mockCoach2.setName("Coach Two");
        mockCoach2.setStatus(UserStatus.ACTIVE);
        mockCoach2.setTurfSport(mockTurfSportActive);

        // Players
        mockPlayer1 = new Player();
        mockPlayer1.setPlayerId("PLY-001");
        mockPlayer1.setUser(mockUserPlayer1);
        mockPlayer1.setName("Player One");
        mockPlayer1.setStatus(UserStatus.ACTIVE);

        mockPlayer2 = new Player();
        mockPlayer2.setPlayerId("PLY-002");
        mockPlayer2.setUser(mockUserPlayer2);
        mockPlayer2.setName("Player Two");
        mockPlayer2.setStatus(UserStatus.ACTIVE);

        // Coaching Class
        mockClass = new CoachingClass();
        mockClass.setCoachingClassId("CLS-001");
        mockClass.setName("Weekend Football Masterclass");
        mockClass.setCoach(mockCoach1);
        mockClass.setTurfSport(mockTurfSportActive);
        mockClass.setRegistrationLimit(2);
        mockClass.setFee(150.0);
        mockClass.setStartDate(LocalDateTime.now().plusDays(5));
        mockClass.setEndDate(LocalDateTime.now().plusDays(20));
        mockClass.setStatus("ACTIVE");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setSecurityContext(CustomUserDetails userDetails) {
        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getPrincipal()).thenReturn(userDetails);
        SecurityContext context = mock(SecurityContext.class);
        when(context.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(context);
    }

    // =========================================================================
    // P2-38: CLASS LIFECYCLE TESTS
    // =========================================================================

    @Test
    void testCreateCoachingClass_Success() {
        setSecurityContext(userDetailsCoach1);

        CoachingClassRequestDTO dto = new CoachingClassRequestDTO();
        dto.setCoachId("COACH-001");
        dto.setTurfSportId("TS-001");
        dto.setName("Junior Camp");
        dto.setClassType("FOOTBALL");
        dto.setRegistrationLimit(10);
        dto.setFee(200.0);
        dto.setStartDate(LocalDateTime.now().plusDays(2));
        dto.setEndDate(LocalDateTime.now().plusDays(10));

        when(coachRepository.findById("COACH-001")).thenReturn(Optional.of(mockCoach1));
        when(turfSportRepository.findById("TS-001")).thenReturn(Optional.of(mockTurfSportActive));
        when(coachingClassRepository.save(any(CoachingClass.class))).thenAnswer(i -> {
            CoachingClass c = i.getArgument(0);
            c.setCoachingClassId("CLS-NEW");
            return c;
        });

        CoachingClassResponseDTO res = coachingClassService.createCoachingClass(dto);

        assertNotNull(res);
        assertEquals("CLS-NEW", res.getCoachingClassId());
        assertEquals("ACTIVE", res.getStatus());
        verify(auditLogRepository, times(1)).save(argThat(log ->
                "COACHING_CLASS".equals(log.getEntityType()) && "CREATE".equals(log.getAction())));
    }

    @Test
    void testCreateCoachingClass_CoachIdor_ThrowsAccessDenied() {
        setSecurityContext(userDetailsCoach1);

        CoachingClassRequestDTO dto = new CoachingClassRequestDTO();
        dto.setCoachId("COACH-002"); // belongs to mockUserCoach2!
        dto.setTurfSportId("TS-001");
        dto.setStartDate(LocalDateTime.now().plusDays(2));
        dto.setEndDate(LocalDateTime.now().plusDays(10));

        when(coachRepository.findById("COACH-002")).thenReturn(Optional.of(mockCoach2));

        assertThrows(AccessDeniedException.class, () -> coachingClassService.createCoachingClass(dto));
    }

    @Test
    void testCreateCoachingClass_AdminCanCreate() {
        setSecurityContext(userDetailsAdmin);

        CoachingClassRequestDTO dto = new CoachingClassRequestDTO();
        dto.setCoachId("COACH-001");
        dto.setTurfSportId("TS-001");
        dto.setName("Admin Created Class");
        dto.setRegistrationLimit(5);
        dto.setStartDate(LocalDateTime.now().plusDays(2));
        dto.setEndDate(LocalDateTime.now().plusDays(10));

        when(coachRepository.findById("COACH-001")).thenReturn(Optional.of(mockCoach1));
        when(turfSportRepository.findById("TS-001")).thenReturn(Optional.of(mockTurfSportActive));
        when(coachingClassRepository.save(any(CoachingClass.class))).thenAnswer(i -> i.getArgument(0));

        CoachingClassResponseDTO res = coachingClassService.createCoachingClass(dto);
        assertNotNull(res);
    }

    @Test
    void testCreateCoachingClass_InactiveCoach_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsCoach1);
        mockCoach1.setStatus(UserStatus.INACTIVE);

        CoachingClassRequestDTO dto = new CoachingClassRequestDTO();
        dto.setCoachId("COACH-001");

        when(coachRepository.findById("COACH-001")).thenReturn(Optional.of(mockCoach1));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> coachingClassService.createCoachingClass(dto));
        assertTrue(ex.getMessage().contains("inactive Coach"));
    }

    @Test
    void testUpdateCoachingClass_Success() {
        setSecurityContext(userDetailsCoach1);

        CoachingClassRequestDTO dto = new CoachingClassRequestDTO();
        dto.setCoachId("COACH-001");
        dto.setTurfSportId("TS-001");
        dto.setName("Updated Title");
        dto.setRegistrationLimit(15);
        dto.setStartDate(LocalDateTime.now().plusDays(3));
        dto.setEndDate(LocalDateTime.now().plusDays(12));

        when(coachingClassRepository.findById("CLS-001")).thenReturn(Optional.of(mockClass));
        when(coachRepository.findById("COACH-001")).thenReturn(Optional.of(mockCoach1));
        when(turfSportRepository.findById("TS-001")).thenReturn(Optional.of(mockTurfSportActive));
        when(coachingClassRepository.save(any(CoachingClass.class))).thenAnswer(i -> i.getArgument(0));

        CoachingClassResponseDTO res = coachingClassService.updateCoachingClass("CLS-001", dto);
        assertEquals("Updated Title", res.getName());
        verify(auditLogRepository, times(1)).save(argThat(log ->
                "COACHING_CLASS".equals(log.getEntityType()) && "UPDATE".equals(log.getAction())));
    }

    @Test
    void testUpdateCoachingClass_ReassignCoach_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsCoach1);

        CoachingClassRequestDTO dto = new CoachingClassRequestDTO();
        dto.setCoachId("COACH-002"); // Attempt to change coach!
        dto.setTurfSportId("TS-001");

        when(coachingClassRepository.findById("CLS-001")).thenReturn(Optional.of(mockClass));
        when(coachRepository.findById("COACH-002")).thenReturn(Optional.of(mockCoach2));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> coachingClassService.updateCoachingClass("CLS-001", dto));
        assertTrue(ex.getMessage().contains("cannot be reassigned"));
    }

    @Test
    void testDeactivateAndActivateCoachingClass_Lifecycle() {
        setSecurityContext(userDetailsCoach1);

        when(coachingClassRepository.findById("CLS-001")).thenReturn(Optional.of(mockClass));
        when(coachingClassRepository.save(any(CoachingClass.class))).thenAnswer(i -> i.getArgument(0));

        // 1. Deactivate
        coachingClassService.deactivateCoachingClass("CLS-001");
        assertEquals("INACTIVE", mockClass.getStatus());

        // 2. Repeated deactivate throws
        IllegalArgumentException exDeact = assertThrows(IllegalArgumentException.class,
                () -> coachingClassService.deactivateCoachingClass("CLS-001"));
        assertTrue(exDeact.getMessage().contains("already inactive"));

        // 3. Activate
        coachingClassService.activateCoachingClass("CLS-001");
        assertEquals("ACTIVE", mockClass.getStatus());

        // 4. Repeated activate throws
        IllegalArgumentException exAct = assertThrows(IllegalArgumentException.class,
                () -> coachingClassService.activateCoachingClass("CLS-001"));
        assertTrue(exAct.getMessage().contains("already active"));

        verify(auditLogRepository, times(1)).save(argThat(l -> "DEACTIVATE".equals(l.getAction())));
        verify(auditLogRepository, times(1)).save(argThat(l -> "ACTIVATE".equals(l.getAction())));
    }

    @Test
    void testDiscovery_ExposesOnlyEligibleActiveClasses() {
        // Class is INACTIVE
        mockClass.setStatus("INACTIVE");
        when(coachingClassRepository.findById("CLS-001")).thenReturn(Optional.of(mockClass));

        // Public/Anonymous caller
        SecurityContextHolder.clearContext();
        assertThrows(AccessDeniedException.class, () -> coachingClassService.getCoachingClassById("CLS-001"));

        // Unauthorized Coach2 caller
        setSecurityContext(userDetailsCoach2);
        assertThrows(AccessDeniedException.class, () -> coachingClassService.getCoachingClassById("CLS-001"));

        // Owner Coach1 caller -> allowed
        setSecurityContext(userDetailsCoach1);
        CoachingClassResponseDTO resCoach = coachingClassService.getCoachingClassById("CLS-001");
        assertNotNull(resCoach);

        // Admin caller -> allowed
        setSecurityContext(userDetailsAdmin);
        CoachingClassResponseDTO resAdmin = coachingClassService.getCoachingClassById("CLS-001");
        assertNotNull(resAdmin);
    }

    // =========================================================================
    // P2-39: REGISTRATION LIFECYCLE TESTS
    // =========================================================================

    @Test
    void testCreateRegistration_PlayerSelfRegistration_Success() {
        setSecurityContext(userDetailsPlayer1);

        CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
        req.setCoachingClassId("CLS-001");
        req.setPlayerId("PLY-001");

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(coachingClassRepository.findByIdForUpdate("CLS-001")).thenReturn(Optional.of(mockClass));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        UserRole ur = new UserRole();
        ur.setRole(playerRole);
        ur.setStatus(UserStatus.ACTIVE);
        when(userRoleRepository.findByUserUserId("USR-PLAYER-1")).thenReturn(List.of(ur));

        when(registrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId("CLS-001", "PLY-001"))
                .thenReturn(Optional.empty());
        when(registrationRepository.countActiveByCoachingClassId("CLS-001")).thenReturn(0L);

        when(registrationRepository.saveAndFlush(any(CoachingClassRegistration.class))).thenAnswer(i -> {
            CoachingClassRegistration r = i.getArgument(0);
            r.setCoachingClassRegistrationId("REG-001");
            return r;
        });

        CoachingClassRegistrationResponseDTO resp = registrationService.createRegistration(req);

        assertNotNull(resp);
        assertEquals("REG-001", resp.getCoachingClassRegistrationId());
        assertEquals("ACTIVE", resp.getStatus());
        verify(auditLogRepository, times(1)).save(argThat(log ->
                "COACHING_REGISTRATION".equals(log.getEntityType()) && "CREATE".equals(log.getAction())));
        verify(notificationService, times(1)).createNotification(any());
    }

    @Test
    void testCreateRegistration_CrossPlayerIdor_ThrowsAccessDenied() {
        setSecurityContext(userDetailsPlayer1);

        CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
        req.setCoachingClassId("CLS-001");
        req.setPlayerId("PLY-002"); // Player 1 trying to register Player 2!

        when(playerRepository.findById("PLY-002")).thenReturn(Optional.of(mockPlayer2));

        assertThrows(AccessDeniedException.class, () -> registrationService.createRegistration(req));
        verify(registrationRepository, never()).saveAndFlush(any());
    }

    @Test
    void testCreateRegistration_InactivePlayer_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsPlayer1);
        mockPlayer1.setStatus(UserStatus.INACTIVE);

        CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
        req.setCoachingClassId("CLS-001");
        req.setPlayerId("PLY-001");

        when(coachingClassRepository.findByIdForUpdate("CLS-001")).thenReturn(Optional.of(mockClass));
        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> registrationService.createRegistration(req));
        assertTrue(ex.getMessage().contains("Player must be ACTIVE"));
    }

    @Test
    void testCreateRegistration_InactiveClass_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsPlayer1);
        mockClass.setStatus("INACTIVE");

        CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
        req.setCoachingClassId("CLS-001");
        req.setPlayerId("PLY-001");

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(coachingClassRepository.findByIdForUpdate("CLS-001")).thenReturn(Optional.of(mockClass));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> registrationService.createRegistration(req));
        assertTrue(ex.getMessage().contains("must be ACTIVE"));
    }

    @Test
    void testDeactivateRegistration_PlayerSelfCancel_Success() {
        setSecurityContext(userDetailsPlayer1);

        CoachingClassRegistration reg = new CoachingClassRegistration();
        reg.setCoachingClassRegistrationId("REG-001");
        reg.setCoachingClass(mockClass);
        reg.setPlayer(mockPlayer1);
        reg.setStatus("ACTIVE");

        when(registrationRepository.findById("REG-001")).thenReturn(Optional.of(reg));
        when(registrationRepository.save(any(CoachingClassRegistration.class))).thenAnswer(i -> i.getArgument(0));

        registrationService.deactivateRegistration("REG-001");

        assertEquals("INACTIVE", reg.getStatus());
        verify(auditLogRepository, times(1)).save(argThat(log ->
                "COACHING_REGISTRATION".equals(log.getEntityType()) && "DEACTIVATE".equals(log.getAction())));
    }

    @Test
    void testDeactivateRegistration_RepeatedCancel_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsPlayer1);

        CoachingClassRegistration reg = new CoachingClassRegistration();
        reg.setCoachingClassRegistrationId("REG-001");
        reg.setCoachingClass(mockClass);
        reg.setPlayer(mockPlayer1);
        reg.setStatus("INACTIVE");

        when(registrationRepository.findById("REG-001")).thenReturn(Optional.of(reg));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> registrationService.deactivateRegistration("REG-001"));
        assertTrue(ex.getMessage().contains("already INACTIVE"));
    }

    @Test
    void testDeactivateRegistration_CrossPlayerIdor_ThrowsAccessDenied() {
        setSecurityContext(userDetailsPlayer2); // Player 2 tries to cancel Player 1's registration

        CoachingClassRegistration reg = new CoachingClassRegistration();
        reg.setCoachingClassRegistrationId("REG-001");
        reg.setCoachingClass(mockClass);
        reg.setPlayer(mockPlayer1);
        reg.setStatus("ACTIVE");

        when(registrationRepository.findById("REG-001")).thenReturn(Optional.of(reg));

        assertThrows(AccessDeniedException.class, () -> registrationService.deactivateRegistration("REG-001"));
        verify(registrationRepository, never()).save(any());
    }

    @Test
    void testDeactivateRegistration_CoachCanCancelForOwnClass() {
        setSecurityContext(userDetailsCoach1); // Coach 1 owns mockClass

        CoachingClassRegistration reg = new CoachingClassRegistration();
        reg.setCoachingClassRegistrationId("REG-001");
        reg.setCoachingClass(mockClass);
        reg.setPlayer(mockPlayer1);
        reg.setStatus("ACTIVE");

        when(registrationRepository.findById("REG-001")).thenReturn(Optional.of(reg));
        when(registrationRepository.save(any())).thenReturn(reg);

        registrationService.deactivateRegistration("REG-001");
        assertEquals("INACTIVE", reg.getStatus());
    }

    // =========================================================================
    // P2-40: CAPACITY INTEGRITY & CONCURRENCY TESTS
    // =========================================================================

    @Test
    void testSequentialDuplicateRegistration_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsPlayer1);

        CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
        req.setCoachingClassId("CLS-001");
        req.setPlayerId("PLY-001");

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(coachingClassRepository.findByIdForUpdate("CLS-001")).thenReturn(Optional.of(mockClass));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        UserRole ur = new UserRole();
        ur.setRole(playerRole);
        ur.setStatus(UserStatus.ACTIVE);
        when(userRoleRepository.findByUserUserId("USR-PLAYER-1")).thenReturn(List.of(ur));

        CoachingClassRegistration existingActive = new CoachingClassRegistration();
        existingActive.setStatus("ACTIVE");
        when(registrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId("CLS-001", "PLY-001"))
                .thenReturn(Optional.of(existingActive));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> registrationService.createRegistration(req));
        assertTrue(ex.getMessage().contains("already registered"));
    }

    @Test
    void testConcurrentDuplicateRegistration_SamePlayer_ExactlyOneSucceeds() throws Exception {
        // Capacity = 5. Player 1 concurrently attempts two registrations for the same class
        mockClass.setRegistrationLimit(5);

        List<CoachingClassRegistration> persistedRegistrations = Collections.synchronizedList(new ArrayList<>());
        ReentrantLock dbPessimisticRowLock = new ReentrantLock();

        // Model repository row-level write lock: findByIdForUpdate serializes the class row
        when(coachingClassRepository.findByIdForUpdate("CLS-001")).thenAnswer(inv -> {
            dbPessimisticRowLock.lock();
            return Optional.of(mockClass);
        });

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        UserRole ur1 = new UserRole();
        ur1.setRole(playerRole);
        ur1.setStatus(UserStatus.ACTIVE);
        when(userRoleRepository.findByUserUserId("USR-PLAYER-1")).thenReturn(List.of(ur1));

        // findByCoachingClassCoachingClassIdAndPlayerPlayerId queries the current persisted state
        when(registrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId("CLS-001", "PLY-001"))
                .thenAnswer(inv -> {
                    return persistedRegistrations.stream()
                            .filter(r -> "CLS-001".equals(r.getCoachingClass().getCoachingClassId())
                                    && "PLY-001".equals(r.getPlayer().getPlayerId()))
                            .findFirst();
                });

        when(registrationRepository.countActiveByCoachingClassId("CLS-001"))
                .thenAnswer(inv -> (long) persistedRegistrations.size());

        when(registrationRepository.saveAndFlush(any())).thenAnswer(inv -> {
            try {
                CoachingClassRegistration reg = inv.getArgument(0);
                reg.setCoachingClassRegistrationId("REG-SAME-PLAYER-" + System.nanoTime());
                persistedRegistrations.add(reg);
                return reg;
            } finally {
                if (dbPessimisticRowLock.isHeldByCurrentThread()) {
                    dbPessimisticRowLock.unlock();
                }
            }
        });

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneGate = new CountDownLatch(2);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);
        List<Exception> failureExceptions = Collections.synchronizedList(new ArrayList<>());

        Runnable attempt1 = () -> {
            setSecurityContext(userDetailsPlayer1);
            try {
                startGate.await();
                CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
                req.setCoachingClassId("CLS-001");
                req.setPlayerId("PLY-001");
                registrationService.createRegistration(req);
                successCount.incrementAndGet();
            } catch (Exception e) {
                failureCount.incrementAndGet();
                failureExceptions.add(e);
            } finally {
                if (dbPessimisticRowLock.isHeldByCurrentThread()) {
                    dbPessimisticRowLock.unlock();
                }
                doneGate.countDown();
            }
        };

        Runnable attempt2 = () -> {
            setSecurityContext(userDetailsPlayer1);
            try {
                startGate.await();
                CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
                req.setCoachingClassId("CLS-001");
                req.setPlayerId("PLY-001");
                registrationService.createRegistration(req);
                successCount.incrementAndGet();
            } catch (Exception e) {
                failureCount.incrementAndGet();
                failureExceptions.add(e);
            } finally {
                if (dbPessimisticRowLock.isHeldByCurrentThread()) {
                    dbPessimisticRowLock.unlock();
                }
                doneGate.countDown();
            }
        };

        executor.submit(attempt1);
        executor.submit(attempt2);

        startGate.countDown();
        assertTrue(doneGate.await(5, TimeUnit.SECONDS));
        executor.shutdown();

        assertEquals(1, successCount.get(), "Exactly one concurrent registration must succeed for the same player");
        assertEquals(1, failureCount.get(), "Concurrent duplicate attempt must fail");
        assertEquals(1, failureExceptions.size());
        assertTrue(failureExceptions.get(0).getMessage().contains("already registered"),
                "Failure must be due to duplicate registration");
        assertEquals(1, persistedRegistrations.size(), "Exactly one registration must exist in the model");
        assertEquals("ACTIVE", persistedRegistrations.get(0).getStatus(), "Persisted registration must be ACTIVE");
    }

    @Test
    void testConcurrentDuplicateRegistration_DbConstraintViolation_HandledGracefully() {
        setSecurityContext(userDetailsPlayer1);

        CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
        req.setCoachingClassId("CLS-001");
        req.setPlayerId("PLY-001");

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(coachingClassRepository.findByIdForUpdate("CLS-001")).thenReturn(Optional.of(mockClass));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        UserRole ur1 = new UserRole();
        ur1.setRole(playerRole);
        ur1.setStatus(UserStatus.ACTIVE);
        when(userRoleRepository.findByUserUserId("USR-PLAYER-1")).thenReturn(List.of(ur1));

        when(registrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId("CLS-001", "PLY-001"))
                .thenReturn(Optional.empty());
        when(registrationRepository.countActiveByCoachingClassId("CLS-001")).thenReturn(0L);

        // Simulate DB UniqueConstraint violation on (coaching_class_id, player_id)
        when(registrationRepository.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("Unique constraint violation: coaching_class_id, player_id"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> registrationService.createRegistration(req));
        assertTrue(ex.getMessage().contains("Duplicate registration detected or registration constraint violated"),
                "DataIntegrityViolationException must be caught and mapped to controlled business error");
    }

    @Test
    void testSequentialCapacityExhaustion_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsPlayer1);

        // Capacity is 1
        mockClass.setRegistrationLimit(1);

        CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
        req.setCoachingClassId("CLS-001");
        req.setPlayerId("PLY-001");

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(coachingClassRepository.findByIdForUpdate("CLS-001")).thenReturn(Optional.of(mockClass));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        UserRole ur = new UserRole();
        ur.setRole(playerRole);
        ur.setStatus(UserStatus.ACTIVE);
        when(userRoleRepository.findByUserUserId("USR-PLAYER-1")).thenReturn(List.of(ur));

        when(registrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId("CLS-001", "PLY-001"))
                .thenReturn(Optional.empty());

        // Count is already 1 (= registrationLimit)
        when(registrationRepository.countActiveByCoachingClassId("CLS-001")).thenReturn(1L);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> registrationService.createRegistration(req));
        assertTrue(ex.getMessage().contains("Coaching class registration limit is full"));
    }

    @Test
    void testConcurrentLastSlotRace_TwoDifferentPlayers_ExactlyOneSucceeds() throws Exception {
        // Capacity = 1. Class starts with 0 active registrations.
        mockClass.setRegistrationLimit(1);

        List<CoachingClassRegistration> persistedRegistrations = Collections.synchronizedList(new ArrayList<>());
        ReentrantLock dbPessimisticRowLock = new ReentrantLock();

        // Model pessimistic row locking on CoachingClass: findByIdForUpdate acquires lock
        when(coachingClassRepository.findByIdForUpdate("CLS-001")).thenAnswer(inv -> {
            dbPessimisticRowLock.lock();
            return Optional.of(mockClass);
        });

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(playerRepository.findById("PLY-002")).thenReturn(Optional.of(mockPlayer2));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        UserRole ur1 = new UserRole();
        ur1.setRole(playerRole);
        ur1.setStatus(UserStatus.ACTIVE);
        when(userRoleRepository.findByUserUserId(anyString())).thenReturn(List.of(ur1));

        when(registrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId(eq("CLS-001"), anyString()))
                .thenReturn(Optional.empty());

        when(registrationRepository.countActiveByCoachingClassId("CLS-001")).thenAnswer(inv -> (long) persistedRegistrations.size());

        when(registrationRepository.saveAndFlush(any())).thenAnswer(inv -> {
            try {
                CoachingClassRegistration reg = inv.getArgument(0);
                reg.setCoachingClassRegistrationId("REG-CONCURRENT-" + System.nanoTime());
                persistedRegistrations.add(reg);
                return reg;
            } finally {
                if (dbPessimisticRowLock.isHeldByCurrentThread()) {
                    dbPessimisticRowLock.unlock();
                }
            }
        });

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneGate = new CountDownLatch(2);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);
        List<Exception> failureExceptions = Collections.synchronizedList(new ArrayList<>());

        Runnable registerPlayer1 = () -> {
            setSecurityContext(userDetailsPlayer1);
            try {
                startGate.await();
                CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
                req.setCoachingClassId("CLS-001");
                req.setPlayerId("PLY-001");
                registrationService.createRegistration(req);
                successCount.incrementAndGet();
            } catch (Exception e) {
                failureCount.incrementAndGet();
                failureExceptions.add(e);
            } finally {
                if (dbPessimisticRowLock.isHeldByCurrentThread()) {
                    dbPessimisticRowLock.unlock();
                }
                doneGate.countDown();
            }
        };

        Runnable registerPlayer2 = () -> {
            setSecurityContext(userDetailsPlayer2);
            try {
                startGate.await();
                CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
                req.setCoachingClassId("CLS-001");
                req.setPlayerId("PLY-002");
                registrationService.createRegistration(req);
                successCount.incrementAndGet();
            } catch (Exception e) {
                failureCount.incrementAndGet();
                failureExceptions.add(e);
            } finally {
                if (dbPessimisticRowLock.isHeldByCurrentThread()) {
                    dbPessimisticRowLock.unlock();
                }
                doneGate.countDown();
            }
        };

        executor.submit(registerPlayer1);
        executor.submit(registerPlayer2);

        startGate.countDown();
        assertTrue(doneGate.await(5, TimeUnit.SECONDS));
        executor.shutdown();

        assertEquals(1, successCount.get(), "Exactly one concurrent registration must succeed for the last slot");
        assertEquals(1, failureCount.get(), "Exactly one concurrent registration must fail when capacity is full");
        assertEquals(1, failureExceptions.size());
        assertTrue(failureExceptions.get(0).getMessage().contains("Coaching class registration limit is full"),
                "Failure must be due to capacity exhaustion");
        assertEquals(1, persistedRegistrations.size(), "Persisted active registration count must equal 1");
        assertEquals("ACTIVE", persistedRegistrations.get(0).getStatus());
    }

    @Test
    void testReactivateRegistration_WhenClassFull_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsPlayer1);

        CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
        req.setCoachingClassId("CLS-001");
        req.setPlayerId("PLY-001");

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(coachingClassRepository.findByIdForUpdate("CLS-001")).thenReturn(Optional.of(mockClass));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        UserRole ur = new UserRole();
        ur.setRole(playerRole);
        ur.setStatus(UserStatus.ACTIVE);
        when(userRoleRepository.findByUserUserId("USR-PLAYER-1")).thenReturn(List.of(ur));

        CoachingClassRegistration existingInactive = new CoachingClassRegistration();
        existingInactive.setStatus("INACTIVE");
        when(registrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId("CLS-001", "PLY-001"))
                .thenReturn(Optional.of(existingInactive));

        // Limit is 2, current active is 2 -> class is FULL
        when(registrationRepository.countActiveByCoachingClassId("CLS-001")).thenReturn(2L);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> registrationService.createRegistration(req));
        assertTrue(ex.getMessage().contains("registration limit is full"));
    }

    @Test
    void testReactivateRegistration_WhenCapacityAvailable_Succeeds() {
        setSecurityContext(userDetailsPlayer1);

        CoachingClassRegistrationRequestDTO req = new CoachingClassRegistrationRequestDTO();
        req.setCoachingClassId("CLS-001");
        req.setPlayerId("PLY-001");

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(coachingClassRepository.findByIdForUpdate("CLS-001")).thenReturn(Optional.of(mockClass));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        UserRole ur = new UserRole();
        ur.setRole(playerRole);
        ur.setStatus(UserStatus.ACTIVE);
        when(userRoleRepository.findByUserUserId("USR-PLAYER-1")).thenReturn(List.of(ur));

        CoachingClassRegistration existingInactive = new CoachingClassRegistration();
        existingInactive.setCoachingClassRegistrationId("REG-001");
        existingInactive.setCoachingClass(mockClass);
        existingInactive.setPlayer(mockPlayer1);
        existingInactive.setStatus("INACTIVE");

        when(registrationRepository.findByCoachingClassCoachingClassIdAndPlayerPlayerId("CLS-001", "PLY-001"))
                .thenReturn(Optional.of(existingInactive));

        // Limit is 2, current active is 1 -> 1 slot available
        when(registrationRepository.countActiveByCoachingClassId("CLS-001")).thenReturn(1L);
        when(registrationRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));

        CoachingClassRegistrationResponseDTO resp = registrationService.createRegistration(req);

        assertNotNull(resp);
        assertEquals("ACTIVE", resp.getStatus());
        verify(auditLogRepository, times(1)).save(argThat(l -> "REACTIVATE".equals(l.getAction())));
    }

    // =========================================================================
    // P2-41: SESSION / REQUEST LIFECYCLE TESTS
    // =========================================================================

    @Test
    void testAcceptCoachRequest_Success() {
        setSecurityContext(userDetailsCoach1);

        Booking booking = new Booking();
        booking.setBookingId("BKG-001");
        booking.setPlayer(mockPlayer1);
        booking.setStatus(BookingStatus.CONFIRMED);

        NotificationRequest req1 = new NotificationRequest();
        req1.setNotificationRequestId("REQ-001");
        req1.setRequestType("COACH_REQUEST");
        req1.setReceiver(mockUserCoach1);
        req1.setBooking(booking);
        req1.setStatus("PENDING");

        NotificationRequest req2 = new NotificationRequest();
        req2.setNotificationRequestId("REQ-002");
        req2.setRequestType("COACH_REQUEST");
        req2.setReceiver(mockUserCoach2);
        req2.setBooking(booking);
        req2.setStatus("PENDING");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-001", "USR-COACH-1"))
                .thenReturn(Optional.of(req1));
        when(coachRepository.findByUserUserId("USR-COACH-1")).thenReturn(Optional.of(mockCoach1));
        when(bookingRepository.findByBookingIdForUpdate("BKG-001")).thenReturn(Optional.of(booking));
        when(notificationRequestRepository.save(any(NotificationRequest.class))).thenAnswer(i -> i.getArgument(0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        when(notificationRequestRepository.findByBookingBookingIdAndStatus("BKG-001", "PENDING"))
                .thenReturn(List.of(req2));

        NotificationRequestResponseDTO resp = notificationRequestService.acceptCoachRequest("REQ-001", "USR-COACH-1");

        assertNotNull(resp);
        assertEquals("ACCEPTED", resp.getStatus());
        assertEquals("ACCEPTED", req1.getStatus());
        assertEquals("REJECTED", req2.getStatus(), "Remaining pending coach requests must be marked REJECTED");
        assertEquals(mockCoach1, booking.getCoach(), "Accepted coach must be assigned to booking");
        verify(auditLogRepository, times(1)).save(argThat(log ->
                "COACH_REQUEST".equals(log.getEntityType()) && "ACCEPTED".equals(log.getAction())));
    }

    @Test
    void testAcceptCoachRequest_RepeatedAccept_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsCoach1);

        NotificationRequest req = new NotificationRequest();
        req.setNotificationRequestId("REQ-001");
        req.setRequestType("COACH_REQUEST");
        req.setReceiver(mockUserCoach1);
        req.setStatus("ACCEPTED");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-001", "USR-COACH-1"))
                .thenReturn(Optional.of(req));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> notificationRequestService.acceptCoachRequest("REQ-001", "USR-COACH-1"));
        assertTrue(ex.getMessage().contains("Only PENDING requests can be accepted or rejected"));
    }

    @Test
    void testAcceptCoachRequest_WrongCoach_ThrowsAccessDenied() {
        setSecurityContext(userDetailsCoach2);

        NotificationRequest req = new NotificationRequest();
        req.setNotificationRequestId("REQ-001");
        req.setRequestType("COACH_REQUEST");
        req.setReceiver(mockUserCoach1); // Addressed to Coach 1!

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-001", "USR-COACH-2"))
                .thenReturn(Optional.empty());
        when(notificationRequestRepository.findById("REQ-001")).thenReturn(Optional.of(req));

        assertThrows(AccessDeniedException.class,
                () -> notificationRequestService.acceptCoachRequest("REQ-001", "USR-COACH-2"));
    }

    @Test
    void testRejectCoachRequest_AllCoachesReject_CancelsAndRefundsBooking() {
        setSecurityContext(userDetailsCoach1);

        Booking booking = new Booking();
        booking.setBookingId("BKG-001");
        booking.setPlayer(mockPlayer1);
        booking.setStatus(BookingStatus.CONFIRMED);

        NotificationRequest req1 = new NotificationRequest();
        req1.setNotificationRequestId("REQ-001");
        req1.setRequestType("COACH_REQUEST");
        req1.setReceiver(mockUserCoach1);
        req1.setBooking(booking);
        req1.setStatus("PENDING");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-001", "USR-COACH-1"))
                .thenReturn(Optional.of(req1));
        when(notificationRequestRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(bookingRepository.findByBookingIdForUpdate("BKG-001")).thenReturn(Optional.of(booking));

        // No other coach pending
        when(notificationRequestRepository.findByBookingBookingIdAndStatus("BKG-001", "PENDING"))
                .thenReturn(Collections.emptyList());

        NotificationRequestResponseDTO resp = notificationRequestService.rejectCoachRequest("REQ-001", "USR-COACH-1");

        assertNotNull(resp);
        assertEquals("REJECTED", resp.getStatus());
        verify(cancellationService, times(1)).cancelBooking(argThat(c ->
                "BKG-001".equals(c.getBookingId()) && "Coach Unavailable".equals(c.getReason())));
        verify(auditLogRepository, times(1)).save(argThat(l ->
                "COACH_REQUEST".equals(l.getEntityType()) && "REJECTED".equals(l.getAction())));
    }

    @Test
    void testTerminalStateContradictoryTransitions_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsCoach1);

        NotificationRequest acceptedReq = new NotificationRequest();
        acceptedReq.setNotificationRequestId("REQ-001");
        acceptedReq.setRequestType("COACH_REQUEST");
        acceptedReq.setReceiver(mockUserCoach1);
        acceptedReq.setStatus("ACCEPTED");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-001", "USR-COACH-1"))
                .thenReturn(Optional.of(acceptedReq));

        // ACCEPTED -> cannot REJECT
        IllegalArgumentException exReject = assertThrows(IllegalArgumentException.class,
                () -> notificationRequestService.rejectCoachRequest("REQ-001", "USR-COACH-1"));
        assertTrue(exReject.getMessage().contains("Only PENDING requests can be accepted or rejected"));

        NotificationRequest rejectedReq = new NotificationRequest();
        rejectedReq.setNotificationRequestId("REQ-002");
        rejectedReq.setRequestType("COACH_REQUEST");
        rejectedReq.setReceiver(mockUserCoach1);
        rejectedReq.setStatus("REJECTED");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-002", "USR-COACH-1"))
                .thenReturn(Optional.of(rejectedReq));

        // REJECTED -> cannot ACCEPT
        IllegalArgumentException exAccept = assertThrows(IllegalArgumentException.class,
                () -> notificationRequestService.acceptCoachRequest("REQ-002", "USR-COACH-1"));
        assertTrue(exAccept.getMessage().contains("Only PENDING requests can be accepted or rejected"));
    }

    // =========================================================================
    // P2-42: FACILITY / TURF ASSOCIATION TESTS
    // =========================================================================

    @Test
    void testCreateCoachingClass_InactiveFacility_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsCoach1);

        CoachingClassRequestDTO dto = new CoachingClassRequestDTO();
        dto.setCoachId("COACH-001");
        dto.setTurfSportId("TS-002"); // points to mockFacilityInactive ("PENDING_APPROVAL")
        dto.setStartDate(LocalDateTime.now().plusDays(2));
        dto.setEndDate(LocalDateTime.now().plusDays(10));

        when(coachRepository.findById("COACH-001")).thenReturn(Optional.of(mockCoach1));
        when(turfSportRepository.findById("TS-002")).thenReturn(Optional.of(mockTurfSportInactiveFacility));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> coachingClassService.createCoachingClass(dto));
        assertTrue(ex.getMessage().contains("inactive or non-approved Facility"));
    }

    @Test
    void testCreateCoachingClass_CoachNotAssignedToTurfSport_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsCoach1);

        TurfSport tsOther = new TurfSport();
        tsOther.setTurfSportId("TS-OTHER");
        tsOther.setFacility(mockFacilityActive);
        tsOther.setStatus("ACTIVE");

        CoachingClassRequestDTO dto = new CoachingClassRequestDTO();
        dto.setCoachId("COACH-001"); // coach assigned to TS-001
        dto.setTurfSportId("TS-OTHER"); // different turf sport
        dto.setStartDate(LocalDateTime.now().plusDays(2));
        dto.setEndDate(LocalDateTime.now().plusDays(10));

        when(coachRepository.findById("COACH-001")).thenReturn(Optional.of(mockCoach1));
        when(turfSportRepository.findById("TS-OTHER")).thenReturn(Optional.of(tsOther));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> coachingClassService.createCoachingClass(dto));
        assertTrue(ex.getMessage().contains("Coach is not assigned to the selected Turf Sport"));
    }

    @Test
    void testActivateCoachingClass_InactiveFacility_ThrowsIllegalArgument() {
        setSecurityContext(userDetailsCoach1);

        mockClass.setStatus("INACTIVE");
        mockClass.setTurfSport(mockTurfSportInactiveFacility); // facility is PENDING_APPROVAL

        when(coachingClassRepository.findById("CLS-001")).thenReturn(Optional.of(mockClass));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> coachingClassService.activateCoachingClass("CLS-001"));
        assertTrue(ex.getMessage().contains("inactive or non-approved Facility"));
    }

    @Test
    void testDiscovery_HidesClassWithInactiveFacility() {
        // Class status is ACTIVE, but facility becomes INACTIVE
        mockFacilityActive.setStatus("INACTIVE");
        when(coachingClassRepository.findById("CLS-001")).thenReturn(Optional.of(mockClass));

        // Public/Anonymous cannot read class backed by inactive facility
        SecurityContextHolder.clearContext();
        assertThrows(AccessDeniedException.class, () -> coachingClassService.getCoachingClassById("CLS-001"));

        // Reset facility to ACTIVE -> publicly accessible
        mockFacilityActive.setStatus("ACTIVE");
        CoachingClassResponseDTO res = coachingClassService.getCoachingClassById("CLS-001");
        assertNotNull(res);
    }
}
