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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * P3-56: Genuine Database Concurrency & Race-Condition Integration Test.
 *
 * Exercises the real BookingServiceImpl.createBooking() method against the live
 * MySQL database with true concurrent threads and real transactions.
 *
 * Verifies that:
 * 1. findByIdForUpdate() / PESSIMISTIC_WRITE locks the target slot row across database transactions.
 * 2. Exactly one concurrent booking attempt succeeds.
 * 3. All competing concurrent booking attempts are rejected with "Slot is already booked".
 * 4. The database contains exactly one active booking for the contended slot.
 *
 * NO AtomicBoolean or simulated concurrency is used.
 */
@SpringBootTest
public class BookingConcurrencyIntegrationTest {

    private static final Logger log = LoggerFactory.getLogger(BookingConcurrencyIntegrationTest.class);

    @Autowired
    private BookingServiceImpl bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private SlotRepository slotRepository;

    @Autowired
    private PlayingAreaRepository playingAreaRepository;

    @Autowired
    private FacilityRepository facilityRepository;

    @Autowired
    private TurfSportRepository turfSportRepository;

    @Autowired
    private SportRepository sportRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TurfOwnerRepository turfOwnerRepository;

    @Autowired
    private TurfManagerRepository turfManagerRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    private String testSlotId;
    private String testPlayerId;
    private LocalDate testDate;
    private LocalTime testStartTime;
    private LocalTime testEndTime;
    private CustomUserDetails authenticatedUserDetails;

    // Track test entity IDs for cleanup
    private final List<String> createdBookingIds = new ArrayList<>();
    private final List<String> createdSlotIds = new ArrayList<>();
    private String createdPlayingAreaId;
    private String createdTurfSportId;
    private String createdFacilityId;
    private String createdSportId;
    private String createdPlayerId;
    private String createdTurfOwnerId;
    private String createdTurfManagerId;
    private final List<String> createdUserRoleIds = new ArrayList<>();
    private final List<String> createdUserIds = new ArrayList<>();

