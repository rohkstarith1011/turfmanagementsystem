package com.crimsonlogic.turfmanagementsystem.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TeamPlayerRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TeamRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.NotificationRequestResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.TeamPlayerResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.TeamResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.AuditLog;
import com.crimsonlogic.turfmanagementsystem.entity.Notification;
import com.crimsonlogic.turfmanagementsystem.entity.NotificationRequest;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.Sport;
import com.crimsonlogic.turfmanagementsystem.entity.Team;
import com.crimsonlogic.turfmanagementsystem.entity.TeamPlayer;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository;
import com.crimsonlogic.turfmanagementsystem.repository.NotificationRepository;
import com.crimsonlogic.turfmanagementsystem.repository.NotificationRequestRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SportRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TeamPlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TeamRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;

@ExtendWith(MockitoExtension.class)
class Subphase2FCorrectiveTest {

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private SportRepository sportRepository;

    @Mock
    private TeamPlayerRepository teamPlayerRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationRequestRepository notificationRequestRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private TeamServiceImpl teamService;

    private TeamPlayerServiceImpl teamPlayerService;
    private NotificationRequestServiceImpl notificationRequestService;

    private User mockUser1;
    private User mockUser2;
    private User mockUser3;
    private Player mockCaptainPlayer;
    private Player mockPlayer2;
    private Player mockPlayer3;
    private Sport mockSport;
    private Team mockTeam;
    private CustomUserDetails mockUserDetailsCaptain;
    private CustomUserDetails mockUserDetailsPlayer2;
    private CustomUserDetails mockUserDetailsAdmin;

    @BeforeEach
    void setUp() {
        teamPlayerService = new TeamPlayerServiceImpl(
                teamPlayerRepository, teamRepository, playerRepository, auditLogRepository);

        notificationRequestService = new NotificationRequestServiceImpl(
                notificationRequestRepository,
                notificationRepository,
                teamPlayerRepository,
                teamRepository,
                playerRepository,
                userRepository,
                null,
                null,
                null,
                auditLogRepository,
                null);

        mockUser1 = new User();
        mockUser1.setUserId("USR-CAPTAIN");
        mockUser1.setName("Captain User");
        mockUser1.setEmail("captain@example.com");

        Role playerRole = new Role("ROL-001", "ROLE_PLAYER");
        UserRole userRole1 = new UserRole();
        userRole1.setUser(mockUser1);
        userRole1.setRole(playerRole);
        userRole1.setStatus(UserStatus.ACTIVE);
        mockUserDetailsCaptain = new CustomUserDetails(mockUser1, List.of(userRole1));

        mockCaptainPlayer = new Player();
        mockCaptainPlayer.setPlayerId("PLY-CAPTAIN");
        mockCaptainPlayer.setUser(mockUser1);
        mockCaptainPlayer.setName("Captain Player");
        mockCaptainPlayer.setStatus(UserStatus.ACTIVE);

        mockUser2 = new User();
        mockUser2.setUserId("USR-PLAYER2");
        mockUser2.setName("Player Two User");
        mockUser2.setEmail("player2@example.com");
        UserRole userRole2 = new UserRole();
        userRole2.setUser(mockUser2);
        userRole2.setRole(playerRole);
        userRole2.setStatus(UserStatus.ACTIVE);
        mockUserDetailsPlayer2 = new CustomUserDetails(mockUser2, List.of(userRole2));

        mockPlayer2 = new Player();
        mockPlayer2.setPlayerId("PLY-PLAYER2");
        mockPlayer2.setUser(mockUser2);
        mockPlayer2.setName("Player Two");
        mockPlayer2.setStatus(UserStatus.ACTIVE);

        mockUser3 = new User();
        mockUser3.setUserId("USR-PLAYER3");
        mockUser3.setName("Player Three User");
        mockPlayer3 = new Player();
        mockPlayer3.setPlayerId("PLY-PLAYER3");
        mockPlayer3.setUser(mockUser3);
        mockPlayer3.setName("Player Three");
        mockPlayer3.setStatus(UserStatus.ACTIVE);

        Role adminRole = new Role("ROL-ADMIN", "ROLE_ADMIN");
        UserRole adminUserRole = new UserRole();
        adminUserRole.setUser(mockUser1);
        adminUserRole.setRole(adminRole);
        adminUserRole.setStatus(UserStatus.ACTIVE);
        mockUserDetailsAdmin = new CustomUserDetails(mockUser1, List.of(adminUserRole));

        mockSport = new Sport();
        mockSport.setSportId("SPT-001");
        mockSport.setName("Football");
        mockSport.setStatus("ACTIVE");

        mockTeam = new Team();
        mockTeam.setTeamId("TEM-001");
        mockTeam.setName("Thunderbolts");
        mockTeam.setDescription("Premier League Team");
        mockTeam.setSport(mockSport);
        mockTeam.setCreatedBy(mockCaptainPlayer);
        mockTeam.setStatus("ACTIVE");
        mockTeam.setCreatedAt(LocalDateTime.now());

        setAuthenticatedUser(mockUserDetailsCaptain);
    }

