package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.BookingRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.BookingResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRoleRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IBookingService;
import com.crimsonlogic.turfmanagementsystem.repository.RoleRepository;
import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;
import com.crimsonlogic.turfmanagementsystem.entity.TurfSport;
import com.crimsonlogic.turfmanagementsystem.entity.SlotBlock;
import com.crimsonlogic.turfmanagementsystem.repository.SlotBlockRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;

@Service
@Transactional
public class BookingServiceImpl implements IBookingService {

	private final BookingRepository bookingRepository;
	private final PlayerRepository playerRepository;
	private final SlotRepository slotRepository;
	private final UserRoleRepository userRoleRepository;
	private final RoleRepository roleRepository;
	private final SlotBlockRepository slotBlockRepository;
	private final com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService notificationService;
    private final com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository;
    private final com.crimsonlogic.turfmanagementsystem.repository.PlayingAreaRepository playingAreaRepository;
    private final com.crimsonlogic.turfmanagementsystem.repository.BookingPlayerRepository bookingPlayerRepository;

    @Value("${booking.hold.minutes:1}")
    private long bookingHoldMinutes;

	public BookingServiceImpl(
	        BookingRepository bookingRepository,
	        PlayerRepository playerRepository,
	        SlotRepository slotRepository,
	        UserRoleRepository userRoleRepository,
	        RoleRepository roleRepository,
	        SlotBlockRepository slotBlockRepository,
	        com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService notificationService,
	        com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository,
            com.crimsonlogic.turfmanagementsystem.repository.PlayingAreaRepository playingAreaRepository,
            com.crimsonlogic.turfmanagementsystem.repository.BookingPlayerRepository bookingPlayerRepository) {

	    this.bookingRepository = bookingRepository;
	    this.playerRepository = playerRepository;
	    this.slotRepository = slotRepository;
	    this.userRoleRepository = userRoleRepository;
	    this.roleRepository = roleRepository;
	    this.slotBlockRepository = slotBlockRepository;
	    this.notificationService = notificationService;
	    this.auditLogRepository = auditLogRepository;
        this.playingAreaRepository = playingAreaRepository;
        this.bookingPlayerRepository = bookingPlayerRepository;
	}

    @Override
    public BookingResponseDTO createBooking(BookingRequestDTO requestDTO) {

        Player player = playerRepository
                .findById(requestDTO.getPlayerId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Player not found with ID: "
                                        + requestDTO.getPlayerId()));

        verifyPlayerIdentityForCreate(player.getPlayerId());

        validatePlayer(player);

        PlayingArea playingArea;
        Slot slot = null;
        LocalDate bookingDate = requestDTO.getBookingDate();
        LocalTime startTime = requestDTO.getStartTime();
        LocalTime endTime = requestDTO.getEndTime();

