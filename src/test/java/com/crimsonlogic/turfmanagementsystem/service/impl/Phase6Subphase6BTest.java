package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.BookingRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.BookingResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.*;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.*;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class Phase6Subphase6BTest {

    @Mock
    private BookingRepository bookingRepository;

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

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService notificationService;

    @InjectMocks
    private BookingServiceImpl bookingService;

    private User authUser;
    private Player authPlayer;
    private Role playerRole;
    private UserRole userRole;
    private Facility testFacility;
    private PlayingArea testPlayingArea;

    @BeforeEach
    void setUp() {
        authUser = new User("usr-flex", "Flex Player", "flex.player@test.com", "9998887776", UserStatus.ACTIVE, "Pass@123");
        authPlayer = new Player("ply-flex", "Flex Player", "flex.player@test.com", "9998887776", UserStatus.ACTIVE, authUser, "Indiranagar", "INTERMEDIATE", "Football");

        playerRole = new Role("role-ply", "PLAYER");
        userRole = new UserRole("ur-flex", authUser, playerRole);
        userRole.setStatus(UserStatus.ACTIVE);

        CustomUserDetails userDetails = new CustomUserDetails(authUser, List.of(userRole));

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities()
        );
        SecurityContextHolder.getContext().setAuthentication(auth);

        testFacility = new Facility();
        testFacility.setFacilityId("FAC_TEST");
        testFacility.setName("Demo Sports Arena");
        testFacility.setStatus("ACTIVE");
        testFacility.setAvailability(true);
        testFacility.setCapacity(20);
        testFacility.setBasePrice(1200.0);
        testFacility.setOpeningTime(LocalTime.of(6, 0));
        testFacility.setClosingTime(LocalTime.of(23, 0));

        testPlayingArea = new PlayingArea();
        testPlayingArea.setPlayingAreaId("PA_TEST");
        testPlayingArea.setName("Main Pitch");
        testPlayingArea.setStatus("ACTIVE");
        testPlayingArea.setFacility(testFacility);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("P6-15 & P6-16: Flexible range booking with playingAreaId dynamically provisions slot and calculates duration-based price")
    void testFlexibleRangeBookingCreationSuccess() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalTime start = LocalTime.of(10, 0);
        LocalTime end = LocalTime.of(11, 30); // 1.5 hours

        BookingRequestDTO req = new BookingRequestDTO();
        req.setPlayerId("ply-flex");
        req.setPlayingAreaId("PA_TEST");
        req.setBookingDate(tomorrow);
        req.setStartTime(start);
        req.setEndTime(end);
        req.setNumberOfPlayers(10);
        req.setNeedCoach(false);
        req.setPrice(0.0);
        req.setDiscount(0.0);
        req.setTax(0.0);
        req.setTotalAmount(0.0);

        when(playerRepository.findById("ply-flex")).thenReturn(Optional.of(authPlayer));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        when(userRoleRepository.findByUserUserId("usr-flex")).thenReturn(List.of(userRole));
        when(playingAreaRepository.findByIdForUpdate("PA_TEST")).thenReturn(Optional.of(testPlayingArea));

        // No conflicting slot blocks
        when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                eq("PA_TEST"), eq(tomorrow), eq(end), eq(start)))
                .thenReturn(Collections.emptyList());

        // No conflicting bookings
        when(bookingRepository.findConflictingBookingsForUpdate(
                eq("PA_TEST"), eq(tomorrow), eq(start), eq(end), any()))
                .thenReturn(Collections.emptyList());

        // No existing slot, so a new Slot is provisioned and saved
        when(slotRepository.findByPlayingAreaPlayingAreaIdAndSlotDate("PA_TEST", tomorrow))
                .thenReturn(Collections.emptyList());
        Slot provisionedSlot = new Slot("SLT_PROVISIONED", testPlayingArea, tomorrow, start, end, "ACTIVE");
        when(slotRepository.save(any(Slot.class))).thenReturn(provisionedSlot);

        Booking savedBooking = new Booking();
        savedBooking.setBookingId("BKI_FLEX_01");
        savedBooking.setPlayer(authPlayer);
        savedBooking.setSlot(provisionedSlot);
        savedBooking.setBookingDate(tomorrow);
        savedBooking.setStartTime(start);
        savedBooking.setEndTime(end);
        savedBooking.setNumberOfPlayers(10);
        savedBooking.setPrice(1800.0); // 1.5 hrs * 1200 = 1800
        savedBooking.setDiscount(0.0);
        savedBooking.setTax(0.0);
        savedBooking.setTotalAmount(1800.0);
        savedBooking.setStatus(BookingStatus.PENDING);
        savedBooking.setNeedCoach(false);

        when(bookingRepository.save(any(Booking.class))).thenReturn(savedBooking);

        BookingResponseDTO response = bookingService.createBooking(req);

        assertNotNull(response);
        assertEquals("BKI_FLEX_01", response.getBookingId());
        assertEquals("SLT_PROVISIONED", response.getSlotId());
        assertEquals(1800.0, response.getTotalAmount(), "Price must authoritatively reflect 1.5 hrs * basePrice (1200)");
        assertEquals(BookingStatus.PENDING, response.getStatus());
        verify(slotRepository, times(1)).save(any(Slot.class));
    }

    @Test
    @DisplayName("P6-19: Flexible range booking is rejected if requested interval overlaps facility operating hours")
    void testBookingFailsOutsideOperatingHours() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalTime earlyStart = LocalTime.of(5, 0); // Before 06:00 opening
        LocalTime earlyEnd = LocalTime.of(7, 0);

        BookingRequestDTO req = new BookingRequestDTO();
        req.setPlayerId("ply-flex");
        req.setPlayingAreaId("PA_TEST");
        req.setBookingDate(tomorrow);
        req.setStartTime(earlyStart);
        req.setEndTime(earlyEnd);
        req.setNumberOfPlayers(5);
        req.setNeedCoach(false);
        req.setPrice(0.0);
        req.setDiscount(0.0);
        req.setTax(0.0);
        req.setTotalAmount(0.0);

        when(playerRepository.findById("ply-flex")).thenReturn(Optional.of(authPlayer));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        when(userRoleRepository.findByUserUserId("usr-flex")).thenReturn(List.of(userRole));
        when(playingAreaRepository.findByIdForUpdate("PA_TEST")).thenReturn(Optional.of(testPlayingArea));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(req));
        assertTrue(ex.getMessage().contains("operating hours"), "Should reject booking outside operating hours");
    }

    @Test
    @DisplayName("P6-19: Flexible range booking is rejected if requested interval overlaps an active SlotBlock")
    void testBookingFailsOnSlotBlockOverlap() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalTime start = LocalTime.of(14, 0);
        LocalTime end = LocalTime.of(15, 30);

        BookingRequestDTO req = new BookingRequestDTO();
        req.setPlayerId("ply-flex");
        req.setPlayingAreaId("PA_TEST");
        req.setBookingDate(tomorrow);
        req.setStartTime(start);
        req.setEndTime(end);
        req.setNumberOfPlayers(6);
        req.setNeedCoach(false);
        req.setPrice(0.0);
        req.setDiscount(0.0);
        req.setTax(0.0);
        req.setTotalAmount(0.0);

        when(playerRepository.findById("ply-flex")).thenReturn(Optional.of(authPlayer));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        when(userRoleRepository.findByUserUserId("usr-flex")).thenReturn(List.of(userRole));
        when(playingAreaRepository.findByIdForUpdate("PA_TEST")).thenReturn(Optional.of(testPlayingArea));

        SlotBlock activeBlock = new SlotBlock("SB_1", testPlayingArea, tomorrow, LocalTime.of(14, 0), LocalTime.of(16, 0), "Maintenance", "ACTIVE");
        when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                eq("PA_TEST"), eq(tomorrow), eq(end), eq(start)))
                .thenReturn(List.of(activeBlock));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> bookingService.createBooking(req));
        assertTrue(ex.getMessage().contains("maintenance block"), "Should reject booking on active slot block");
    }

    @Test
    @DisplayName("P6-19: Flexible range booking is rejected if requested interval overlaps an existing active booking")
    void testBookingFailsOnExistingBookingOverlap() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalTime start = LocalTime.of(17, 30);
        LocalTime end = LocalTime.of(19, 0);

        BookingRequestDTO req = new BookingRequestDTO();
        req.setPlayerId("ply-flex");
        req.setPlayingAreaId("PA_TEST");
        req.setBookingDate(tomorrow);
        req.setStartTime(start);
        req.setEndTime(end);
        req.setNumberOfPlayers(6);
        req.setNeedCoach(false);
        req.setPrice(0.0);
        req.setDiscount(0.0);
        req.setTax(0.0);
        req.setTotalAmount(0.0);

        when(playerRepository.findById("ply-flex")).thenReturn(Optional.of(authPlayer));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        when(userRoleRepository.findByUserUserId("usr-flex")).thenReturn(List.of(userRole));
        when(playingAreaRepository.findByIdForUpdate("PA_TEST")).thenReturn(Optional.of(testPlayingArea));

        when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                eq("PA_TEST"), eq(tomorrow), eq(end), eq(start)))
                .thenReturn(Collections.emptyList());

        Booking existing = new Booking();
        existing.setBookingId("BKI_EXISTING");
        existing.setStartTime(LocalTime.of(18, 0));
        existing.setEndTime(LocalTime.of(20, 0));
        existing.setStatus(BookingStatus.CONFIRMED);

        when(bookingRepository.findConflictingBookingsForUpdate(
                eq("PA_TEST"), eq(tomorrow), eq(start), eq(end), any()))
                .thenReturn(List.of(existing));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(req));
        assertTrue(ex.getMessage().contains("conflicts with an existing booking"), "Should reject booking on existing booking overlap");
    }

    @Test
    @DisplayName("P6-19: Flexible range booking is rejected if requested start time is in the past")
    void testBookingFailsWhenStartTimeIsInThePast() {
        LocalDate today = LocalDate.now();
        LocalTime pastStart = LocalTime.now().minusHours(2);
        LocalTime pastEnd = pastStart.plusHours(1);

        // If subtracting 2 hours rolled into previous day, use LocalTime.of(0, 1) or ensure before now
        if (pastStart.isAfter(LocalTime.now())) {
            pastStart = LocalTime.of(0, 0);
            pastEnd = LocalTime.of(1, 0);
        }

        BookingRequestDTO req = new BookingRequestDTO();
        req.setPlayerId("ply-flex");
        req.setPlayingAreaId("PA_TEST");
        req.setBookingDate(today);
        req.setStartTime(pastStart);
        req.setEndTime(pastEnd);
        req.setNumberOfPlayers(6);
        req.setNeedCoach(false);

        when(playerRepository.findById("ply-flex")).thenReturn(Optional.of(authPlayer));
        when(roleRepository.findByRoleName("PLAYER")).thenReturn(Optional.of(playerRole));
        when(userRoleRepository.findByUserUserId("usr-flex")).thenReturn(List.of(userRole));
        when(playingAreaRepository.findByIdForUpdate("PA_TEST")).thenReturn(Optional.of(testPlayingArea));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(req));
        assertTrue(ex.getMessage().contains("cannot be in the past"), "Should reject booking in the past");
    }
}