    private void setAuthenticatedUser(CustomUserDetails userDetails) {
        SecurityContext securityContext = mock(SecurityContext.class);
        Authentication authentication = mock(Authentication.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        lenient().when(authentication.getPrincipal()).thenReturn(userDetails);
        SecurityContextHolder.setContext(securityContext);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // =========================================================================
    // P2-33: TEAM CREATION
    // =========================================================================

    @Test
    void testCreateTeam_ValidAuthenticatedCreator_SucceedsWithCreatorMembership() {
        TeamRequestDTO requestDTO = new TeamRequestDTO();
        requestDTO.setName("Thunderbolts");
        requestDTO.setDescription("Competitive football team");
        requestDTO.setSportId("SPT-001");
        requestDTO.setCreatedBy("PLY-CAPTAIN");

        when(playerRepository.findById("PLY-CAPTAIN")).thenReturn(Optional.of(mockCaptainPlayer));
        when(sportRepository.findById("SPT-001")).thenReturn(Optional.of(mockSport));
        when(teamRepository.save(any(Team.class))).thenAnswer(inv -> {
            Team t = inv.getArgument(0);
            t.setTeamId("TEM-001");
            return t;
        });

        TeamResponseDTO response = teamService.createTeam(requestDTO);

        assertNotNull(response);
        assertEquals("Thunderbolts", response.getName());
        assertEquals("PLY-CAPTAIN", response.getCreatedBy());
        assertEquals("ACTIVE", response.getStatus());

        // Verify creator was added as an ACTIVE TeamPlayer member
        verify(teamPlayerRepository).save(argThat(tp ->
                tp.getTeam().getTeamId().equals("TEM-001")
                        && tp.getPlayer().getPlayerId().equals("PLY-CAPTAIN")
                        && "ACTIVE".equals(tp.getStatus())
        ));
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void testCreateTeam_NonexistentPlayer_ThrowsIllegalArgumentException() {
        TeamRequestDTO requestDTO = new TeamRequestDTO();
        requestDTO.setName("Ghost Team");
        requestDTO.setSportId("SPT-001");
        requestDTO.setCreatedBy("PLY-NONEXISTENT");

        when(playerRepository.findById("PLY-NONEXISTENT")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> teamService.createTeam(requestDTO));
        verify(teamRepository, never()).save(any());
    }

    @Test
    void testCreateTeam_InactivePlayer_ThrowsIllegalArgumentException() {
        mockCaptainPlayer.setStatus(UserStatus.INACTIVE);

        TeamRequestDTO requestDTO = new TeamRequestDTO();
        requestDTO.setName("Inactive Team");
        requestDTO.setSportId("SPT-001");
        requestDTO.setCreatedBy("PLY-CAPTAIN");

        when(playerRepository.findById("PLY-CAPTAIN")).thenReturn(Optional.of(mockCaptainPlayer));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> teamService.createTeam(requestDTO));
        assertTrue(ex.getMessage().contains("inactive Player"));
    }

    @Test
    void testCreateTeam_InactiveSport_ThrowsIllegalArgumentException() {
        mockSport.setStatus("INACTIVE");

        TeamRequestDTO requestDTO = new TeamRequestDTO();
        requestDTO.setName("Sport Inactive Team");
        requestDTO.setSportId("SPT-001");
        requestDTO.setCreatedBy("PLY-CAPTAIN");

        when(playerRepository.findById("PLY-CAPTAIN")).thenReturn(Optional.of(mockCaptainPlayer));
        when(sportRepository.findById("SPT-001")).thenReturn(Optional.of(mockSport));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> teamService.createTeam(requestDTO));
        assertTrue(ex.getMessage().contains("inactive Sport"));
    }

    @Test
    void testCreateTeam_CreatorIdentityMismatch_ThrowsAccessDeniedException() {
        // Authenticated user is USR-CAPTAIN, but request supplies PLY-PLAYER2 (USR-PLAYER2)
        TeamRequestDTO requestDTO = new TeamRequestDTO();
        requestDTO.setName("Spoofed Team");
        requestDTO.setSportId("SPT-001");
        requestDTO.setCreatedBy("PLY-PLAYER2");

        when(playerRepository.findById("PLY-PLAYER2")).thenReturn(Optional.of(mockPlayer2));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> teamService.createTeam(requestDTO));
        assertTrue(ex.getMessage().contains("Cannot create a team for another player"));
    }

    @Test
    void testCreateTeam_UnauthenticatedUser_ThrowsAccessDeniedException() {
        SecurityContextHolder.clearContext();

        TeamRequestDTO requestDTO = new TeamRequestDTO();
        requestDTO.setName("Unauth Team");
        requestDTO.setSportId("SPT-001");
        requestDTO.setCreatedBy("PLY-CAPTAIN");

        when(playerRepository.findById("PLY-CAPTAIN")).thenReturn(Optional.of(mockCaptainPlayer));

        assertThrows(AccessDeniedException.class, () -> teamService.createTeam(requestDTO));
    }

    // =========================================================================
    // P2-34: INVITATION LIFECYCLE & DIRECT SELF-ADD BYPASS
    // =========================================================================

