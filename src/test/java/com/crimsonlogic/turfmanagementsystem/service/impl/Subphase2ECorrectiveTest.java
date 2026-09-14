package com.crimsonlogic.turfmanagementsystem.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.ReviewRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.ReviewResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;
import com.crimsonlogic.turfmanagementsystem.entity.Review;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.ReviewRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;

@ExtendWith(MockitoExtension.class)
class Subphase2ECorrectiveTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private FacilityRepository facilityRepository;

    @Mock
    private BookingRepository bookingRepository;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    private User mockUser1;
    private User mockUser2;
    private Player mockPlayer1;
    private Player mockPlayer2;
    private Facility mockFacility;
    private PlayingArea mockPlayingArea;
    private Slot mockSlot;
    private Booking mockBooking;
    private CustomUserDetails mockUserDetails1;
    private CustomUserDetails mockUserDetailsAdmin;

    @BeforeEach
    void setUp() {
        mockUser1 = new User();
        mockUser1.setUserId("USR-001");
        mockUser1.setEmail("player1@example.com");

        Role playerRole = new Role("ROL-001", "ROLE_PLAYER");
        UserRole userRole1 = new UserRole();
        userRole1.setUser(mockUser1);
        userRole1.setRole(playerRole);
        userRole1.setStatus(UserStatus.ACTIVE);
        mockUserDetails1 = new CustomUserDetails(mockUser1, List.of(userRole1));

        mockPlayer1 = new Player();
        mockPlayer1.setPlayerId("PLY-001");
        mockPlayer1.setUser(mockUser1);
        mockPlayer1.setName("Player One");

        mockUser2 = new User();
        mockUser2.setUserId("USR-002");
        mockUser2.setEmail("player2@example.com");
        mockPlayer2 = new Player();
        mockPlayer2.setPlayerId("PLY-002");
        mockPlayer2.setUser(mockUser2);
        mockPlayer2.setName("Player Two");

        Role adminRole = new Role("ROL-002", "ROLE_ADMIN");
        UserRole adminUserRole = new UserRole();
        adminUserRole.setUser(mockUser1);
        adminUserRole.setRole(adminRole);
        adminUserRole.setStatus(UserStatus.ACTIVE);
        mockUserDetailsAdmin = new CustomUserDetails(mockUser1, List.of(adminUserRole));

        mockFacility = new Facility();
        mockFacility.setFacilityId("FAC-001");
        mockFacility.setName("Premier Arena");
        mockFacility.setRating(0.0);

        mockPlayingArea = new PlayingArea();
        mockPlayingArea.setPlayingAreaId("PLA-001");
        mockPlayingArea.setFacility(mockFacility);

        mockSlot = new Slot();
        mockSlot.setSlotId("SLT-001");
        mockSlot.setPlayingArea(mockPlayingArea);

        mockBooking = new Booking();
        mockBooking.setBookingId("BKG-001");
        mockBooking.setPlayer(mockPlayer1);
        mockBooking.setSlot(mockSlot);
        mockBooking.setStatus(BookingStatus.COMPLETED);
        mockBooking.setBookingDate(LocalDate.now());
        mockBooking.setStartTime(LocalTime.of(10, 0));
        mockBooking.setEndTime(LocalTime.of(11, 0));

        setAuthenticatedUser(mockUserDetails1);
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
    // P2-29: REVIEW ELIGIBILITY
    // =========================================================================

    @Test
    void testCreateReview_ValidCompletedBooking_Succeeds() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");
        requestDTO.setRating(5);
        requestDTO.setComment("Excellent turf and lighting!");

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(facilityRepository.findById("FAC-001")).thenReturn(Optional.of(mockFacility));
        when(bookingRepository.findById("BKG-001")).thenReturn(Optional.of(mockBooking));
        when(reviewRepository.existsByBookingBookingId("BKG-001")).thenReturn(false);
        when(reviewRepository.saveAndFlush(any(Review.class))).thenAnswer(inv -> {
            Review r = inv.getArgument(0);
            r.setReviewId("REV-001");
            return r;
        });
        when(reviewRepository.findAverageRatingByFacilityId("FAC-001")).thenReturn(5.0);

        ReviewResponseDTO response = reviewService.createReview(requestDTO);

        assertNotNull(response);
        assertEquals("PLY-001", response.getPlayerId());
        assertEquals("FAC-001", response.getFacilityId());
        assertEquals("BKG-001", response.getBookingId());
        assertEquals(5, response.getRating());
        assertEquals("Excellent turf and lighting!", response.getComment());
        verify(facilityRepository).save(argThat(f -> f.getRating().equals(5.0)));
    }

    @Test
    void testCreateReview_WrongPlayerSuppliedInRequest_ThrowsAccessDeniedException() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-002"); // authenticated user is USR-001 / PLY-001
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");
        requestDTO.setRating(4);

        when(playerRepository.findById("PLY-002")).thenReturn(Optional.of(mockPlayer2));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> reviewService.createReview(requestDTO));
        assertTrue(ex.getMessage().contains("Authenticated user does not match"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void testCreateReview_BookingBelongsToAnotherPlayer_ThrowsIllegalArgumentException() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");
        requestDTO.setRating(4);

        // Change booking owner to Player 2
        mockBooking.setPlayer(mockPlayer2);

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(facilityRepository.findById("FAC-001")).thenReturn(Optional.of(mockFacility));
        when(bookingRepository.findById("BKG-001")).thenReturn(Optional.of(mockBooking));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> reviewService.createReview(requestDTO));
        assertTrue(ex.getMessage().contains("Booking does not belong to the specified player"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void testCreateReview_BookingNotCompleted_ThrowsIllegalArgumentException() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");
        requestDTO.setRating(5);

        for (BookingStatus nonCompletedStatus : List.of(
                BookingStatus.PENDING,
                BookingStatus.CONFIRMED,
                BookingStatus.CANCELLED,
                BookingStatus.NO_SHOW,
                BookingStatus.RESCHEDULED)) {

            mockBooking.setStatus(nonCompletedStatus);
            when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
            when(facilityRepository.findById("FAC-001")).thenReturn(Optional.of(mockFacility));
            when(bookingRepository.findById("BKG-001")).thenReturn(Optional.of(mockBooking));

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> reviewService.createReview(requestDTO));
            assertTrue(ex.getMessage().contains("Review can only be submitted for a completed booking"));
        }
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void testCreateReview_UnrelatedFacility_ThrowsIllegalArgumentException() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-999"); // Unrelated facility
        requestDTO.setBookingId("BKG-001");
        requestDTO.setRating(4);

        Facility unrelatedFacility = new Facility();
        unrelatedFacility.setFacilityId("FAC-999");

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(facilityRepository.findById("FAC-999")).thenReturn(Optional.of(unrelatedFacility));
        when(bookingRepository.findById("BKG-001")).thenReturn(Optional.of(mockBooking));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> reviewService.createReview(requestDTO));
        assertTrue(ex.getMessage().contains("Booking does not belong to the specified facility"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void testCreateReview_NonexistentBooking_ThrowsIllegalArgumentException() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-NONEXISTENT");
        requestDTO.setRating(4);

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(facilityRepository.findById("FAC-001")).thenReturn(Optional.of(mockFacility));
        when(bookingRepository.findById("BKG-NONEXISTENT")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> reviewService.createReview(requestDTO));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void testCreateReview_UnauthenticatedUser_ThrowsAccessDeniedException() {
        SecurityContextHolder.clearContext(); // No authentication

        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");
        requestDTO.setRating(5);

        assertThrows(AccessDeniedException.class,
                () -> reviewService.createReview(requestDTO));
    }

    // =========================================================================
    // P2-30: REVIEW UNIQUENESS
    // =========================================================================

    @Test
    void testCreateReview_DuplicateReviewCheck_ThrowsIllegalArgumentException() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");
        requestDTO.setRating(4);

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(facilityRepository.findById("FAC-001")).thenReturn(Optional.of(mockFacility));
        when(bookingRepository.findById("BKG-001")).thenReturn(Optional.of(mockBooking));
        when(reviewRepository.existsByBookingBookingId("BKG-001")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> reviewService.createReview(requestDTO));
        assertTrue(ex.getMessage().contains("A review already exists for this booking"));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void testCreateReview_ConcurrentUniqueConstraintViolation_HandledGracefully() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");
        requestDTO.setRating(4);

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(facilityRepository.findById("FAC-001")).thenReturn(Optional.of(mockFacility));
        when(bookingRepository.findById("BKG-001")).thenReturn(Optional.of(mockBooking));
        when(reviewRepository.existsByBookingBookingId("BKG-001")).thenReturn(false);
        // Simulate race condition where exists check passes but database unique constraint uk_review_booking fires
        when(reviewRepository.saveAndFlush(any(Review.class))).thenThrow(
                new DataIntegrityViolationException("Duplicate entry 'BKG-001' for key 'uk_review_booking'"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> reviewService.createReview(requestDTO));
        assertTrue(ex.getMessage().contains("A review already exists for this booking"));
    }

    @Test
    void testUpdateReview_UnauthorizedUser_ThrowsAccessDeniedException() {
        Review existingReview = new Review("REV-001", mockPlayer2, mockFacility, mockBooking,
                4, "Good", LocalDateTime.now(), LocalDateTime.now());

        when(reviewRepository.findById("REV-001")).thenReturn(Optional.of(existingReview));

        ReviewRequestDTO updateDTO = new ReviewRequestDTO();
        updateDTO.setPlayerId("PLY-002");
        updateDTO.setFacilityId("FAC-001");
        updateDTO.setBookingId("BKG-001");
        updateDTO.setRating(5);

        // Authenticated user is USR-001 (mockPlayer1), review belongs to mockPlayer2 (USR-002)
        assertThrows(AccessDeniedException.class,
                () -> reviewService.updateReview("REV-001", updateDTO));
    }

    @Test
    void testUpdateReview_CannotChangeImmutableBookingPlayerOrFacility() {
        Review existingReview = new Review("REV-001", mockPlayer1, mockFacility, mockBooking,
                4, "Good", LocalDateTime.now(), LocalDateTime.now());
        when(reviewRepository.findById("REV-001")).thenReturn(Optional.of(existingReview));

        // 1. Attempt to change bookingId
        ReviewRequestDTO changeBookingDTO = new ReviewRequestDTO();
        changeBookingDTO.setPlayerId("PLY-001");
        changeBookingDTO.setFacilityId("FAC-001");
        changeBookingDTO.setBookingId("BKG-DIFFERENT");
        changeBookingDTO.setRating(5);

        IllegalArgumentException ex1 = assertThrows(IllegalArgumentException.class,
                () -> reviewService.updateReview("REV-001", changeBookingDTO));
        assertTrue(ex1.getMessage().contains("Booking cannot be changed"));

        // 2. Attempt to change playerId
        ReviewRequestDTO changePlayerDTO = new ReviewRequestDTO();
        changePlayerDTO.setPlayerId("PLY-DIFFERENT");
        changePlayerDTO.setFacilityId("FAC-001");
        changePlayerDTO.setBookingId("BKG-001");
        changePlayerDTO.setRating(5);

        IllegalArgumentException ex2 = assertThrows(IllegalArgumentException.class,
                () -> reviewService.updateReview("REV-001", changePlayerDTO));
        assertTrue(ex2.getMessage().contains("Player cannot be changed"));

        // 3. Attempt to change facilityId
        ReviewRequestDTO changeFacilityDTO = new ReviewRequestDTO();
        changeFacilityDTO.setPlayerId("PLY-001");
        changeFacilityDTO.setFacilityId("FAC-DIFFERENT");
        changeFacilityDTO.setBookingId("BKG-001");
        changeFacilityDTO.setRating(5);

        IllegalArgumentException ex3 = assertThrows(IllegalArgumentException.class,
                () -> reviewService.updateReview("REV-001", changeFacilityDTO));
        assertTrue(ex3.getMessage().contains("Facility cannot be changed"));
    }

    @Test
    void testDeleteReview_OwnerOrAdminSucceeds_UnauthorizedFails() {
        Review review = new Review("REV-001", mockPlayer1, mockFacility, mockBooking,
                4, "Good", LocalDateTime.now(), LocalDateTime.now());
        when(reviewRepository.findById("REV-001")).thenReturn(Optional.of(review));

        // 1. Non-owner (Player 2) attempting to delete Player 1's review
        setAuthenticatedUser(new CustomUserDetails(mockUser2, List.of()));
        assertThrows(AccessDeniedException.class,
                () -> reviewService.deleteReview("REV-001"));

        // 2. Owner (Player 1) deleting their own review
        setAuthenticatedUser(mockUserDetails1);
        when(reviewRepository.findAverageRatingByFacilityId("FAC-001")).thenReturn(null);
        reviewService.deleteReview("REV-001");
        verify(reviewRepository).delete(review);
        verify(reviewRepository).flush();
        verify(facilityRepository).save(argThat(f -> f.getRating().equals(0.0)));

        // 3. Admin deleting review
        setAuthenticatedUser(mockUserDetailsAdmin);
        reviewService.deleteReview("REV-001");
        verify(reviewRepository, times(2)).delete(review);
    }

    // =========================================================================
    // P2-31: RATING INTEGRITY
    // =========================================================================

    @Test
    void testRatingBoundaryValidation_CreateReview() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");

        // Invalid ratings: null, 0, 6, -1
        for (Integer invalidRating : new Integer[]{null, 0, 6, -1, 100}) {
            requestDTO.setRating(invalidRating);
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> reviewService.createReview(requestDTO));
            assertTrue(ex.getMessage().contains("Rating must be between 1 and 5"));
        }

        // Valid boundaries: 1 and 5
        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(facilityRepository.findById("FAC-001")).thenReturn(Optional.of(mockFacility));
        when(bookingRepository.findById("BKG-001")).thenReturn(Optional.of(mockBooking));
        when(reviewRepository.existsByBookingBookingId("BKG-001")).thenReturn(false);
        when(reviewRepository.saveAndFlush(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        requestDTO.setRating(1);
        ReviewResponseDTO res1 = reviewService.createReview(requestDTO);
        assertEquals(1, res1.getRating());

        requestDTO.setRating(5);
        ReviewResponseDTO res5 = reviewService.createReview(requestDTO);
        assertEquals(5, res5.getRating());
    }

    @Test
    void testRatingBoundaryValidation_UpdateReview() {
        Review existingReview = new Review("REV-001", mockPlayer1, mockFacility, mockBooking,
                3, "Good", LocalDateTime.now(), LocalDateTime.now());

        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");

        // Invalid ratings: null, 0, 6, -1
        for (Integer invalidRating : new Integer[]{null, 0, 6, -1}) {
            requestDTO.setRating(invalidRating);
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> reviewService.updateReview("REV-001", requestDTO));
            assertTrue(ex.getMessage().contains("Rating must be between 1 and 5"));
        }
    }

    @Test
    void testCommentWhitespaceHandling() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");
        requestDTO.setRating(4);
        requestDTO.setComment("   \t  \n  "); // Whitespace only

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(facilityRepository.findById("FAC-001")).thenReturn(Optional.of(mockFacility));
        when(bookingRepository.findById("BKG-001")).thenReturn(Optional.of(mockBooking));
        when(reviewRepository.existsByBookingBookingId("BKG-001")).thenReturn(false);
        when(reviewRepository.saveAndFlush(any(Review.class))).thenAnswer(inv -> {
            Review r = inv.getArgument(0);
            assertNull(r.getComment(), "Whitespace-only comment should be normalized to null");
            return r;
        });

        ReviewResponseDTO response = reviewService.createReview(requestDTO);
        assertNull(response.getComment());
    }

    // =========================================================================
    // P2-32: RATING AGGREGATION
    // =========================================================================

    @Test
    void testAggregateRating_FirstReview_CalculatesCorrectAverage() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");
        requestDTO.setRating(4);

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(facilityRepository.findById("FAC-001")).thenReturn(Optional.of(mockFacility));
        when(bookingRepository.findById("BKG-001")).thenReturn(Optional.of(mockBooking));
        when(reviewRepository.existsByBookingBookingId("BKG-001")).thenReturn(false);
        when(reviewRepository.saveAndFlush(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        // DB aggregate query calculates average = 4.0
        when(reviewRepository.findAverageRatingByFacilityId("FAC-001")).thenReturn(4.0);

        reviewService.createReview(requestDTO);

        verify(facilityRepository).save(argThat(f -> f.getRating().equals(4.0)));
    }

    @Test
    void testAggregateRating_MultipleReviews_CalculatesRoundedAverage() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");
        requestDTO.setRating(4);

        when(playerRepository.findById("PLY-001")).thenReturn(Optional.of(mockPlayer1));
        when(facilityRepository.findById("FAC-001")).thenReturn(Optional.of(mockFacility));
        when(bookingRepository.findById("BKG-001")).thenReturn(Optional.of(mockBooking));
        when(reviewRepository.existsByBookingBookingId("BKG-001")).thenReturn(false);
        when(reviewRepository.saveAndFlush(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        // Persisted reviews: 5, 4, 4 -> sum = 13 / 3 = 4.33333333...
        when(reviewRepository.findAverageRatingByFacilityId("FAC-001")).thenReturn(4.33333333);

        reviewService.createReview(requestDTO);

        // Rounded to 2 decimal places: 4.33
        verify(facilityRepository).save(argThat(f -> f.getRating().equals(4.33)));
    }

    @Test
    void testAggregateRating_UpdateReview_RecalculatesAverage() {
        Review existingReview = new Review("REV-001", mockPlayer1, mockFacility, mockBooking,
                2, "Initial rating", LocalDateTime.now(), LocalDateTime.now());
        when(reviewRepository.findById("REV-001")).thenReturn(Optional.of(existingReview));
        when(reviewRepository.saveAndFlush(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        // Rating updated from 2 to 5 -> new average is 4.75
        when(reviewRepository.findAverageRatingByFacilityId("FAC-001")).thenReturn(4.75);

        ReviewRequestDTO updateDTO = new ReviewRequestDTO();
        updateDTO.setPlayerId("PLY-001");
        updateDTO.setFacilityId("FAC-001");
        updateDTO.setBookingId("BKG-001");
        updateDTO.setRating(5);
        updateDTO.setComment("Updated rating after turf repairs");

        reviewService.updateReview("REV-001", updateDTO);

        verify(facilityRepository).save(argThat(f -> f.getRating().equals(4.75)));
    }

    @Test
    void testAggregateRating_DeleteLastReview_ResetsFacilityRatingToZero() {
        Review existingReview = new Review("REV-001", mockPlayer1, mockFacility, mockBooking,
                5, "Sole review", LocalDateTime.now(), LocalDateTime.now());
        when(reviewRepository.findById("REV-001")).thenReturn(Optional.of(existingReview));

        // When all reviews for the facility are deleted, AVG query returns null
        when(reviewRepository.findAverageRatingByFacilityId("FAC-001")).thenReturn(null);

        reviewService.deleteReview("REV-001");

        verify(reviewRepository).delete(existingReview);
        verify(reviewRepository).flush();
        verify(facilityRepository).save(argThat(f -> f.getRating().equals(0.0)));
    }

    @Test
    void testAggregateRating_RejectedReview_LeavesAggregateUnchanged() {
        ReviewRequestDTO requestDTO = new ReviewRequestDTO();
        requestDTO.setPlayerId("PLY-001");
        requestDTO.setFacilityId("FAC-001");
        requestDTO.setBookingId("BKG-001");
        requestDTO.setRating(0); // Rejected rating

        assertThrows(IllegalArgumentException.class,
                () -> reviewService.createReview(requestDTO));

        // Verify facilityRepository.save was never called
        verify(facilityRepository, never()).save(any());
    }
}