        if (requestDTO.getSlotId() != null && !requestDTO.getSlotId().isBlank()) {
            slot = slotRepository
                    .findByIdForUpdate(requestDTO.getSlotId())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Slot not found with ID: "
                                            + requestDTO.getSlotId()));

            playingArea = slot.getPlayingArea();
            playingAreaRepository.findByIdForUpdate(playingArea.getPlayingAreaId())
                    .orElseThrow(() -> new IllegalArgumentException("Playing area not found"));

            validateSlot(slot);

            if (bookingDate == null) {
                bookingDate = slot.getSlotDate();
            }
            if (startTime == null) {
                startTime = slot.getStartTime();
            }
            if (endTime == null) {
                endTime = slot.getEndTime();
            }
        } else if (requestDTO.getPlayingAreaId() != null && !requestDTO.getPlayingAreaId().isBlank()) {
            playingArea = playingAreaRepository.findByIdForUpdate(requestDTO.getPlayingAreaId())
                    .orElseThrow(() -> new IllegalArgumentException("Playing area not found with ID: " + requestDTO.getPlayingAreaId()));
        } else {
            throw new IllegalArgumentException("Either slot ID or playing area ID must be provided");
        }

        if (!"ACTIVE".equalsIgnoreCase(playingArea.getStatus())) {
            throw new IllegalArgumentException("Playing area is not active");
        }

        Facility facility = playingArea.getFacility();
        if (facility == null || !"ACTIVE".equalsIgnoreCase(facility.getStatus()) || Boolean.FALSE.equals(facility.getAvailability())) {
            throw new IllegalStateException("Facility is not active or available for booking");
        }

        if (bookingDate == null) {
            throw new IllegalArgumentException("Booking date is required");
        }
        if (bookingDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Booking date cannot be in the past");
        }
        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException("Start time and end time are required");
        }
        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("Start time must be before end time");
        }
        LocalDateTime requestedStartDateTime = LocalDateTime.of(bookingDate, startTime);
        if (requestedStartDateTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Booking date and start time cannot be in the past");
        }
        if (startTime.isBefore(facility.getOpeningTime()) || endTime.isAfter(facility.getClosingTime())) {
            throw new IllegalArgumentException("Selected time range must be within facility operating hours ("
                    + facility.getOpeningTime() + " - " + facility.getClosingTime() + ")");
        }

        if (requestDTO.getNumberOfPlayers() == null || requestDTO.getNumberOfPlayers() < 1) {
            throw new IllegalArgumentException("Number of players must be at least 1");
        }
        if (facility.getCapacity() != null && requestDTO.getNumberOfPlayers() > facility.getCapacity()) {
            throw new IllegalArgumentException("Number of players cannot exceed venue capacity (" + facility.getCapacity() + ")");
        }

        // Validate SlotBlock interval overlap
        List<SlotBlock> blocks = slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                playingArea.getPlayingAreaId(),
                bookingDate,
                endTime,
                startTime);

        boolean activeBlockExists = blocks.stream()
                .anyMatch(block -> "ACTIVE".equalsIgnoreCase(block.getStatus()));

        if (activeBlockExists) {
            throw new IllegalStateException("Selected time range conflicts with an active maintenance block");
        }

        // Validate Booking interval overlap
        // Expire stale PENDING holds for this time window before checking conflicts (1-minute hold rule)
        expireStalePendingHolds(playingArea.getPlayingAreaId(), bookingDate, startTime, endTime);

        List<BookingStatus> activeStatuses = List.of(
                BookingStatus.PENDING,
                BookingStatus.CONFIRMED,
                BookingStatus.RESCHEDULED,
                BookingStatus.COMPLETED);

        List<Booking> conflictingBookings = bookingRepository.findConflictingBookingsForUpdate(
                playingArea.getPlayingAreaId(),
                bookingDate,
                startTime,
                endTime,
                activeStatuses);

        // Only non-expired PENDING bookings (or non-pending active statuses) block the slot.
        // Legacy PENDING bookings with no holdExpiresAt are treated as active for backward compatibility.
        // If the only blocking conflict is the same player's own active PENDING hold for the same window,
        // return it idempotently (prevents false "conflict" on duplicate/immediate re-submit).
        LocalDateTime nowForConflict = LocalDateTime.now();
        final LocalDate requestedDate = bookingDate;
        final LocalTime requestedStart = startTime;
        final LocalTime requestedEnd = endTime;
        final String requestedPlayingAreaId = playingArea.getPlayingAreaId();

        java.util.List<Booking> activeConflicts = conflictingBookings.stream().filter(b -> {
            if (b.getStatus() != BookingStatus.PENDING) {
                return true;
            }
            return b.getHoldExpiresAt() == null || b.getHoldExpiresAt().isAfter(nowForConflict);
        }).collect(java.util.stream.Collectors.toList());

        if (!activeConflicts.isEmpty()) {
            boolean allOwnActivePendingHoldForSameWindow = activeConflicts.stream().allMatch(b ->
                    b.getStatus() == BookingStatus.PENDING
                            && b.getPlayer() != null
                            && player.getPlayerId().equals(b.getPlayer().getPlayerId())
                            && b.getHoldExpiresAt() != null
                            && b.getHoldExpiresAt().isAfter(nowForConflict)
                            && requestedDate.equals(b.getBookingDate())
                            && requestedStart.equals(b.getStartTime())
                            && requestedEnd.equals(b.getEndTime())
                            && b.getSlot() != null
                            && b.getSlot().getPlayingArea() != null
                            && requestedPlayingAreaId.equals(b.getSlot().getPlayingArea().getPlayingAreaId()));

            if (allOwnActivePendingHoldForSameWindow) {
                return mapToResponseDTO(activeConflicts.get(0));
            }

            throw new IllegalArgumentException("Selected time range conflicts with an existing booking");
        }

        if (slot != null) {
            LocalDateTime nowSlotCheck = LocalDateTime.now();
            List<Booking> slotBookings = bookingRepository.findBySlotSlotIdAndStatusInForUpdate(slot.getSlotId(), activeStatuses);
            boolean slotAlreadyBooked = slotBookings.stream().anyMatch(b -> {
                if (b.getStatus() != BookingStatus.PENDING) return true;
                return b.getHoldExpiresAt() == null || b.getHoldExpiresAt().isAfter(nowSlotCheck);
            });
            if (slotAlreadyBooked) {
                throw new IllegalArgumentException("Slot is already booked");
            }
        } else {
            // Dynamically resolve or provision active Slot to preserve mandatory Booking -> Slot FK
            final LocalTime finalStart = startTime;
            final LocalTime finalEnd = endTime;
            List<Slot> existingSlots = slotRepository
                    .findByPlayingAreaPlayingAreaIdAndSlotDate(playingArea.getPlayingAreaId(), bookingDate)
                    .stream()
                    .filter(s -> s.getStartTime().equals(finalStart) && s.getEndTime().equals(finalEnd) && "ACTIVE".equalsIgnoreCase(s.getStatus()))
                    .toList();

            if (!existingSlots.isEmpty()) {
                slot = existingSlots.get(0);
            } else {
                Slot newSlot = new Slot();
                newSlot.setPlayingArea(playingArea);
                newSlot.setSlotDate(bookingDate);
                newSlot.setStartTime(startTime);
                newSlot.setEndTime(endTime);
                newSlot.setStatus("ACTIVE");
                slot = slotRepository.save(newSlot);
            }
        }

        // Authoritative duration-based pricing
        long durationMinutes = java.time.Duration.between(startTime, endTime).toMinutes();
        double durationHours = durationMinutes / 60.0;
        Double basePrice = facility.getBasePrice() != null ? facility.getBasePrice() : 0.0;
        double authoritativePrice = Math.round((basePrice * durationHours) * 100.0) / 100.0;

        Booking booking = new Booking();

        booking.setPlayer(player);
        booking.setSlot(slot);
        booking.setBookingDate(bookingDate);
        booking.setStartTime(startTime);
        booking.setEndTime(endTime);

        booking.setNumberOfPlayers(requestDTO.getNumberOfPlayers());
        booking.setPrice(authoritativePrice);
        booking.setDiscount(0.0);
        booking.setTax(0.0);
        booking.setTotalAmount(authoritativePrice);

        booking.setStatus(BookingStatus.PENDING);
        booking.setNeedCoach(Boolean.TRUE.equals(requestDTO.getNeedCoach()));
        booking.setCoach(null);

        LocalDateTime now = LocalDateTime.now();

        booking.setCreatedAt(now);
        booking.setUpdatedAt(now);
        // Hold the slot for the configured payment window; auto-releases if unpaid.
        booking.setHoldExpiresAt(now.plusMinutes(bookingHoldMinutes));

        Booking savedBooking = bookingRepository.save(booking);

        com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO notification =
                new com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO();
        notification.setUserId(savedBooking.getPlayer().getUser().getUserId());
        notification.setTitle("Booking held - complete payment");
        notification.setMessage("Your slot on " + savedBooking.getBookingDate() + " ("
                + savedBooking.getStartTime() + " - " + savedBooking.getEndTime()
                + ") is held until " + savedBooking.getHoldExpiresAt()
                + ". Complete payment before the hold expires.");
        notification.setType("BOOKING_PENDING");
        notificationService.createNotification(notification);

        return mapToResponseDTO(savedBooking);
    }

    @Override
    public BookingResponseDTO getBookingById(String bookingId) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found with ID: " + bookingId));

        verifyBookingReadAccess(booking);
        booking = expireIfHoldElapsed(booking);

        return mapToResponseDTO(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponseDTO> getAllBookings() {

        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (!isAdmin) {
            throw new AccessDeniedException("Only administrators can access all bookings globally.");
        }

        return bookingRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponseDTO> getBookingsByPlayer(
            String playerId) {

        verifyPlayerAccess(playerId);

        return bookingRepository
                .findByPlayerPlayerId(playerId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponseDTO> getBookingsBySlot(
            String slotId) {

        List<Booking> bookings = bookingRepository.findBySlotSlotId(slotId);
        
        return bookings.stream()
                .filter(this::hasBookingReadAccess)
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponseDTO> getBookingsByDate(
            String date) {

        LocalDate bookingDate;

        try {
            bookingDate = LocalDate.parse(date);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Invalid date format. Use yyyy-MM-dd");
        }

        return bookingRepository
                .findByBookingDate(bookingDate)
                .stream()
                .filter(this::hasBookingReadAccess)
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponseDTO> getBookingsByStatus(
            String status) {

        BookingStatus bookingStatus;

        try {
            bookingStatus =
                    BookingStatus.valueOf(status.toUpperCase());
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Invalid booking status: " + status);
        }

        return bookingRepository
                .findByStatus(bookingStatus)
                .stream()
                .filter(this::hasBookingReadAccess)
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    public BookingResponseDTO updateBooking(
            String bookingId,
            BookingRequestDTO requestDTO) {

        Booking booking = bookingRepository.findByBookingIdForUpdate(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found with ID: "
                                        + bookingId));

        verifyBookingMutationAccess(booking);

        if (!booking.getPlayer()
                .getPlayerId()
                .equals(requestDTO.getPlayerId())) {

            throw new IllegalArgumentException(
                    "Player cannot be changed for an existing booking");
        }

        if (!booking.getSlot()
                .getSlotId()
                .equals(requestDTO.getSlotId())) {

            throw new IllegalArgumentException(
                    "Slot cannot be changed for an existing booking");
        }

        Player player = playerRepository
                .findById(requestDTO.getPlayerId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Player not found with ID: "
                                        + requestDTO.getPlayerId()));

        validatePlayer(player);

        Slot slot = slotRepository
                .findById(requestDTO.getSlotId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Slot not found with ID: "
                                        + requestDTO.getSlotId()));

        validateSlot(slot);

        validateBookingSlotDetails(requestDTO, slot);

        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED || booking.getStatus() == BookingStatus.NO_SHOW) {
            throw new IllegalArgumentException("Cannot update a terminal booking");
        }

        long activePlayers = bookingPlayerRepository.findByBookingBookingId(bookingId).stream()
                .filter(bp -> "ACTIVE".equalsIgnoreCase(bp.getStatus()))
                .count();
        if (requestDTO.getNumberOfPlayers() < activePlayers) {
            throw new IllegalArgumentException(
                    "Number of players cannot be less than current active participants: " + activePlayers);
        }

        booking.setNumberOfPlayers(
                requestDTO.getNumberOfPlayers());

        // Removing client-supplied price/discount/tax to ensure server authoritative pricing.
        // Price should not be updated since slot and facility remain the same.

        booking.setUpdatedAt(LocalDateTime.now());

        return mapToResponseDTO(
                bookingRepository.save(booking));
    }


    public BookingResponseDTO completeBooking(String bookingId) {
        Booking booking = bookingRepository.findByBookingIdForUpdate(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Booking not found"));

        verifyBookingMutationAccess(booking);

        if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.RESCHEDULED) {
            throw new IllegalArgumentException("Only confirmed or rescheduled bookings can be marked as completed");
        }

        BookingStatus previousCompletedStatus = booking.getStatus();
        booking.setStatus(BookingStatus.COMPLETED);
        booking.setUpdatedAt(LocalDateTime.now());
        Booking savedBooking = bookingRepository.save(booking);

        com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO notif = new com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO();
        notif.setUserId(savedBooking.getPlayer().getUser().getUserId());
        notif.setTitle("Booking Completed");
        notif.setMessage("Your booking on " + savedBooking.getBookingDate() + " has been completed.");
        notif.setType("BOOKING_COMPLETED");
        notificationService.createNotification(notif);
        
        logAudit("BOOKING", savedBooking.getBookingId(), "COMPLETED", previousCompletedStatus.name(), BookingStatus.COMPLETED.name());

        return mapToResponseDTO(savedBooking);
    }

    @Override
    public BookingResponseDTO noShowBooking(String bookingId) {
        Booking booking = bookingRepository.findByBookingIdForUpdate(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Booking not found"));

        verifyBookingMutationAccess(booking);

        if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.RESCHEDULED) {
            throw new IllegalArgumentException("Only confirmed or rescheduled bookings can be marked as no-show");
        }

        BookingStatus previousNoShowStatus = booking.getStatus();
        booking.setStatus(BookingStatus.NO_SHOW);
        booking.setUpdatedAt(LocalDateTime.now());
        Booking savedBooking = bookingRepository.save(booking);

        com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO notif = new com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO();
        notif.setUserId(savedBooking.getPlayer().getUser().getUserId());
        notif.setTitle("Booking No-Show");
        notif.setMessage("Your booking on " + savedBooking.getBookingDate() + " has been marked as a no-show.");
        notif.setType("BOOKING_NOSHOW");
        notificationService.createNotification(notif);
        
        logAudit("BOOKING", savedBooking.getBookingId(), "NO_SHOW", previousNoShowStatus.name(), BookingStatus.NO_SHOW.name());

        return mapToResponseDTO(savedBooking);
    }

    private void validatePlayer(Player player) {

        if (player.getStatus() != UserStatus.ACTIVE) {

            throw new IllegalArgumentException(
                    "Player must be ACTIVE");
        }

        if (!hasActivePlayerRole(player.getPlayerId())) {

            throw new IllegalArgumentException(
                    "Player does not have an active PLAYER role");
        }
    }

    private boolean hasActivePlayerRole(String playerId) {

        Player player = playerRepository.findById(playerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Player not found with ID: " + playerId));

        String userId = player.getUser().getUserId();

        return roleRepository.findByRoleName("PLAYER")
                .map(role ->
                        userRoleRepository
                                .findByUserUserId(userId)
                                .stream()
                                .anyMatch(userRole ->
                                        userRole.getRole()
                                                .getRoleId()
                                                .equals(role.getRoleId())
                                                && userRole.getStatus()
                                                == UserStatus.ACTIVE))
                .orElse(false);
    }

    private void validateSlot(Slot slot) {

        if (!"ACTIVE".equalsIgnoreCase(slot.getStatus())) {

            throw new IllegalArgumentException(
                    "Slot must be ACTIVE");
        }

        if (!"ACTIVE".equalsIgnoreCase(
                slot.getPlayingArea().getStatus())) {

            throw new IllegalArgumentException(
                    "Playing area must be ACTIVE");
        }
    }

    private void validateBookingSlotDetails(
            BookingRequestDTO requestDTO,
            Slot slot) {

        if (!requestDTO.getBookingDate()
                .equals(slot.getSlotDate())) {

            throw new IllegalArgumentException(
                    "Booking date must match slot date");
        }

        if (!requestDTO.getStartTime()
                .equals(slot.getStartTime())
                ||
            !requestDTO.getEndTime()
                .equals(slot.getEndTime())) {

            throw new IllegalArgumentException(
                    "Booking time must match slot time");
        }
    }

    private BookingResponseDTO mapToResponseDTO(
            Booking booking) {

        BookingResponseDTO response = new BookingResponseDTO();

        response.setBookingId(booking.getBookingId());

        response.setPlayerId(
                booking.getPlayer().getPlayerId());

        response.setSlotId(
                booking.getSlot().getSlotId());

        response.setBookingDate(
                booking.getBookingDate());

        response.setStartTime(
                booking.getStartTime());

        response.setEndTime(
                booking.getEndTime());

        response.setNumberOfPlayers(
                booking.getNumberOfPlayers());

        response.setPrice(
                booking.getPrice());

        response.setDiscount(
                booking.getDiscount());

        response.setTax(
                booking.getTax());

        response.setTotalAmount(
                booking.getTotalAmount());

        response.setStatus(
                booking.getStatus());

        response.setCreatedAt(
                booking.getCreatedAt());

        response.setUpdatedAt(
                booking.getUpdatedAt());

        response.setHoldExpiresAt(
                booking.getHoldExpiresAt());

        response.setNeedCoach(
                booking.getNeedCoach());

        if (booking.getCoach() != null) {
            response.setCoachId(
                    booking.getCoach().getCoachId());
        }

        if (booking.getSlot() != null && booking.getSlot().getPlayingArea() != null) {
            PlayingArea pa = booking.getSlot().getPlayingArea();
            response.setPlayingAreaId(pa.getPlayingAreaId());
            response.setPlayingAreaName(pa.getName());
            if (pa.getFacility() != null) {
                response.setFacilityId(pa.getFacility().getFacilityId());
                response.setFacilityName(pa.getFacility().getName());
            }
            if (pa.getTurfSport() != null && pa.getTurfSport().getSport() != null) {
                response.setSportId(pa.getTurfSport().getSport().getSportId());
                response.setSportName(pa.getTurfSport().getSport().getName());
            }
        }

        return response;
    }

    /**
     * Releases stale PENDING bookings (hold expired, no successful payment) so the slot becomes available.
     * This enforces the 1-minute post-booking payment hold.
     */
    private int expireStalePendingHolds(String playingAreaId, LocalDate bookingDate, LocalTime startTime, LocalTime endTime) {
        List<Booking> candidates = bookingRepository.findConflictingBookingsForUpdate(
                playingAreaId,
                bookingDate,
                startTime,
                endTime,
                List.of(BookingStatus.PENDING));

        LocalDateTime now = LocalDateTime.now();
        int expiredCount = 0;
        for (Booking b : candidates) {
            if (b.getHoldExpiresAt() != null && !b.getHoldExpiresAt().isAfter(now)) {
                boolean hasSuccessfulPayment = b.getPayments() != null && b.getPayments().stream()
                        .anyMatch(p -> p.getStatus() == com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus.SUCCESS);
                if (!hasSuccessfulPayment) {
                    b.setStatus(BookingStatus.CANCELLED);
                    b.setUpdatedAt(now);
                    bookingRepository.save(b);
                    logAudit("BOOKING", b.getBookingId(), "HOLD_EXPIRED", "PENDING", "CANCELLED");
                    expiredCount++;
                }
            }
        }
        return expiredCount;
    }

    /**
     * Expires a single pending booking if its hold window has passed and no payment succeeded.
     * Returns the refreshed booking (possibly cancelled).
     */
    private Booking expireIfHoldElapsed(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING || booking.getHoldExpiresAt() == null) {
            return booking;
        }
        LocalDateTime now = LocalDateTime.now();
        if (booking.getHoldExpiresAt().isAfter(now)) {
            return booking;
        }
        boolean hasSuccessfulPayment = booking.getPayments() != null && booking.getPayments().stream()
                .anyMatch(p -> p.getStatus() == com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus.SUCCESS);
        if (hasSuccessfulPayment) {
            return booking;
        }
        Booking locked = bookingRepository.findByBookingIdForUpdate(booking.getBookingId()).orElse(booking);
        if (locked.getStatus() == BookingStatus.PENDING) {
            boolean paid = locked.getPayments() != null && locked.getPayments().stream()
                    .anyMatch(p -> p.getStatus() == com.crimsonlogic.turfmanagementsystem.entity.enums.PaymentStatus.SUCCESS);
            if (!paid) {
                locked.setStatus(BookingStatus.CANCELLED);
                locked.setUpdatedAt(now);
                bookingRepository.save(locked);
                logAudit("BOOKING", locked.getBookingId(), "HOLD_EXPIRED", "PENDING", "CANCELLED");
                return locked;
            }
        }
        return locked;
    }

    @Override
    public BookingResponseDTO rescheduleBooking(
            String bookingId,
            String newSlotId) {
        com.crimsonlogic.turfmanagementsystem.dto.requestdtos.RescheduleBookingRequestDTO req =
                new com.crimsonlogic.turfmanagementsystem.dto.requestdtos.RescheduleBookingRequestDTO();
        req.setNewSlotId(newSlotId);
        return rescheduleBooking(bookingId, req);
    }

    @Override
    @Transactional
    public BookingResponseDTO rescheduleBooking(
            String bookingId,
            com.crimsonlogic.turfmanagementsystem.dto.requestdtos.RescheduleBookingRequestDTO requestDTO) {

        // 1. Lock the current booking
        Booking booking = bookingRepository
                .findByBookingIdForUpdate(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found with ID: "
                                        + bookingId));

        verifyBookingMutationAccess(booking);

        // 2. Validate current booking status
        if (booking.getStatus() == BookingStatus.CANCELLED
                || booking.getStatus() == BookingStatus.COMPLETED
                || booking.getStatus() == BookingStatus.NO_SHOW) {

            throw new IllegalArgumentException(
                    "Booking cannot be rescheduled in its current status: "
                            + booking.getStatus());
        }

        // 3. Booking must not have started
        LocalDateTime now = LocalDateTime.now();

        LocalDateTime currentStart =
                LocalDateTime.of(
                        booking.getBookingDate(),
                        booking.getStartTime());

        if (!currentStart.isAfter(now)) {

            throw new IllegalArgumentException(
                    "Booking cannot be rescheduled after its start time");
        }

        Slot newSlot;
        PlayingArea currentPlayingArea = booking.getSlot().getPlayingArea();

        if (requestDTO.getNewSlotId() != null && !requestDTO.getNewSlotId().isBlank()) {
            // 4. Find the target slot by slotId
            newSlot = slotRepository
                    .findByIdForUpdate(requestDTO.getNewSlotId())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "New slot not found with ID: "
                                            + requestDTO.getNewSlotId()));

            playingAreaRepository.findByIdForUpdate(newSlot.getPlayingArea().getPlayingAreaId())
                    .orElseThrow(() -> new IllegalArgumentException("Playing area not found"));

            // 5. Target slot must be ACTIVE
            validateSlot(newSlot);

            // 6. Target slot cannot be the current slot
            if (booking.getSlot()
                    .getSlotId()
                    .equals(newSlot.getSlotId())) {

                throw new IllegalArgumentException(
                        "New slot must be different from the current slot");
            }

            PlayingArea newPlayingArea = newSlot.getPlayingArea();

            // GUARDRAIL 2: Destination playing area must belong to the same facility and sport
            if (!currentPlayingArea.getFacility()
                    .getFacilityId()
                    .equals(newPlayingArea.getFacility()
                            .getFacilityId())) {

                throw new IllegalArgumentException(
                        "Booking can only be rescheduled within the same facility");
            }

            TurfSport currentTurfSport = currentPlayingArea.getTurfSport();
            TurfSport newTurfSport = newPlayingArea.getTurfSport();

            if (!currentTurfSport.getSport()
                    .getSportId()
                    .equals(newTurfSport.getSport()
                            .getSportId())) {

                throw new IllegalArgumentException(
                        "Booking can only be rescheduled within the same sport");
            }

            // GUARDRAIL 3: Target slot start datetime cannot be in the past
            LocalDateTime targetSlotStart = LocalDateTime.of(newSlot.getSlotDate(), newSlot.getStartTime());
            if (!targetSlotStart.isAfter(now)) {
                throw new IllegalArgumentException("Booking cannot be rescheduled to a past time");
            }

            // Facility ACTIVE and AVAILABLE
            if (!"ACTIVE".equalsIgnoreCase(newPlayingArea.getFacility().getStatus())) {
                throw new IllegalArgumentException("Facility must be ACTIVE");
            }

            if (!Boolean.TRUE.equals(newPlayingArea.getFacility().getAvailability())) {
                throw new IllegalArgumentException("Facility is currently unavailable");
            }

            Integer facilityCapacity = newPlayingArea.getFacility().getCapacity();
            if (booking.getNumberOfPlayers() > facilityCapacity) {
                throw new IllegalArgumentException("Number of players exceeds facility capacity");
            }

            // Maintenance block check
            List<SlotBlock> slotBlocks = slotBlockRepository
                    .findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                            newPlayingArea.getPlayingAreaId(),
                            newSlot.getSlotDate(),
                            newSlot.getEndTime(),
                            newSlot.getStartTime());

            boolean blocked = slotBlocks.stream()
                    .anyMatch(block -> "ACTIVE".equalsIgnoreCase(block.getStatus()));

            if (blocked) {
                throw new IllegalArgumentException("New slot is blocked for maintenance or other reasons");
            }

            if (bookingRepository.existsBySlotSlotIdAndStatusIn(
                    newSlot.getSlotId(),
                    List.of(
                            BookingStatus.PENDING,
                            BookingStatus.CONFIRMED,
                            BookingStatus.RESCHEDULED,
                            BookingStatus.COMPLETED))) {

                throw new IllegalArgumentException("New slot is already booked");
            }

        } else {
            // Flexible destination time range resolution (6B & 6E)
            LocalDate destDate = requestDTO.getBookingDate();
            LocalTime destStart = requestDTO.getStartTime();
            LocalTime destEnd = requestDTO.getEndTime();

            if (destDate == null || destStart == null || destEnd == null) {
                throw new IllegalArgumentException("Destination slot or date and time range must be specified");
            }

            if (!destEnd.isAfter(destStart)) {
                throw new IllegalArgumentException("End time must be after start time");
            }

            // GUARDRAIL 3: PAST-TIME VALIDATION
            LocalDateTime destStartDateTime = LocalDateTime.of(destDate, destStart);
            if (!destStartDateTime.isAfter(now)) {
                throw new IllegalArgumentException("Booking cannot be rescheduled to a past time");
            }

            String targetPlayingAreaId = requestDTO.getPlayingAreaId();
            if (targetPlayingAreaId == null || targetPlayingAreaId.isBlank()) {
                targetPlayingAreaId = currentPlayingArea.getPlayingAreaId();
            }

            PlayingArea newPlayingArea = playingAreaRepository.findByIdForUpdate(targetPlayingAreaId)
                    .orElseThrow(() -> new IllegalArgumentException("Playing area not found"));

            // GUARDRAIL 2: RESCHEDULE BUSINESS-CONTEXT VALIDATION
            if (!currentPlayingArea.getFacility().getFacilityId().equals(newPlayingArea.getFacility().getFacilityId())) {
                throw new IllegalArgumentException("Booking can only be rescheduled within the same facility");
            }

            TurfSport currentTurfSport = currentPlayingArea.getTurfSport();
            TurfSport newTurfSport = newPlayingArea.getTurfSport();

            if (!currentTurfSport.getSport().getSportId().equals(newTurfSport.getSport().getSportId())) {
                throw new IllegalArgumentException("Booking can only be rescheduled within the same sport");
            }

            Facility facility = newPlayingArea.getFacility();
            if (!"ACTIVE".equalsIgnoreCase(facility.getStatus())) {
                throw new IllegalArgumentException("Facility must be ACTIVE");
            }

            if (!Boolean.TRUE.equals(facility.getAvailability())) {
                throw new IllegalArgumentException("Facility is currently unavailable");
            }

            if (facility.getOpeningTime() != null && facility.getClosingTime() != null) {
                if (destStart.isBefore(facility.getOpeningTime()) || destEnd.isAfter(facility.getClosingTime())) {
                    throw new IllegalArgumentException("Selected time range is outside facility operating hours");
                }
            }

            // Maintenance block check
            List<SlotBlock> slotBlocks = slotBlockRepository
                    .findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                            newPlayingArea.getPlayingAreaId(),
                            destDate,
                            destEnd,
                            destStart);

            boolean blocked = slotBlocks.stream()
                    .anyMatch(block -> "ACTIVE".equalsIgnoreCase(block.getStatus()));

            if (blocked) {
                throw new IllegalArgumentException("Selected time range is blocked for maintenance or other reasons");
            }

            // Validate booking overlap (excluding current booking being rescheduled!)
            // Expire stale pending holds in the destination window first
            expireStalePendingHolds(newPlayingArea.getPlayingAreaId(), destDate, destStart, destEnd);

            List<BookingStatus> activeStatuses = List.of(
                    BookingStatus.PENDING,
                    BookingStatus.CONFIRMED,
                    BookingStatus.RESCHEDULED,
                    BookingStatus.COMPLETED);

            LocalDateTime nowForConflict = LocalDateTime.now();
            List<Booking> conflicts = bookingRepository.findConflictingBookingsForUpdate(
                    newPlayingArea.getPlayingAreaId(),
                    destDate,
                    destStart,
                    destEnd,
                    activeStatuses)
                    .stream()
                    .filter(b -> !b.getBookingId().equals(booking.getBookingId()))
                    .filter(b -> b.getStatus() != BookingStatus.PENDING
                            || b.getHoldExpiresAt() == null
                            || b.getHoldExpiresAt().isAfter(nowForConflict))
                    .toList();

            if (!conflicts.isEmpty()) {
                throw new IllegalArgumentException("Selected time range conflicts with an existing booking");
            }

            // Dynamically resolve or provision active Slot
            final LocalTime finalStart = destStart;
            final LocalTime finalEnd = destEnd;
            List<Slot> existingSlots = slotRepository
                    .findByPlayingAreaPlayingAreaIdAndSlotDate(newPlayingArea.getPlayingAreaId(), destDate)
                    .stream()
                    .filter(s -> s.getStartTime().equals(finalStart) && s.getEndTime().equals(finalEnd) && "ACTIVE".equalsIgnoreCase(s.getStatus()))
                    .toList();

            if (!existingSlots.isEmpty()) {
                newSlot = existingSlots.get(0);
            } else {
                Slot s = new Slot();
                s.setPlayingArea(newPlayingArea);
                s.setSlotDate(destDate);
                s.setStartTime(destStart);
                s.setEndTime(destEnd);
                s.setStatus("ACTIVE");
                newSlot = slotRepository.save(s);
            }
        }

        // Cannot reschedule to the exact same schedule
        if (booking.getBookingDate().equals(newSlot.getSlotDate())
                && booking.getStartTime().equals(newSlot.getStartTime())
                && booking.getEndTime().equals(newSlot.getEndTime())) {

            throw new IllegalArgumentException("New schedule must be different from the current schedule");
        }

        // Move booking to the new slot
        String oldSlotId = booking.getSlot() != null ? booking.getSlot().getSlotId() : null;
        booking.setSlot(newSlot);
        booking.setBookingDate(newSlot.getSlotDate());
        booking.setStartTime(newSlot.getStartTime());
        booking.setEndTime(newSlot.getEndTime());

        // Update status
        booking.setStatus(BookingStatus.RESCHEDULED);
        booking.setUpdatedAt(LocalDateTime.now());

        Booking savedBooking = bookingRepository.save(booking);

        com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO notif =
                new com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO();
        notif.setUserId(savedBooking.getPlayer().getUser().getUserId());
        notif.setTitle("Booking Rescheduled");
        notif.setMessage("Your booking has been rescheduled to " + savedBooking.getBookingDate() + " (" + savedBooking.getStartTime() + " - " + savedBooking.getEndTime() + ")");
        notif.setType("BOOKING_RESCHEDULED");
        notificationService.createNotification(notif);

        logAudit("BOOKING", savedBooking.getBookingId(), "RESCHEDULED", oldSlotId, newSlot.getSlotId());

        return mapToResponseDTO(savedBooking);
    }

    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("Unable to verify user identity.");
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private void verifyBookingReadAccess(Booking booking) {
        if (!hasBookingReadAccess(booking)) {
            throw new AccessDeniedException("You do not have permission to access this booking.");
        }
    }

    private boolean hasBookingReadAccess(Booking booking) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return true;

        String currentUserId = userDetails.getUser().getUserId();

        boolean isPlayer = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PLAYER"));
        if (isPlayer) {
            if (booking.getPlayer().getUser().getUserId().equals(currentUserId)) {
                return true;
            }
        }

        boolean isOwner = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OWNER"));
        if (isOwner) {
            Facility facility = booking.getSlot().getPlayingArea().getFacility();
            if (facility.getOwner() != null && facility.getOwner().getUser().getUserId().equals(currentUserId)) {
                return true;
            }
        }

        boolean isManager = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));
        if (isManager) {
            Facility facility = booking.getSlot().getPlayingArea().getFacility();
            if (facility.getManager() != null && facility.getManager().getUser().getUserId().equals(currentUserId)) {
                return true;
            }
        }

        return false;
    }

    private void logAudit(String entityName, String entityId, String action, String details) {
        logAudit(entityName, entityId, action, null, details);
    }

    private void logAudit(String entityName, String entityId, String action, String oldValue, String newValue) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        com.crimsonlogic.turfmanagementsystem.entity.User actor = null;
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails) {
            actor = ((CustomUserDetails) auth.getPrincipal()).getUser();
        }
        com.crimsonlogic.turfmanagementsystem.entity.AuditLog log = new com.crimsonlogic.turfmanagementsystem.entity.AuditLog();
        log.setEntityType(entityName);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setOldValue(oldValue);
        log.setNewValue(newValue);
        if (actor != null) {
            log.setPerformedBy(actor);
        }
        log.setTimestamp(java.time.LocalDateTime.now());
        auditLogRepository.save(log);
    }

    private void verifyBookingMutationAccess(Booking booking) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return;

        String currentUserId = userDetails.getUser().getUserId();

        boolean isPlayer = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PLAYER"));
        if (isPlayer) {
            if (booking.getPlayer().getUser().getUserId().equals(currentUserId)) {
                return;
            }
        }

        throw new AccessDeniedException("You do not have permission to modify this booking.");
    }

    private void verifyPlayerIdentityForCreate(String requestedPlayerId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return;

        boolean isPlayer = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PLAYER"));
        if (isPlayer) {
            Player player = playerRepository.findById(requestedPlayerId)
                .orElseThrow(() -> new IllegalArgumentException("Player not found with ID: " + requestedPlayerId));
            if (!player.getUser().getUserId().equals(userDetails.getUser().getUserId())) {
                throw new AccessDeniedException("You can only create a booking for yourself.");
            }
            return;
        }

        throw new AccessDeniedException("You do not have permission to create this booking.");
    }

    private void verifyPlayerAccess(String requestedPlayerId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return;

        boolean isPlayer = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PLAYER"));
        if (!isPlayer) {
            throw new AccessDeniedException("Only players can access player bookings.");
        }

        Player player = playerRepository.findById(requestedPlayerId)
            .orElseThrow(() -> new IllegalArgumentException("Player not found with ID: " + requestedPlayerId));
            
        if (player.getUser().getUserId().equals(userDetails.getUser().getUserId())) {
            return;
        }

        throw new AccessDeniedException("You do not have permission to access this player's bookings.");
    }
}