    @Test
    void testCreatePlayerInvitation_ValidCaptainInvitesPlayer_SucceedsPending() {
        NotificationRequestRequestDTO requestDTO = new NotificationRequestRequestDTO();
        requestDTO.setRequestType("PLAYER_INVITATION");
        requestDTO.setSenderUserId("USR-CAPTAIN");
        requestDTO.setReceiverUserId("USR-PLAYER2");
        requestDTO.setTeamId("TEM-001");
        requestDTO.setMessage("Join our football team!");

        when(userRepository.findById("USR-CAPTAIN")).thenReturn(Optional.of(mockUser1));
        when(userRepository.findById("USR-PLAYER2")).thenReturn(Optional.of(mockUser2));
        when(teamRepository.findById("TEM-001")).thenReturn(Optional.of(mockTeam));
        when(playerRepository.findByUserUserId("USR-CAPTAIN")).thenReturn(Optional.of(mockCaptainPlayer));
        when(playerRepository.findByUserUserId("USR-PLAYER2")).thenReturn(Optional.of(mockPlayer2));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEM-001", "PLY-PLAYER2")).thenReturn(Optional.empty());
        when(notificationRequestRepository.findByReceiverUserIdAndStatus("USR-PLAYER2", "PENDING")).thenReturn(Collections.emptyList());
        when(notificationRequestRepository.save(any(NotificationRequest.class))).thenAnswer(inv -> {
            NotificationRequest nr = inv.getArgument(0);
            nr.setNotificationRequestId("REQ-001");
            return nr;
        });

        NotificationRequestResponseDTO response = notificationRequestService.createPlayerInvitation(requestDTO);

        assertNotNull(response);
        assertEquals("PLAYER_INVITATION", response.getRequestType());
        assertEquals("PENDING", response.getStatus());
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void testCreatePlayerInvitation_NonCaptainInvites_ThrowsIllegalArgumentException() {
        // User 2 (not creator of mockTeam) attempts to invite
        setAuthenticatedUser(mockUserDetailsPlayer2);

        NotificationRequestRequestDTO requestDTO = new NotificationRequestRequestDTO();
        requestDTO.setRequestType("PLAYER_INVITATION");
        requestDTO.setSenderUserId("USR-PLAYER2");
        requestDTO.setReceiverUserId("USR-PLAYER3");
        requestDTO.setTeamId("TEM-001");

        when(userRepository.findById("USR-PLAYER2")).thenReturn(Optional.of(mockUser2));
        when(userRepository.findById("USR-PLAYER3")).thenReturn(Optional.of(mockUser3));
        when(teamRepository.findById("TEM-001")).thenReturn(Optional.of(mockTeam));
        when(playerRepository.findByUserUserId("USR-PLAYER2")).thenReturn(Optional.of(mockPlayer2));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> notificationRequestService.createPlayerInvitation(requestDTO));
        assertTrue(ex.getMessage().contains("Only the Team creator can invite players"));
    }

