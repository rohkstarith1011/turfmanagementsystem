package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.SlotRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.SlotResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.SlotBlock;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.repository.PlayingAreaRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotBlockRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ISlotService;

@Service
@Transactional
public class SlotServiceImpl implements ISlotService {

    private final SlotRepository slotRepository;
    private final PlayingAreaRepository playingAreaRepository;
    private final SlotBlockRepository slotBlockRepository;
    private final com.crimsonlogic.turfmanagementsystem.repository.BookingRepository bookingRepository;

    public SlotServiceImpl(
            SlotRepository slotRepository,
            PlayingAreaRepository playingAreaRepository,
            SlotBlockRepository slotBlockRepository,
            com.crimsonlogic.turfmanagementsystem.repository.BookingRepository bookingRepository) {

        this.slotRepository = slotRepository;
        this.playingAreaRepository = playingAreaRepository;
        this.slotBlockRepository = slotBlockRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    public SlotResponseDTO createSlot(SlotRequestDTO requestDTO) {

        PlayingArea playingArea = getActivePlayingArea(
                requestDTO.getPlayingAreaId());

        verifySlotMutationAccess(playingArea);

        validateSlotDate(requestDTO.getSlotDate());
        validateTime(requestDTO.getStartTime(), requestDTO.getEndTime());

        Facility facility = getActiveFacility(playingArea);

        validateOperatingHours(
                requestDTO.getStartTime(),
                requestDTO.getEndTime(),
                facility);

        validateSlotOverlap(
                requestDTO.getPlayingAreaId(),
                requestDTO.getSlotDate(),
                requestDTO.getStartTime(),
                requestDTO.getEndTime(),
                null);

        validateSlotBlockOverlap(
                requestDTO.getPlayingAreaId(),
                requestDTO.getSlotDate(),
                requestDTO.getStartTime(),
                requestDTO.getEndTime());

        Slot slot = new Slot();

        slot.setPlayingArea(playingArea);
        slot.setSlotDate(requestDTO.getSlotDate());
        slot.setStartTime(requestDTO.getStartTime());
        slot.setEndTime(requestDTO.getEndTime());
        slot.setStatus("ACTIVE");

        return mapToResponseDTO(slotRepository.save(slot));
    }

    @Override
    @Transactional(readOnly = true)
    public SlotResponseDTO getSlotById(String slotId) {

        Slot slot = slotRepository.findById(slotId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Slot not found"));

        verifyResourceReadAccess(slot.getPlayingArea().getFacility(), slot.getStatus());

        return mapToResponseDTO(slot);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SlotResponseDTO> getAllSlots() {

        verifyAdminAccess();

        return slotRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SlotResponseDTO> getSlotsByPlayingArea(
            String playingAreaId) {

        PlayingArea playingArea = playingAreaRepository.findById(playingAreaId)
                .orElseThrow(() -> new IllegalArgumentException("Playing area not found"));
        verifyResourceReadAccess(playingArea.getFacility(), "ACTIVE");

        boolean hasAccess = isOwnerOrManagerOrAdmin(playingArea.getFacility());

        return slotRepository
                .findByPlayingAreaPlayingAreaId(playingAreaId)
                .stream()
                .filter(s -> hasAccess || "ACTIVE".equalsIgnoreCase(s.getStatus()))
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SlotResponseDTO> getSlotsByDate(LocalDate slotDate) {

        verifyAdminAccess();

        return slotRepository.findBySlotDate(slotDate)
                .stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SlotResponseDTO> getSlotsByPlayingAreaAndDate(
            String playingAreaId,
            LocalDate slotDate) {

        PlayingArea playingArea = playingAreaRepository.findById(playingAreaId)
                .orElseThrow(() -> new IllegalArgumentException("Playing area not found"));
        verifyResourceReadAccess(playingArea.getFacility(), "ACTIVE");

        boolean hasAccess = isOwnerOrManagerOrAdmin(playingArea.getFacility());

        return slotRepository
                .findByPlayingAreaPlayingAreaIdAndSlotDate(
                        playingAreaId,
                        slotDate)
                .stream()
                .filter(s -> hasAccess || "ACTIVE".equalsIgnoreCase(s.getStatus()))
                .map(this::mapToLiveResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public SlotResponseDTO updateSlot(
            String slotId,
            SlotRequestDTO requestDTO) {

        Slot slot = slotRepository.findByIdForUpdate(slotId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Slot not found"));

        PlayingArea playingArea = playingAreaRepository
                .findByIdForUpdate(requestDTO.getPlayingAreaId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Playing area not found"));

        if (!slot.getPlayingArea()
                .getPlayingAreaId()
                .equals(playingArea.getPlayingAreaId())) {

            throw new IllegalArgumentException(
                    "Playing area cannot be changed");
        }

        validateActivePlayingArea(playingArea);

        verifySlotMutationAccess(playingArea);

        validateSlotDate(requestDTO.getSlotDate());
        validateTime(requestDTO.getStartTime(), requestDTO.getEndTime());

        Facility facility = getActiveFacility(playingArea);

        validateOperatingHours(
                requestDTO.getStartTime(),
                requestDTO.getEndTime(),
                facility);

        validateSlotOverlap(
                playingArea.getPlayingAreaId(),
                requestDTO.getSlotDate(),
                requestDTO.getStartTime(),
                requestDTO.getEndTime(),
                slotId);

        validateSlotBlockOverlap(
                playingArea.getPlayingAreaId(),
                requestDTO.getSlotDate(),
                requestDTO.getStartTime(),
                requestDTO.getEndTime());

        if (!slot.getSlotDate().equals(requestDTO.getSlotDate()) ||
            !slot.getStartTime().equals(requestDTO.getStartTime()) ||
            !slot.getEndTime().equals(requestDTO.getEndTime())) {
            
            boolean hasActiveBooking = bookingRepository.findBySlotSlotId(slotId).stream()
                .anyMatch(b -> List.of(com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.PENDING,
                                       com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.CONFIRMED,
                                       com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.RESCHEDULED,
                                       com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.COMPLETED).contains(b.getStatus()));
            
            if (hasActiveBooking) {
                throw new IllegalArgumentException("Cannot change date/time of a slot that has an active booking");
            }
        }

        slot.setSlotDate(requestDTO.getSlotDate());
        slot.setStartTime(requestDTO.getStartTime());
        slot.setEndTime(requestDTO.getEndTime());

        if ("INACTIVE".equalsIgnoreCase(slot.getStatus())) {
            slot.setStatus("ACTIVE");
        }

        return mapToResponseDTO(slotRepository.save(slot));
    }

    @Override
    public void deactivateSlot(String slotId) {

        Slot slot = slotRepository.findByIdForUpdate(slotId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Slot not found"));

        PlayingArea playingArea = playingAreaRepository
                .findByIdForUpdate(slot.getPlayingArea().getPlayingAreaId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Playing area not found"));

        Facility facility = playingArea.getFacility();
        if (facility == null || !"ACTIVE".equalsIgnoreCase(facility.getStatus()) || Boolean.FALSE.equals(facility.getAvailability())) {
            throw new IllegalStateException("Cannot deactivate slot for an inactive or unavailable facility");
        }

        verifySlotMutationAccess(playingArea);

        if ("INACTIVE".equalsIgnoreCase(slot.getStatus())) {
            throw new IllegalArgumentException(
                    "Slot is already inactive");
        }

        boolean hasActiveBooking = bookingRepository.findBySlotSlotId(slotId).stream()
            .anyMatch(b -> List.of(com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.PENDING,
                                   com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.CONFIRMED,
                                   com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.RESCHEDULED,
                                   com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.COMPLETED).contains(b.getStatus()));
        
        if (hasActiveBooking) {
            throw new IllegalStateException("Cannot deactivate a slot that has an active booking");
        }

        slot.setStatus("INACTIVE");

        slotRepository.save(slot);
    }

    private PlayingArea getActivePlayingArea(String playingAreaId) {

        PlayingArea playingArea = playingAreaRepository
                .findByIdForUpdate(playingAreaId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Playing area not found"));

        validateActivePlayingArea(playingArea);

        return playingArea;
    }

    private void validateActivePlayingArea(PlayingArea playingArea) {

        if (!"ACTIVE".equalsIgnoreCase(playingArea.getStatus())) {
            throw new IllegalArgumentException(
                    "Playing area is inactive");
        }
    }

    private Facility getActiveFacility(PlayingArea playingArea) {

        Facility facility = playingArea.getFacility();

        if (facility == null) {
            throw new IllegalArgumentException(
                    "Facility not found for playing area");
        }

        if (!"ACTIVE".equalsIgnoreCase(facility.getStatus()) || Boolean.FALSE.equals(facility.getAvailability())) {
            throw new IllegalArgumentException(
                    "Facility is inactive or unavailable");
        }

        return facility;
    }

    private void validateSlotDate(LocalDate slotDate) {

        if (slotDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Slot date cannot be in the past");
        }
    }

    private void validateTime(
            LocalTime startTime,
            LocalTime endTime) {

        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException(
                    "Start time must be before end time");
        }
    }

    private void validateOperatingHours(
            LocalTime startTime,
            LocalTime endTime,
            Facility facility) {

        if (startTime.isBefore(facility.getOpeningTime())
                || endTime.isAfter(facility.getClosingTime())) {

            throw new IllegalArgumentException(
                    "Slot time must be within facility operating hours");
        }
    }

    private void validateSlotOverlap(
            String playingAreaId,
            LocalDate slotDate,
            LocalTime startTime,
            LocalTime endTime,
            String currentSlotId) {

        List<Slot> overlappingSlots =
                slotRepository
                        .findByPlayingAreaPlayingAreaIdAndSlotDateAndStartTimeLessThanAndEndTimeGreaterThan(
                                playingAreaId,
                                slotDate,
                                endTime,
                                startTime);

        boolean overlapExists = overlappingSlots
                .stream()
                .anyMatch(existingSlot ->
                        "ACTIVE".equalsIgnoreCase(existingSlot.getStatus())
                        && (currentSlotId == null
                        || !existingSlot.getSlotId()
                                .equals(currentSlotId)));

        if (overlapExists) {
            throw new IllegalArgumentException(
                    "Slot overlaps with an existing active slot");
        }
    }

    private void validateSlotBlockOverlap(
            String playingAreaId,
            LocalDate slotDate,
            LocalTime startTime,
            LocalTime endTime) {

        List<SlotBlock> overlappingBlocks =
                slotBlockRepository
                        .findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                                playingAreaId,
                                slotDate,
                                endTime,
                                startTime);

        boolean activeBlockExists = overlappingBlocks
                .stream()
                .anyMatch(block ->
                        "ACTIVE".equalsIgnoreCase(block.getStatus()));

        if (activeBlockExists) {
            throw new IllegalArgumentException(
                    "Slot overlaps with an existing active slot block");
        }
    }

    private SlotResponseDTO mapToResponseDTO(Slot slot) {

        SlotResponseDTO responseDTO = new SlotResponseDTO();

        responseDTO.setSlotId(slot.getSlotId());
        responseDTO.setPlayingAreaId(
                slot.getPlayingArea().getPlayingAreaId());
        responseDTO.setSlotDate(slot.getSlotDate());
        responseDTO.setStartTime(slot.getStartTime());
        responseDTO.setEndTime(slot.getEndTime());
        responseDTO.setStatus(slot.getStatus());

        return responseDTO;
    }

    private SlotResponseDTO mapToLiveResponseDTO(Slot slot) {
        SlotResponseDTO responseDTO = mapToResponseDTO(slot);
        if (!"ACTIVE".equalsIgnoreCase(slot.getStatus())) {
            responseDTO.setStatus("UNAVAILABLE");
            return responseDTO;
        }

        // Check if blocked by active SlotBlock
        List<SlotBlock> blocks = slotBlockRepository
                .findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                        slot.getPlayingArea().getPlayingAreaId(),
                        slot.getSlotDate(),
                        slot.getEndTime(),
                        slot.getStartTime());
        boolean isBlocked = blocks.stream().anyMatch(b -> "ACTIVE".equalsIgnoreCase(b.getStatus()));
        if (isBlocked) {
            responseDTO.setStatus("BLOCKED");
            return responseDTO;
        }

        // Check if booked by active Booking.
        // PENDING bookings only block the slot while their 1-minute payment hold is still active.
        // Expired unpaid PENDING holds are treated as released (lazy-expired elsewhere).
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        List<com.crimsonlogic.turfmanagementsystem.entity.Booking> slotBookings =
                bookingRepository.findBySlotSlotId(slot.getSlotId());
        boolean isBooked = slotBookings.stream().anyMatch(b -> {
            BookingStatus st = b.getStatus();
            if (st == BookingStatus.CONFIRMED || st == BookingStatus.RESCHEDULED || st == BookingStatus.COMPLETED) {
                return true;
            }
            if (st == BookingStatus.PENDING) {
                // Legacy pending bookings without a hold expiry are treated as active.
                return b.getHoldExpiresAt() == null || b.getHoldExpiresAt().isAfter(now);
            }
            return false;
        });
        if (isBooked) {
            responseDTO.setStatus("BOOKED");
            return responseDTO;
        }

        responseDTO.setStatus("AVAILABLE");
        return responseDTO;
    }

    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("Unable to verify user identity.");
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private void verifySlotMutationAccess(PlayingArea playingArea) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }

        String currentUserId = userDetails.getUser().getUserId();
        Facility facility = playingArea.getFacility();
        
        boolean isOwner = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OWNER"));
        if (isOwner && facility.getOwner() != null && facility.getOwner().getUser().getUserId().equals(currentUserId)) {
            return;
        }

        boolean isManager = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));
        if (isManager && facility.getManager() != null && facility.getManager().getUser().getUserId().equals(currentUserId)) {
            return;
        }

        throw new AccessDeniedException("Only the facility owner or manager can mutate slots.");
    }

    private boolean isOwnerOrManagerOrAdmin(Facility facility) {
        CustomUserDetails userDetails = null;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails) {
            userDetails = (CustomUserDetails) auth.getPrincipal();
        }
        if (userDetails == null) {
            return false;
        }
        
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return true;

        String currentUserId = userDetails.getUser().getUserId();
        boolean isOwner = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OWNER"));
        if (isOwner && facility.getOwner() != null && facility.getOwner().getUser().getUserId().equals(currentUserId)) {
            return true;
        }

        boolean isManager = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));
        if (isManager && facility.getManager() != null && facility.getManager().getUser().getUserId().equals(currentUserId)) {
            return true;
        }
        return false;
    }

    private void verifyResourceReadAccess(Facility facility, String resourceStatus) {
        if (isOwnerOrManagerOrAdmin(facility)) {
            return;
        }

        CustomUserDetails userDetails = null;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails) {
            userDetails = (CustomUserDetails) auth.getPrincipal();
        }

        boolean isPlayerOrPublic = userDetails == null || userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PLAYER"));
        
        if (isPlayerOrPublic) {
            if (!"ACTIVE".equalsIgnoreCase(facility.getStatus()) || !"ACTIVE".equalsIgnoreCase(resourceStatus)) {
                throw new AccessDeniedException("You do not have permission to access inactive resources for this facility.");
            }
            return; 
        }

        throw new AccessDeniedException("You do not have permission to access resources for this facility.");
    }

    private void verifyAdminAccess() {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin) {
            throw new AccessDeniedException("Only administrators can access this globally.");
        }
    }
}