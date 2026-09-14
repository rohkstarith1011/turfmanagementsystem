package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.BookingPlayerRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.BookingRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CancellationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.SlotBlockRequestDTO;
import com.crimsonlogic.turfmanagementsystem.entity.*;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.*;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Subphase2A2BCorrectiveTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private SlotBlockRepository slotBlockRepository;
    @Mock private INotificationService notificationService;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private PlayingAreaRepository playingAreaRepository;
    @Mock private BookingPlayerRepository bookingPlayerRepository;
    @Mock private CancellationRepository cancellationRepository;
    @Mock private CancellationPolicyRepository cancellationPolicyRepository;
    @Mock private PaymentRepository paymentRepository;

    private BookingServiceImpl bookingService;
    private SlotBlockServiceImpl slotBlockService;
    private SlotServiceImpl slotService;
    private BookingPlayerServiceImpl bookingPlayerService;
    private CancellationServiceImpl cancellationService;

    private User mockUser;
    private CustomUserDetails mockUserDetails;

    @BeforeEach
    void setUp() {
        bookingService = new BookingServiceImpl(
                bookingRepository, playerRepository, slotRepository,
                userRoleRepository, roleRepository, slotBlockRepository,
                notificationService, auditLogRepository, playingAreaRepository,
                bookingPlayerRepository);

        slotBlockService = new SlotBlockServiceImpl(
                slotBlockRepository, playingAreaRepository, bookingRepository);

        slotService = new SlotServiceImpl(
                slotRepository, playingAreaRepository, slotBlockRepository, bookingRepository);

        bookingPlayerService = new BookingPlayerServiceImpl(
                bookingPlayerRepository, bookingRepository, playerRepository,
                userRoleRepository, roleRepository);

        cancellationService = new CancellationServiceImpl(
                bookingRepository, cancellationRepository, cancellationPolicyRepository,
                paymentRepository, null, notificationService, auditLogRepository);

        mockUser = new User();
        mockUser.setUserId("user-1");
        mockUser.setEmail("user@test.com");
        mockUser.setStatus(UserStatus.ACTIVE);

        Role adminRole = new Role("ROL-1", "ADMIN");
        UserRole userRole = new UserRole();
        userRole.setUser(mockUser);
        userRole.setRole(adminRole);
        userRole.setStatus(UserStatus.ACTIVE);

        mockUserDetails = new CustomUserDetails(mockUser, List.of(userRole));

        SecurityContext securityContext = mock(SecurityContext.class);
        Authentication authentication = mock(Authentication.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        lenient().when(authentication.getPrincipal()).thenReturn(mockUserDetails);
        SecurityContextHolder.setContext(securityContext);

        Role playerRole = new Role("ROL-PLAYER", "PLAYER");
        lenient().when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        UserRole playerUserRole = new UserRole();
        playerUserRole.setUser(mockUser);
        playerUserRole.setRole(playerRole);
        playerUserRole.setStatus(UserStatus.ACTIVE);
        lenient().when(userRoleRepository.findByUserUserId(anyString())).thenReturn(List.of(playerUserRole));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testCancelBooking_WhenBookingIsNoShow_ThrowsIllegalArgumentException() {
        Booking booking = new Booking();
        booking.setBookingId("b-1");
        booking.setStatus(BookingStatus.NO_SHOW);
        Player player = new Player();
        player.setUser(mockUser);
        booking.setPlayer(player);

        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(booking));

        CancellationRequestDTO req = new CancellationRequestDTO();
        req.setBookingId("b-1");
        req.setReason("Cancel request");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> cancellationService.cancelBooking(req));
        assertTrue(ex.getMessage().contains("No-show booking cannot be cancelled"));
    }

    @Test
    void testCancelBooking_WhenBookingIsCompleted_ThrowsIllegalArgumentException() {
        Booking booking = new Booking();
        booking.setBookingId("b-2");
        booking.setStatus(BookingStatus.COMPLETED);
        Player player = new Player();
        player.setUser(mockUser);
        booking.setPlayer(player);

        when(bookingRepository.findByBookingIdForUpdate("b-2")).thenReturn(Optional.of(booking));

        CancellationRequestDTO req = new CancellationRequestDTO();
        req.setBookingId("b-2");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> cancellationService.cancelBooking(req));
        assertTrue(ex.getMessage().contains("Completed booking cannot be cancelled"));
    }

    @Test
    void testCompleteBooking_WhenBookingIsPending_ThrowsIllegalArgumentException() {
        Booking booking = new Booking();
        booking.setBookingId("b-3");
        booking.setStatus(BookingStatus.PENDING);
        Player player = new Player();
        player.setUser(mockUser);
        booking.setPlayer(player);

        when(bookingRepository.findByBookingIdForUpdate("b-3")).thenReturn(Optional.of(booking));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> bookingService.completeBooking("b-3"));
        assertTrue(ex.getMessage().contains("Only confirmed or rescheduled bookings can be marked as completed"));
    }

    @Test
    void testNoShowBooking_WhenBookingIsPending_ThrowsIllegalArgumentException() {
        Booking booking = new Booking();
        booking.setBookingId("b-4");
        booking.setStatus(BookingStatus.PENDING);
        Player player = new Player();
        player.setUser(mockUser);
        booking.setPlayer(player);

        when(bookingRepository.findByBookingIdForUpdate("b-4")).thenReturn(Optional.of(booking));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> bookingService.noShowBooking("b-4"));
        assertTrue(ex.getMessage().contains("Only confirmed or rescheduled bookings can be marked as no-show"));
    }

    @Test
    void testCreateBooking_WhenFacilityInactive_ThrowsIllegalStateException() {
        Player player = new Player();
        player.setPlayerId("p-1");
        player.setStatus(UserStatus.ACTIVE);
        player.setUser(mockUser);

        Facility facility = new Facility();
        facility.setStatus("INACTIVE");
        facility.setAvailability(true);

        PlayingArea playingArea = new PlayingArea();
        playingArea.setPlayingAreaId("pa-1");
        playingArea.setStatus("ACTIVE");
        playingArea.setFacility(facility);

        Slot slot = new Slot();
        slot.setSlotId("s-1");
        slot.setStatus("ACTIVE");
        slot.setSlotDate(LocalDate.now().plusDays(1));
        slot.setStartTime(LocalTime.of(10, 0));
        slot.setEndTime(LocalTime.of(11, 0));
        slot.setPlayingArea(playingArea);

        when(playerRepository.findById("p-1")).thenReturn(Optional.of(player));
        when(slotRepository.findByIdForUpdate("s-1")).thenReturn(Optional.of(slot));
        when(playingAreaRepository.findByIdForUpdate("pa-1")).thenReturn(Optional.of(playingArea));

        BookingRequestDTO req = new BookingRequestDTO();
        req.setPlayerId("p-1");
        req.setSlotId("s-1");
        req.setBookingDate(slot.getSlotDate());
        req.setStartTime(slot.getStartTime());
        req.setEndTime(slot.getEndTime());
        req.setNumberOfPlayers(4);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> bookingService.createBooking(req));
        assertTrue(ex.getMessage().contains("Facility is not active or available"));
    }

    @Test
    void testCreateBooking_WhenRescheduledBookingOccupiesSlot_ThrowsIllegalArgumentException() {
        Player player = new Player();
        player.setPlayerId("p-1");
        player.setStatus(UserStatus.ACTIVE);
        player.setUser(mockUser);

        Facility facility = new Facility();
        facility.setStatus("ACTIVE");
        facility.setAvailability(true);
        facility.setBasePrice(100.0);

        PlayingArea playingArea = new PlayingArea();
        playingArea.setPlayingAreaId("pa-1");
        playingArea.setStatus("ACTIVE");
        playingArea.setFacility(facility);

        Slot slot = new Slot();
        slot.setSlotId("s-1");
        slot.setStatus("ACTIVE");
        slot.setSlotDate(LocalDate.now().plusDays(1));
        slot.setStartTime(LocalTime.of(10, 0));
        slot.setEndTime(LocalTime.of(11, 0));
        slot.setPlayingArea(playingArea);

        when(playerRepository.findById("p-1")).thenReturn(Optional.of(player));
        when(slotRepository.findByIdForUpdate("s-1")).thenReturn(Optional.of(slot));
        when(playingAreaRepository.findByIdForUpdate("pa-1")).thenReturn(Optional.of(playingArea));
        when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());

        when(bookingRepository.existsBySlotSlotIdAndStatusIn(
                eq("s-1"),
                argThat(statuses -> statuses.contains(BookingStatus.RESCHEDULED))))
                .thenReturn(true);

        BookingRequestDTO req = new BookingRequestDTO();
        req.setPlayerId("p-1");
        req.setSlotId("s-1");
        req.setBookingDate(slot.getSlotDate());
        req.setStartTime(slot.getStartTime());
        req.setEndTime(slot.getEndTime());
        req.setNumberOfPlayers(4);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> bookingService.createBooking(req));
        assertTrue(ex.getMessage().contains("Slot is already booked"));
    }

    @Test
    void testCreateBookingPlayer_WhenBookingIsCompleted_ThrowsIllegalArgumentException() {
        Booking booking = new Booking();
        booking.setBookingId("b-1");
        booking.setStatus(BookingStatus.COMPLETED);
        Player player = new Player();
        player.setUser(mockUser);
        booking.setPlayer(player);

        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(booking));

        BookingPlayerRequestDTO req = new BookingPlayerRequestDTO();
        req.setBookingId("b-1");
        req.setPlayerId("p-2");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> bookingPlayerService.createBookingPlayer(req));
        assertTrue(ex.getMessage().contains("Cannot add player to a booking in terminal state"));
    }

    @Test
    void testDeactivateBookingPlayer_WhenBookingIsTerminal_ThrowsIllegalArgumentException() {
        Booking booking = new Booking();
        booking.setBookingId("b-1");
        booking.setStatus(BookingStatus.CANCELLED);
        Player player = new Player();
        player.setUser(mockUser);
        booking.setPlayer(player);

        BookingPlayer bp = new BookingPlayer();
        bp.setBookingPlayerId("bp-1");
        bp.setBooking(booking);
        bp.setStatus("ACTIVE");

        when(bookingPlayerRepository.findById("bp-1")).thenReturn(Optional.of(bp));
        when(bookingRepository.findByBookingIdForUpdate("b-1")).thenReturn(Optional.of(booking));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> bookingPlayerService.deactivateBookingPlayer("bp-1"));
        assertTrue(ex.getMessage().contains("Cannot deactivate player for a booking in terminal state"));
    }

    @Test
    void testDeactivateSlot_WhenActiveBookingExists_ThrowsIllegalStateException() {
        Facility facility = new Facility();
        facility.setStatus("ACTIVE");
        facility.setAvailability(true);

        PlayingArea playingArea = new PlayingArea();
        playingArea.setPlayingAreaId("pa-1");
        playingArea.setFacility(facility);

        Slot slot = new Slot();
        slot.setSlotId("s-1");
        slot.setStatus("ACTIVE");
        slot.setPlayingArea(playingArea);

        Booking activeBooking = new Booking();
        activeBooking.setStatus(BookingStatus.RESCHEDULED);

        when(slotRepository.findByIdForUpdate("s-1")).thenReturn(Optional.of(slot));
        when(playingAreaRepository.findByIdForUpdate("pa-1")).thenReturn(Optional.of(playingArea));
        when(bookingRepository.findBySlotSlotId("s-1")).thenReturn(List.of(activeBooking));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> slotService.deactivateSlot("s-1"));
        assertTrue(ex.getMessage().contains("Cannot deactivate a slot that has an active booking"));
    }

    @Test
    void testDeactivateSlot_WhenFacilityInactive_ThrowsIllegalStateException() {
        Facility facility = new Facility();
        facility.setStatus("INACTIVE");
        facility.setAvailability(true);

        PlayingArea playingArea = new PlayingArea();
        playingArea.setPlayingAreaId("pa-1");
        playingArea.setFacility(facility);

        Slot slot = new Slot();
        slot.setSlotId("s-1");
        slot.setStatus("ACTIVE");
        slot.setPlayingArea(playingArea);

        when(slotRepository.findByIdForUpdate("s-1")).thenReturn(Optional.of(slot));
        when(playingAreaRepository.findByIdForUpdate("pa-1")).thenReturn(Optional.of(playingArea));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> slotService.deactivateSlot("s-1"));
        assertTrue(ex.getMessage().contains("Cannot deactivate slot for an inactive or unavailable facility"));
    }

    @Test
    void testCreateSlotBlock_WhenFacilityInactive_ThrowsIllegalStateException() {
        Facility facility = new Facility();
        facility.setStatus("INACTIVE");
        facility.setAvailability(true);

        PlayingArea playingArea = new PlayingArea();
        playingArea.setPlayingAreaId("pa-1");
        playingArea.setStatus("ACTIVE");
        playingArea.setFacility(facility);

        when(playingAreaRepository.findByIdForUpdate("pa-1")).thenReturn(Optional.of(playingArea));

        SlotBlockRequestDTO req = new SlotBlockRequestDTO();
        req.setPlayingAreaId("pa-1");
        req.setBlockDate(LocalDate.now().plusDays(2));
        req.setStartTime(LocalTime.of(14, 0));
        req.setEndTime(LocalTime.of(16, 0));
        req.setReason("Turf maintenance");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> slotBlockService.createSlotBlock(req));
        assertTrue(ex.getMessage().contains("Facility is not active or available"));
    }

    @Test
    void testCreateSlotBlock_WhenRescheduledBookingConflicts_ThrowsIllegalStateException() {
        Facility facility = new Facility();
        facility.setStatus("ACTIVE");
        facility.setAvailability(true);

        PlayingArea playingArea = new PlayingArea();
        playingArea.setPlayingAreaId("pa-1");
        playingArea.setStatus("ACTIVE");
        playingArea.setFacility(facility);

        Slot slot = new Slot();
        slot.setSlotId("s-1");
        slot.setPlayingArea(playingArea);

        Booking booking = new Booking();
        booking.setSlot(slot);
        booking.setStatus(BookingStatus.RESCHEDULED);
        booking.setStartTime(LocalTime.of(14, 0));
        booking.setEndTime(LocalTime.of(15, 0));

        when(playingAreaRepository.findByIdForUpdate("pa-1")).thenReturn(Optional.of(playingArea));
        when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());
        when(bookingRepository.findByBookingDate(any())).thenReturn(List.of(booking));

        SlotBlockRequestDTO req = new SlotBlockRequestDTO();
        req.setPlayingAreaId("pa-1");
        req.setBlockDate(LocalDate.now().plusDays(2));
        req.setStartTime(LocalTime.of(14, 0));
        req.setEndTime(LocalTime.of(16, 0));
        req.setReason("Turf maintenance");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> slotBlockService.createSlotBlock(req));
        assertTrue(ex.getMessage().contains("An active booking exists during this time block"));
    }
}