    @BeforeEach
    void setUpFixture() {
        long ts = System.currentTimeMillis();
        testDate = LocalDate.now().plusDays(14);
        testStartTime = LocalTime.of(16, 0);
        testEndTime = LocalTime.of(17, 0);

        // 1. Ensure Roles
        Role playerRole = roleRepository.findByRoleName("PLAYER")
                .orElseGet(() -> roleRepository.save(new Role(null, "PLAYER")));
        Role ownerRole = roleRepository.findByRoleName("OWNER")
                .orElseGet(() -> roleRepository.save(new Role(null, "OWNER")));
        Role managerRole = roleRepository.findByRoleName("MANAGER")
                .orElseGet(() -> roleRepository.save(new Role(null, "MANAGER")));

        // 2. Create Users
        User playerUser = new User(null, "Concurrent Player", "conc_player_" + ts + "@test.com",
                "9" + String.format("%09d", Math.abs(new Random().nextInt(1000000000))),
                UserStatus.ACTIVE, "Pass@12345");
        playerUser = userRepository.save(playerUser);
        createdUserIds.add(playerUser.getUserId());

        UserRole playerUserRole = new UserRole(null, playerUser, playerRole);
        playerUserRole = userRoleRepository.save(playerUserRole);
        createdUserRoleIds.add(playerUserRole.getUserRoleId());

        User ownerUser = new User(null, "Concurrent Owner", "conc_owner_" + ts + "@test.com",
                "8" + String.format("%09d", Math.abs(new Random().nextInt(1000000000))),
                UserStatus.ACTIVE, "Pass@12345");
        ownerUser = userRepository.save(ownerUser);
        createdUserIds.add(ownerUser.getUserId());

        UserRole ownerUserRole = new UserRole(null, ownerUser, ownerRole);
        ownerUserRole = userRoleRepository.save(ownerUserRole);
        createdUserRoleIds.add(ownerUserRole.getUserRoleId());

        User managerUser = new User(null, "Concurrent Manager", "conc_mgr_" + ts + "@test.com",
                "7" + String.format("%09d", Math.abs(new Random().nextInt(1000000000))),
                UserStatus.ACTIVE, "Pass@12345");
        managerUser = userRepository.save(managerUser);
        createdUserIds.add(managerUser.getUserId());

        UserRole mgrUserRole = new UserRole(null, managerUser, managerRole);
        mgrUserRole = userRoleRepository.save(mgrUserRole);
        createdUserRoleIds.add(mgrUserRole.getUserRoleId());

        // 3. Create Player
        Player player = new Player(null, "Concurrent Player", playerUser.getEmail(),
                playerUser.getPhone(), UserStatus.ACTIVE, playerUser,
                "Downtown", "Advanced", "Football");
        player = playerRepository.save(player);
        createdPlayerId = player.getPlayerId();
        testPlayerId = player.getPlayerId();

        // 4. Create TurfOwner & TurfManager
        TurfOwner owner = new TurfOwner(null, "Concurrent Owner", ownerUser.getEmail(),
                ownerUser.getPhone(), UserStatus.ACTIVE, ownerUser);
        owner = turfOwnerRepository.save(owner);
        createdTurfOwnerId = owner.getTurfOwnerId();

        TurfManager manager = new TurfManager(null, "Concurrent Manager", managerUser.getEmail(),
                managerUser.getPhone(), UserStatus.ACTIVE, managerUser);
        manager = turfManagerRepository.save(manager);
        createdTurfManagerId = manager.getTurfManagerId();

        // 5. Create Sport & Facility
        Sport sport = new Sport(null, "ConcSport_" + ts, "Sport for concurrency test", "ACTIVE");
        sport = sportRepository.save(sport);
        createdSportId = sport.getSportId();

        Facility facility = new Facility(null, "Conc Turf " + ts, owner, manager,
                "Locality", "Address 123", "Locality", "City", "State",
                20, LocalTime.of(6, 0), LocalTime.of(23, 0),
                100.0, "Standard rules", 4.8, true, "ACTIVE");
        facility = facilityRepository.save(facility);
        createdFacilityId = facility.getFacilityId();

        TurfSport turfSport = new TurfSport(null, facility, sport, "ACTIVE");
        turfSport = turfSportRepository.save(turfSport);
        createdTurfSportId = turfSport.getTurfSportId();

        // 6. Create Playing Area & Single Valid Slot
        PlayingArea playingArea = new PlayingArea(null, facility, turfSport,
                "Pitch Alpha", "Full pitch", "ACTIVE");
        playingArea = playingAreaRepository.save(playingArea);
        createdPlayingAreaId = playingArea.getPlayingAreaId();

        Slot slot = new Slot(null, playingArea, testDate, testStartTime, testEndTime, "ACTIVE");
        slot = slotRepository.save(slot);
        createdSlotIds.add(slot.getSlotId());
        testSlotId = slot.getSlotId();

        // Authenticated user details with PLAYER role for the test player
        authenticatedUserDetails = new CustomUserDetails(playerUser, List.of(playerUserRole));
        Authentication auth = new UsernamePasswordAuthenticationToken(
                authenticatedUserDetails, null, authenticatedUserDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDownFixture() {
        SecurityContextHolder.clearContext();

        try {
            // Delete bookings first
            for (String bookingId : createdBookingIds) {
                try {
                    bookingRepository.deleteById(bookingId);
                } catch (Exception ignored) {}
            }
            // Delete slots
            for (String slotId : createdSlotIds) {
                try {
                    bookingRepository.findBySlotSlotId(slotId).forEach(b -> bookingRepository.deleteById(b.getBookingId()));
                    slotRepository.deleteById(slotId);
                } catch (Exception ignored) {}
            }
            // Delete playing area
            if (createdPlayingAreaId != null) {
                try {
                    playingAreaRepository.deleteById(createdPlayingAreaId);
                } catch (Exception ignored) {}
            }
            // Delete turf sport
            if (createdTurfSportId != null) {
                try {
                    turfSportRepository.deleteById(createdTurfSportId);
                } catch (Exception ignored) {}
            }
            // Delete facility
            if (createdFacilityId != null) {
                try {
                    facilityRepository.deleteById(createdFacilityId);
                } catch (Exception ignored) {}
            }
            // Delete sport
            if (createdSportId != null) {
                try {
                    sportRepository.deleteById(createdSportId);
                } catch (Exception ignored) {}
            }
            // Delete player
            if (createdPlayerId != null) {
                try {
                    playerRepository.deleteById(createdPlayerId);
                } catch (Exception ignored) {}
            }
            // Delete owner & manager
            if (createdTurfOwnerId != null) {
                try {
                    turfOwnerRepository.deleteById(createdTurfOwnerId);
                } catch (Exception ignored) {}
            }
            if (createdTurfManagerId != null) {
                try {
                    turfManagerRepository.deleteById(createdTurfManagerId);
                } catch (Exception ignored) {}
            }
            // Delete user roles
            for (String userRoleId : createdUserRoleIds) {
                try {
                    userRoleRepository.deleteById(userRoleId);
                } catch (Exception ignored) {}
            }
            // Delete users
            for (String userId : createdUserIds) {
                try {
                    userRepository.deleteById(userId);
                } catch (Exception ignored) {}
            }
        } catch (Exception e) {
            log.warn("Cleanup encountered non-critical error: {}", e.getMessage());
        }
    }

    @Test
    @DisplayName("P3-56: Real Database Concurrency - Multiple Contending Threads against Same Slot")
    void testRealDatabaseConcurrency_SingleSlotContention_ExactlyOneSucceeds() throws Exception {
        final int THREAD_COUNT = 5;
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);

        final CountDownLatch readyLatch = new CountDownLatch(THREAD_COUNT);
        final CountDownLatch startLatch = new CountDownLatch(1);

        final List<BookingResponseDTO> successfulBookings = Collections.synchronizedList(new ArrayList<>());
        final List<Throwable> failureExceptions = Collections.synchronizedList(new ArrayList<>());

        // Verify initial state: exactly zero bookings exist for this slot
        assertEquals(0, bookingRepository.findBySlotSlotId(testSlotId).size(),
                "Initial slot must have 0 bookings");

        for (int i = 0; i < THREAD_COUNT; i++) {
            final int threadIdx = i;
            executor.submit(() -> {
                // Set authenticated security context for this specific thread
                Authentication auth = new UsernamePasswordAuthenticationToken(
                        authenticatedUserDetails, null, authenticatedUserDetails.getAuthorities());
                SecurityContext context = new SecurityContextImpl(auth);
                SecurityContextHolder.setContext(context);

                BookingRequestDTO requestDTO = new BookingRequestDTO();
                requestDTO.setPlayerId(testPlayerId);
                requestDTO.setSlotId(testSlotId);
                requestDTO.setBookingDate(testDate);
                requestDTO.setStartTime(testStartTime);
                requestDTO.setEndTime(testEndTime);
                requestDTO.setNumberOfPlayers(4);
                requestDTO.setPrice(100.0);
                requestDTO.setDiscount(0.0);
                requestDTO.setTax(0.0);
                requestDTO.setTotalAmount(100.0);
                requestDTO.setNeedCoach(false);

                readyLatch.countDown();
                try {
                    // Block until the start latch is fired, releasing all contending threads simultaneously
                    startLatch.await();

                    log.info("Thread {} contending for slot {}", threadIdx, testSlotId);
                    BookingResponseDTO response = bookingService.createBooking(requestDTO);
                    successfulBookings.add(response);
                    createdBookingIds.add(response.getBookingId());
                    log.info("Thread {} booking SUCCEEDED with ID {}", threadIdx, response.getBookingId());
                } catch (Throwable t) {
                    failureExceptions.add(t);
                    log.info("Thread {} booking REJECTED with: {} - {}", threadIdx, t.getClass().getSimpleName(), t.getMessage());
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
        }

        // Wait for all threads to align at the starting gate
        boolean allReady = readyLatch.await(10, TimeUnit.SECONDS);
        assertTrue(allReady, "All contending threads must be ready within 10 seconds");

        // Fire the starting gun - all threads contend against the real database simultaneously
        startLatch.countDown();

        executor.shutdown();
        boolean terminated = executor.awaitTermination(30, TimeUnit.SECONDS);
        assertTrue(terminated, "All concurrent execution tasks must complete within 30 seconds");

        // 1. Verify exactly one booking succeeded
        assertEquals(1, successfulBookings.size(),
                "EXACTLY ONE concurrent booking must succeed under real pessimistic write lock contention");

        // 2. Verify all other threads were rejected
        assertEquals(THREAD_COUNT - 1, failureExceptions.size(),
                "ALL competing attempts (" + (THREAD_COUNT - 1) + ") must be rejected");

        // 3. Verify that the rejections are due to already booked / locking semantics
        for (Throwable failure : failureExceptions) {
            String msg = failure.getMessage();
            boolean isExpectedRejection = failure instanceof IllegalArgumentException
                    && msg != null && msg.contains("Slot is already booked");
            boolean isLockTimeout = failure.getClass().getName().contains("Lock")
                    || failure.getClass().getName().contains("Concurrency");
            assertTrue(isExpectedRejection || isLockTimeout,
                    "Competing attempt must fail with 'Slot is already booked' or lock contention error, got: "
                            + failure.getClass().getName() + " - " + msg);
        }

        // 4. Verify authoritative database state directly via repository
        List<Booking> databaseBookings = bookingRepository.findBySlotSlotId(testSlotId);
        assertEquals(1, databaseBookings.size(),
                "Database must contain EXACTLY ONE active booking row for the contended slot");
        assertEquals(BookingStatus.PENDING, databaseBookings.get(0).getStatus(),
                "The persisted booking must be in PENDING status");
        assertEquals(successfulBookings.get(0).getBookingId(), databaseBookings.get(0).getBookingId(),
                "The database booking ID must match the successful thread's booking response ID");
    }
}