    @Test
    void testCreatePlayerInvitation_InviteSelf_ThrowsIllegalArgumentException() {
        NotificationRequestRequestDTO requestDTO = new NotificationRequestRequestDTO();
        requestDTO.setRequestType("PLAYER_INVITATION");
        requestDTO.setSenderUserId("USR-CAPTAIN");
        requestDTO.setReceiverUserId("USR-CAPTAIN");
        requestDTO.setTeamId("TEM-001");

        when(userRepository.findById("USR-CAPTAIN")).thenReturn(Optional.of(mockUser1));
        when(teamRepository.findById("TEM-001")).thenReturn(Optional.of(mockTeam));
        when(playerRepository.findByUserUserId("USR-CAPTAIN")).thenReturn(Optional.of(mockCaptainPlayer));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> notificationRequestService.createPlayerInvitation(requestDTO));
        assertTrue(ex.getMessage().contains("Team creator cannot invite themselves"));
    }

    @Test
    void testCreatePlayerInvitation_DuplicatePending_ThrowsIllegalArgumentException() {
        NotificationRequestRequestDTO requestDTO = new NotificationRequestRequestDTO();
        requestDTO.setRequestType("PLAYER_INVITATION");
        requestDTO.setSenderUserId("USR-CAPTAIN");
        requestDTO.setReceiverUserId("USR-PLAYER2");
        requestDTO.setTeamId("TEM-001");

        NotificationRequest existingPending = new NotificationRequest();
        existingPending.setRequestType("PLAYER_INVITATION");
        existingPending.setTeam(mockTeam);
        existingPending.setStatus("PENDING");

        when(userRepository.findById("USR-CAPTAIN")).thenReturn(Optional.of(mockUser1));
        when(userRepository.findById("USR-PLAYER2")).thenReturn(Optional.of(mockUser2));
        when(teamRepository.findById("TEM-001")).thenReturn(Optional.of(mockTeam));
        when(playerRepository.findByUserUserId("USR-CAPTAIN")).thenReturn(Optional.of(mockCaptainPlayer));
        when(playerRepository.findByUserUserId("USR-PLAYER2")).thenReturn(Optional.of(mockPlayer2));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEM-001", "PLY-PLAYER2")).thenReturn(Optional.empty());
        when(notificationRequestRepository.findByReceiverUserIdAndStatus("USR-PLAYER2", "PENDING"))
                .thenReturn(List.of(existingPending));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> notificationRequestService.createPlayerInvitation(requestDTO));
        assertTrue(ex.getMessage().contains("A pending invitation already exists"));
    }

    @Test
    void testAcceptPlayerInvitation_IntendedRecipient_CreatesActiveMembership() {
        setAuthenticatedUser(mockUserDetailsPlayer2);

        NotificationRequest pendingRequest = new NotificationRequest();
        pendingRequest.setNotificationRequestId("REQ-001");
        pendingRequest.setRequestType("PLAYER_INVITATION");
        pendingRequest.setSender(mockUser1);
        pendingRequest.setReceiver(mockUser2);
        pendingRequest.setTeam(mockTeam);
        pendingRequest.setStatus("PENDING");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-001", "USR-PLAYER2")).thenReturn(Optional.of(pendingRequest));
        when(playerRepository.findByUserUserId("USR-PLAYER2")).thenReturn(Optional.of(mockPlayer2));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEM-001", "PLY-PLAYER2")).thenReturn(Optional.empty());
        when(notificationRequestRepository.save(any(NotificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationRequestResponseDTO response = notificationRequestService.acceptPlayerInvitation("REQ-001", "USR-PLAYER2");

        assertNotNull(response);
        assertEquals("ACCEPTED", response.getStatus());
        verify(teamPlayerRepository).saveAndFlush(argThat(tp ->
                tp.getTeam().getTeamId().equals("TEM-001")
                        && tp.getPlayer().getPlayerId().equals("PLY-PLAYER2")
                        && "ACTIVE".equals(tp.getStatus())
        ));
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void testAcceptPlayerInvitation_WrongPlayer_ThrowsAccessDeniedException() {
        // Authenticated user is USR-PLAYER3, invitation was sent to USR-PLAYER2
        setAuthenticatedUser(new CustomUserDetails(mockUser3, List.of()));

        NotificationRequest pendingRequest = new NotificationRequest();
        pendingRequest.setNotificationRequestId("REQ-001");
        pendingRequest.setRequestType("PLAYER_INVITATION");
        pendingRequest.setReceiver(mockUser2);
        pendingRequest.setStatus("PENDING");

        // Attempting with wrong userId
        assertThrows(AccessDeniedException.class,
                () -> notificationRequestService.acceptPlayerInvitation("REQ-001", "USR-PLAYER2"));
    }

    @Test
    void testRejectPlayerInvitation_SucceedsWithoutCreatingMembership() {
        setAuthenticatedUser(mockUserDetailsPlayer2);

        NotificationRequest pendingRequest = new NotificationRequest();
        pendingRequest.setNotificationRequestId("REQ-001");
        pendingRequest.setRequestType("PLAYER_INVITATION");
        pendingRequest.setSender(mockUser1);
        pendingRequest.setReceiver(mockUser2);
        pendingRequest.setTeam(mockTeam);
        pendingRequest.setStatus("PENDING");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-001", "USR-PLAYER2")).thenReturn(Optional.of(pendingRequest));
        when(notificationRequestRepository.save(any(NotificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationRequestResponseDTO response = notificationRequestService.rejectPlayerInvitation("REQ-001", "USR-PLAYER2");

        assertNotNull(response);
        assertEquals("REJECTED", response.getStatus());
        // Verify NO TeamPlayer was created or saved
        verify(teamPlayerRepository, never()).save(any());
        verify(teamPlayerRepository, never()).saveAndFlush(any());
    }

    @Test
    void testRepeatedAcceptOrReject_ThrowsIllegalArgumentException() {
        setAuthenticatedUser(mockUserDetailsPlayer2);

        NotificationRequest alreadyAccepted = new NotificationRequest();
        alreadyAccepted.setNotificationRequestId("REQ-001");
        alreadyAccepted.setRequestType("PLAYER_INVITATION");
        alreadyAccepted.setReceiver(mockUser2);
        alreadyAccepted.setStatus("ACCEPTED");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-001", "USR-PLAYER2")).thenReturn(Optional.of(alreadyAccepted));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> notificationRequestService.acceptPlayerInvitation("REQ-001", "USR-PLAYER2"));
        assertTrue(ex.getMessage().contains("Only PENDING requests can be accepted or rejected"));

        IllegalArgumentException ex2 = assertThrows(IllegalArgumentException.class,
                () -> notificationRequestService.rejectPlayerInvitation("REQ-001", "USR-PLAYER2"));
        assertTrue(ex2.getMessage().contains("Only PENDING requests can be accepted or rejected"));
    }

    @Test
    void testDirectSelfAddBypass_ByNonCaptain_ThrowsAccessDeniedException() {
        // Player 2 attempts to directly add themselves to Thunderbolts without invitation
        setAuthenticatedUser(mockUserDetailsPlayer2);

        TeamPlayerRequestDTO requestDTO = new TeamPlayerRequestDTO();
        requestDTO.setTeamId("TEM-001");
        requestDTO.setPlayerId("PLY-PLAYER2");

        when(teamRepository.findById("TEM-001")).thenReturn(Optional.of(mockTeam));
        when(playerRepository.findById("PLY-PLAYER2")).thenReturn(Optional.of(mockPlayer2));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> teamPlayerService.addPlayerToTeam(requestDTO));
        assertTrue(ex.getMessage().contains("Only the team captain can add players to the team"));
        verify(teamPlayerRepository, never()).save(any());
    }

    // =========================================================================
    // P2-35: CAPTAIN CONTROLS
    // =========================================================================

    @Test
    void testUpdateTeam_CaptainSucceeds_NonCaptainFails() {
        TeamRequestDTO updateDTO = new TeamRequestDTO();
        updateDTO.setName("Thunderbolts FC");
        updateDTO.setDescription("Renamed football team");
        updateDTO.setSportId("SPT-001");
        updateDTO.setCreatedBy("PLY-CAPTAIN");

        when(teamRepository.findById("TEM-001")).thenReturn(Optional.of(mockTeam));

        // 1. Non-captain attempt
        setAuthenticatedUser(mockUserDetailsPlayer2);
        assertThrows(AccessDeniedException.class,
                () -> teamService.updateTeam("TEM-001", updateDTO));

        // 2. Captain attempt
        setAuthenticatedUser(mockUserDetailsCaptain);
        when(playerRepository.findById("PLY-CAPTAIN")).thenReturn(Optional.of(mockCaptainPlayer));
        when(sportRepository.findById("SPT-001")).thenReturn(Optional.of(mockSport));
        when(teamRepository.save(any(Team.class))).thenAnswer(inv -> inv.getArgument(0));

        TeamResponseDTO response = teamService.updateTeam("TEM-001", updateDTO);
        assertEquals("Thunderbolts FC", response.getName());
    }

    @Test
    void testDeactivateTeam_CaptainSucceeds_NonCaptainFails() {
        when(teamRepository.findById("TEM-001")).thenReturn(Optional.of(mockTeam));

        // Non-captain
        setAuthenticatedUser(mockUserDetailsPlayer2);
        assertThrows(AccessDeniedException.class, () -> teamService.deactivateTeam("TEM-001"));

        // Captain
        setAuthenticatedUser(mockUserDetailsCaptain);
        when(teamRepository.save(any(Team.class))).thenAnswer(inv -> inv.getArgument(0));
        teamService.deactivateTeam("TEM-001");
        assertEquals("INACTIVE", mockTeam.getStatus());
    }

    @Test
    void testRemoveMember_CaptainRemovesMember_NonCaptainFails() {
        TeamPlayer member = new TeamPlayer("TEP-002", mockTeam, mockPlayer2, LocalDateTime.now(), "ACTIVE");
        when(teamPlayerRepository.findById("TEP-002")).thenReturn(Optional.of(member));

        // 1. Another non-captain (Player 3) attempts to remove Player 2
        setAuthenticatedUser(new CustomUserDetails(mockUser3, List.of()));
        assertThrows(AccessDeniedException.class, () -> teamPlayerService.removePlayerFromTeam("TEP-002"));

        // 2. Captain removes Player 2
        setAuthenticatedUser(mockUserDetailsCaptain);
        when(teamPlayerRepository.save(any(TeamPlayer.class))).thenAnswer(inv -> inv.getArgument(0));
        teamPlayerService.removePlayerFromTeam("TEP-002");
        assertEquals("INACTIVE", member.getStatus());
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void testRemoveMember_CaptainCannotBeRemoved() {
        TeamPlayer captainMembership = new TeamPlayer("TEP-001", mockTeam, mockCaptainPlayer, LocalDateTime.now(), "ACTIVE");
        when(teamPlayerRepository.findById("TEP-001")).thenReturn(Optional.of(captainMembership));

        setAuthenticatedUser(mockUserDetailsCaptain);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> teamPlayerService.removePlayerFromTeam("TEP-001"));
        assertTrue(ex.getMessage().contains("captain cannot be removed"));
    }

    // =========================================================================
    // P2-36: MEMBERSHIP CONSISTENCY
    // =========================================================================

    @Test
    void testDuplicateActiveMembership_ThrowsIllegalArgumentException() {
        TeamPlayer existingActive = new TeamPlayer("TEP-002", mockTeam, mockPlayer2, LocalDateTime.now(), "ACTIVE");

        TeamPlayerRequestDTO requestDTO = new TeamPlayerRequestDTO();
        requestDTO.setTeamId("TEM-001");
        requestDTO.setPlayerId("PLY-PLAYER2");

        when(teamRepository.findById("TEM-001")).thenReturn(Optional.of(mockTeam));
        when(playerRepository.findById("PLY-PLAYER2")).thenReturn(Optional.of(mockPlayer2));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEM-001", "PLY-PLAYER2"))
                .thenReturn(Optional.of(existingActive));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> teamPlayerService.addPlayerToTeam(requestDTO));
        assertTrue(ex.getMessage().contains("already a member"));
    }

    @Test
    void testReactivateInactiveMembership_Succeeds() {
        TeamPlayer existingInactive = new TeamPlayer("TEP-002", mockTeam, mockPlayer2, LocalDateTime.now(), "INACTIVE");

        TeamPlayerRequestDTO requestDTO = new TeamPlayerRequestDTO();
        requestDTO.setTeamId("TEM-001");
        requestDTO.setPlayerId("PLY-PLAYER2");

        when(teamRepository.findById("TEM-001")).thenReturn(Optional.of(mockTeam));
        when(playerRepository.findById("PLY-PLAYER2")).thenReturn(Optional.of(mockPlayer2));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEM-001", "PLY-PLAYER2"))
                .thenReturn(Optional.of(existingInactive));
        when(teamPlayerRepository.save(any(TeamPlayer.class))).thenAnswer(inv -> inv.getArgument(0));

        TeamPlayerResponseDTO response = teamPlayerService.addPlayerToTeam(requestDTO);
        assertEquals("ACTIVE", response.getStatus());
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void testConcurrentDuplicateMembershipConstraintViolation_HandledGracefully() {
        TeamPlayerRequestDTO requestDTO = new TeamPlayerRequestDTO();
        requestDTO.setTeamId("TEM-001");
        requestDTO.setPlayerId("PLY-PLAYER2");

        when(teamRepository.findById("TEM-001")).thenReturn(Optional.of(mockTeam));
        when(playerRepository.findById("PLY-PLAYER2")).thenReturn(Optional.of(mockPlayer2));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEM-001", "PLY-PLAYER2")).thenReturn(Optional.empty());
        when(teamPlayerRepository.saveAndFlush(any(TeamPlayer.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate entry for key uk_team_players"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> teamPlayerService.addPlayerToTeam(requestDTO));
        assertTrue(ex.getMessage().contains("already a member of this Team"));
    }

    @Test
    void testRemoveNonMember_ThrowsIllegalArgumentException() {
        when(teamPlayerRepository.findById("TEP-NONEXISTENT")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> teamPlayerService.removePlayerFromTeam("TEP-NONEXISTENT"));
    }

    @Test
    void testRepeatedRemovalOfAlreadyInactiveMember_ThrowsIllegalArgumentException() {
        TeamPlayer inactive = new TeamPlayer("TEP-002", mockTeam, mockPlayer2, LocalDateTime.now(), "INACTIVE");
        when(teamPlayerRepository.findById("TEP-002")).thenReturn(Optional.of(inactive));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> teamPlayerService.removePlayerFromTeam("TEP-002"));
        assertTrue(ex.getMessage().contains("already removed"));
    }

    // =========================================================================
    // P2-37: TEAM BOOKING RELATIONSHIP (MODEL EVALUATION)
    // =========================================================================

    @Test
    void testTeamBookingRelationship_ProvesAbsenceInDomainModel() {
        // Assert domain model inspection evidence for P2-37:
        // 1. Booking class has no 'team' or 'teamId' attribute
        boolean bookingHasTeamField = false;
        for (java.lang.reflect.Field field : com.crimsonlogic.turfmanagementsystem.entity.Booking.class.getDeclaredFields()) {
            if ("team".equalsIgnoreCase(field.getName()) || "teamId".equalsIgnoreCase(field.getName())) {
                bookingHasTeamField = true;
                break;
            }
        }
        assertFalse(bookingHasTeamField, "Booking entity should not contain team or teamId attribute");

        // 2. BookingPlayer class has no 'team' attribute
        boolean bookingPlayerHasTeamField = false;
        for (java.lang.reflect.Field field : com.crimsonlogic.turfmanagementsystem.entity.BookingPlayer.class.getDeclaredFields()) {
            if ("team".equalsIgnoreCase(field.getName()) || "teamId".equalsIgnoreCase(field.getName())) {
                bookingPlayerHasTeamField = true;
                break;
            }
        }
        assertFalse(bookingPlayerHasTeamField, "BookingPlayer entity should not contain team attribute");

        // 3. Team class has no 'booking' attribute
        boolean teamHasBookingField = false;
        for (java.lang.reflect.Field field : com.crimsonlogic.turfmanagementsystem.entity.Team.class.getDeclaredFields()) {
            if ("booking".equalsIgnoreCase(field.getName()) || "bookings".equalsIgnoreCase(field.getName())) {
                teamHasBookingField = true;
                break;
            }
        }
        assertFalse(teamHasBookingField, "Team entity should not contain booking attribute");
    }

    // =========================================================================
    // P2-34 CORRECTIVE: INVITATION CONCURRENCY, DUPLICATE KEY HANDLING, AND LIFECYCLE
    // =========================================================================

    @Test
    void testCreatePlayerInvitation_SetsPendingInvitationToken() {
        NotificationRequestRequestDTO requestDTO = new NotificationRequestRequestDTO();
        requestDTO.setRequestType("PLAYER_INVITATION");
        requestDTO.setSenderUserId("USR-CAPTAIN");
        requestDTO.setReceiverUserId("USR-PLAYER2");
        requestDTO.setTeamId("TEM-001");
        requestDTO.setMessage("Join our team!");

        when(userRepository.findById("USR-CAPTAIN")).thenReturn(Optional.of(mockUser1));
        when(userRepository.findById("USR-PLAYER2")).thenReturn(Optional.of(mockUser2));
        when(teamRepository.findByTeamIdForUpdate("TEM-001")).thenReturn(Optional.of(mockTeam));
        when(playerRepository.findByUserUserId("USR-CAPTAIN")).thenReturn(Optional.of(mockCaptainPlayer));
        when(playerRepository.findByUserUserId("USR-PLAYER2")).thenReturn(Optional.of(mockPlayer2));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEM-001", "PLY-PLAYER2")).thenReturn(Optional.empty());
        when(notificationRequestRepository.findByReceiverUserIdAndStatus("USR-PLAYER2", "PENDING")).thenReturn(Collections.emptyList());

        org.mockito.ArgumentCaptor<NotificationRequest> captor = org.mockito.ArgumentCaptor.forClass(NotificationRequest.class);
        when(notificationRequestRepository.saveAndFlush(captor.capture())).thenAnswer(inv -> {
            NotificationRequest nr = inv.getArgument(0);
            nr.setNotificationRequestId("REQ-TOKEN-1");
            return nr;
        });

        NotificationRequestResponseDTO response = notificationRequestService.createPlayerInvitation(requestDTO);

        assertNotNull(response);
        NotificationRequest captured = captor.getValue();
        assertNotNull(captured.getPendingInvitationToken());
        assertEquals("INV:TEM-001:USR-PLAYER2", captured.getPendingInvitationToken());
        assertEquals("PENDING", captured.getStatus());
    }

    @Test
    void testCreatePlayerInvitation_DuplicateKeyViolation_ThrowsControlledBusinessException() {
        NotificationRequestRequestDTO requestDTO = new NotificationRequestRequestDTO();
        requestDTO.setRequestType("PLAYER_INVITATION");
        requestDTO.setSenderUserId("USR-CAPTAIN");
        requestDTO.setReceiverUserId("USR-PLAYER2");
        requestDTO.setTeamId("TEM-001");
        requestDTO.setMessage("Join our team!");

        when(userRepository.findById("USR-CAPTAIN")).thenReturn(Optional.of(mockUser1));
        when(userRepository.findById("USR-PLAYER2")).thenReturn(Optional.of(mockUser2));
        when(teamRepository.findByTeamIdForUpdate("TEM-001")).thenReturn(Optional.of(mockTeam));
        when(playerRepository.findByUserUserId("USR-CAPTAIN")).thenReturn(Optional.of(mockCaptainPlayer));
        when(playerRepository.findByUserUserId("USR-PLAYER2")).thenReturn(Optional.of(mockPlayer2));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEM-001", "PLY-PLAYER2")).thenReturn(Optional.empty());
        when(notificationRequestRepository.findByReceiverUserIdAndStatus("USR-PLAYER2", "PENDING")).thenReturn(Collections.emptyList());

        // Simulate database unique constraint violation on pending_invitation_token under concurrent race
        when(notificationRequestRepository.saveAndFlush(any(NotificationRequest.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate entry 'INV:TEM-001:USR-PLAYER2' for key 'pending_invitation_token'"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> notificationRequestService.createPlayerInvitation(requestDTO));
        assertTrue(ex.getMessage().contains("A pending invitation already exists for this player and team"));
        assertNotNull(ex.getCause());
        assertTrue(ex.getCause() instanceof DataIntegrityViolationException);
    }

    @Test
    void testCreatePlayerInvitation_ConcurrentRace_ExactlyOnePersistedAndSecondFails() throws Exception {
        NotificationRequestRequestDTO requestDTO1 = new NotificationRequestRequestDTO();
        requestDTO1.setRequestType("PLAYER_INVITATION");
        requestDTO1.setSenderUserId("USR-CAPTAIN");
        requestDTO1.setReceiverUserId("USR-PLAYER2");
        requestDTO1.setTeamId("TEM-001");
        requestDTO1.setMessage("Join our team 1!");

        NotificationRequestRequestDTO requestDTO2 = new NotificationRequestRequestDTO();
        requestDTO2.setRequestType("PLAYER_INVITATION");
        requestDTO2.setSenderUserId("USR-CAPTAIN");
        requestDTO2.setReceiverUserId("USR-PLAYER2");
        requestDTO2.setTeamId("TEM-001");
        requestDTO2.setMessage("Join our team 2!");

        when(userRepository.findById("USR-CAPTAIN")).thenReturn(Optional.of(mockUser1));
        when(userRepository.findById("USR-PLAYER2")).thenReturn(Optional.of(mockUser2));
        when(teamRepository.findByTeamIdForUpdate("TEM-001")).thenReturn(Optional.of(mockTeam));
        when(playerRepository.findByUserUserId("USR-CAPTAIN")).thenReturn(Optional.of(mockCaptainPlayer));
        when(playerRepository.findByUserUserId("USR-PLAYER2")).thenReturn(Optional.of(mockPlayer2));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEM-001", "PLY-PLAYER2")).thenReturn(Optional.empty());
        when(notificationRequestRepository.findByReceiverUserIdAndStatus("USR-PLAYER2", "PENDING")).thenReturn(Collections.emptyList());

        // Simulate atomic database uniqueness constraint on pending_invitation_token
        java.util.concurrent.atomic.AtomicBoolean firstWinner = new java.util.concurrent.atomic.AtomicBoolean(false);
        java.util.concurrent.atomic.AtomicInteger saveCount = new java.util.concurrent.atomic.AtomicInteger(0);

        when(notificationRequestRepository.saveAndFlush(any(NotificationRequest.class))).thenAnswer(inv -> {
            saveCount.incrementAndGet();
            if (firstWinner.compareAndSet(false, true)) {
                NotificationRequest nr = inv.getArgument(0);
                nr.setNotificationRequestId("REQ-CONC-1");
                return nr;
            } else {
                throw new DataIntegrityViolationException("Duplicate entry 'INV:TEM-001:USR-PLAYER2' for key 'pending_invitation_token'");
            }
        });

        int numThreads = 2;
        java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newFixedThreadPool(numThreads);
        java.util.concurrent.CountDownLatch readyLatch = new java.util.concurrent.CountDownLatch(numThreads);
        java.util.concurrent.CountDownLatch startLatch = new java.util.concurrent.CountDownLatch(1);

        java.util.concurrent.atomic.AtomicInteger successCount = new java.util.concurrent.atomic.AtomicInteger(0);
        java.util.concurrent.atomic.AtomicInteger conflictCount = new java.util.concurrent.atomic.AtomicInteger(0);

        java.util.List<java.util.concurrent.Future<?>> futures = new java.util.ArrayList<>();

        Runnable task1 = () -> {
            setAuthenticatedUser(mockUserDetailsCaptain);
            readyLatch.countDown();
            try {
                startLatch.await();
                notificationRequestService.createPlayerInvitation(requestDTO1);
                successCount.incrementAndGet();
            } catch (IllegalArgumentException ex) {
                if (ex.getMessage().contains("A pending invitation already exists")) {
                    conflictCount.incrementAndGet();
                }
            } catch (Exception e) {
                // other exceptions
            }
        };

        Runnable task2 = () -> {
            setAuthenticatedUser(mockUserDetailsCaptain);
            readyLatch.countDown();
            try {
                startLatch.await();
                notificationRequestService.createPlayerInvitation(requestDTO2);
                successCount.incrementAndGet();
            } catch (IllegalArgumentException ex) {
                if (ex.getMessage().contains("A pending invitation already exists")) {
                    conflictCount.incrementAndGet();
                }
            } catch (Exception e) {
                // other exceptions
            }
        };

        futures.add(executor.submit(task1));
        futures.add(executor.submit(task2));

        readyLatch.await(5, java.util.concurrent.TimeUnit.SECONDS);
        startLatch.countDown(); // Release both threads concurrently

        for (java.util.concurrent.Future<?> f : futures) {
            f.get(5, java.util.concurrent.TimeUnit.SECONDS);
        }
        executor.shutdown();

        // Exactly one concurrent call must succeed, exactly one must receive controlled conflict response
        assertEquals(1, successCount.get(), "Exactly one concurrent invitation must succeed");
        assertEquals(1, conflictCount.get(), "Losing concurrent invitation must receive controlled conflict exception");
        assertEquals(2, saveCount.get(), "Both attempted saveAndFlush at DB boundary");
    }

    @Test
    void testAcceptPlayerInvitation_ClearsPendingInvitationToken() {
        setAuthenticatedUser(mockUserDetailsPlayer2);

        NotificationRequest pendingRequest = new NotificationRequest();
        pendingRequest.setNotificationRequestId("REQ-ACC-1");
        pendingRequest.setRequestType("PLAYER_INVITATION");
        pendingRequest.setSender(mockUser1);
        pendingRequest.setReceiver(mockUser2);
        pendingRequest.setTeam(mockTeam);
        pendingRequest.setStatus("PENDING");
        pendingRequest.setPendingInvitationToken("INV:TEM-001:USR-PLAYER2");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-ACC-1", "USR-PLAYER2")).thenReturn(Optional.of(pendingRequest));
        when(playerRepository.findByUserUserId("USR-PLAYER2")).thenReturn(Optional.of(mockPlayer2));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEM-001", "PLY-PLAYER2")).thenReturn(Optional.empty());
        
        org.mockito.ArgumentCaptor<NotificationRequest> captor = org.mockito.ArgumentCaptor.forClass(NotificationRequest.class);
        when(notificationRequestRepository.saveAndFlush(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        NotificationRequestResponseDTO response = notificationRequestService.acceptPlayerInvitation("REQ-ACC-1", "USR-PLAYER2");

        assertNotNull(response);
        assertEquals("ACCEPTED", response.getStatus());
        NotificationRequest captured = captor.getValue();
        assertNull(captured.getPendingInvitationToken(), "Accepting invitation must clear pendingInvitationToken to null");
    }

    @Test
    void testRejectPlayerInvitation_ClearsPendingInvitationToken() {
        setAuthenticatedUser(mockUserDetailsPlayer2);

        NotificationRequest pendingRequest = new NotificationRequest();
        pendingRequest.setNotificationRequestId("REQ-REJ-1");
        pendingRequest.setRequestType("PLAYER_INVITATION");
        pendingRequest.setSender(mockUser1);
        pendingRequest.setReceiver(mockUser2);
        pendingRequest.setTeam(mockTeam);
        pendingRequest.setStatus("PENDING");
        pendingRequest.setPendingInvitationToken("INV:TEM-001:USR-PLAYER2");

        when(notificationRequestRepository.findByNotificationRequestIdAndReceiverUserId("REQ-REJ-1", "USR-PLAYER2")).thenReturn(Optional.of(pendingRequest));
        
        org.mockito.ArgumentCaptor<NotificationRequest> captor = org.mockito.ArgumentCaptor.forClass(NotificationRequest.class);
        when(notificationRequestRepository.saveAndFlush(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        NotificationRequestResponseDTO response = notificationRequestService.rejectPlayerInvitation("REQ-REJ-1", "USR-PLAYER2");

        assertNotNull(response);
        assertEquals("REJECTED", response.getStatus());
        NotificationRequest captured = captor.getValue();
        assertNull(captured.getPendingInvitationToken(), "Rejecting invitation must clear pendingInvitationToken to null");
    }

    @Test
    void testSubsequentInvitationCreation_AfterHistoricalAcceptanceOrRejection_Succeeds() {
        // Suppose a previous invitation was REJECTED (and therefore pendingInvitationToken is null)
        NotificationRequest historicRejected = new NotificationRequest();
        historicRejected.setNotificationRequestId("REQ-HIST-1");
        historicRejected.setRequestType("PLAYER_INVITATION");
        historicRejected.setSender(mockUser1);
        historicRejected.setReceiver(mockUser2);
        historicRejected.setTeam(mockTeam);
        historicRejected.setStatus("REJECTED");
        historicRejected.setPendingInvitationToken(null);

        NotificationRequestRequestDTO requestDTO = new NotificationRequestRequestDTO();
        requestDTO.setRequestType("PLAYER_INVITATION");
        requestDTO.setSenderUserId("USR-CAPTAIN");
        requestDTO.setReceiverUserId("USR-PLAYER2");
        requestDTO.setTeamId("TEM-001");
        requestDTO.setMessage("Please reconsider joining!");

        when(userRepository.findById("USR-CAPTAIN")).thenReturn(Optional.of(mockUser1));
        when(userRepository.findById("USR-PLAYER2")).thenReturn(Optional.of(mockUser2));
        when(teamRepository.findByTeamIdForUpdate("TEM-001")).thenReturn(Optional.of(mockTeam));
        when(playerRepository.findByUserUserId("USR-CAPTAIN")).thenReturn(Optional.of(mockCaptainPlayer));
        when(playerRepository.findByUserUserId("USR-PLAYER2")).thenReturn(Optional.of(mockPlayer2));
        when(teamPlayerRepository.findByTeamTeamIdAndPlayerPlayerId("TEM-001", "PLY-PLAYER2")).thenReturn(Optional.empty());
        // Only PENDING requests are checked; historic REJECTED is not pending
        when(notificationRequestRepository.findByReceiverUserIdAndStatus("USR-PLAYER2", "PENDING")).thenReturn(Collections.emptyList());

        when(notificationRequestRepository.saveAndFlush(any(NotificationRequest.class))).thenAnswer(inv -> {
            NotificationRequest nr = inv.getArgument(0);
            nr.setNotificationRequestId("REQ-NEW-1");
            return nr;
        });

        NotificationRequestResponseDTO response = notificationRequestService.createPlayerInvitation(requestDTO);

        assertNotNull(response);
        assertEquals("PENDING", response.getStatus());
        assertEquals("REQ-NEW-1", response.getNotificationRequestId());
    }

    @Test
    void testTeamRepository_PessimisticWriteLockMethod_IsConfigured() throws Exception {
        java.lang.reflect.Method method = TeamRepository.class.getMethod("findByTeamIdForUpdate", String.class);
        assertNotNull(method);
        org.springframework.data.jpa.repository.Lock lockAnnotation =
                method.getAnnotation(org.springframework.data.jpa.repository.Lock.class);
        assertNotNull(lockAnnotation, "findByTeamIdForUpdate must have @Lock annotation");
        assertEquals(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE, lockAnnotation.value());
    }
}
