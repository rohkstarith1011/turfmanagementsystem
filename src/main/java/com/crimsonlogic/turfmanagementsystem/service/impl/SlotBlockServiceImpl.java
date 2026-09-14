package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.SlotBlockRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.SlotBlockResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;
import com.crimsonlogic.turfmanagementsystem.entity.SlotBlock;
import com.crimsonlogic.turfmanagementsystem.repository.PlayingAreaRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotBlockRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ISlotBlockService;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class SlotBlockServiceImpl implements ISlotBlockService {

    private final SlotBlockRepository slotBlockRepository;
    private final PlayingAreaRepository playingAreaRepository;
    private final com.crimsonlogic.turfmanagementsystem.repository.BookingRepository bookingRepository;

    public SlotBlockServiceImpl(
            SlotBlockRepository slotBlockRepository,
            PlayingAreaRepository playingAreaRepository,
            com.crimsonlogic.turfmanagementsystem.repository.BookingRepository bookingRepository) {

        this.slotBlockRepository = slotBlockRepository;
        this.playingAreaRepository = playingAreaRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    public SlotBlockResponseDTO createSlotBlock(
            SlotBlockRequestDTO requestDTO) {

        PlayingArea playingArea = playingAreaRepository
                .findByIdForUpdate(requestDTO.getPlayingAreaId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Playing area not found"));

        verifySlotBlockMutationAccess(playingArea);

        Facility facility = playingArea.getFacility();
        if (facility == null || !"ACTIVE".equalsIgnoreCase(facility.getStatus()) || Boolean.FALSE.equals(facility.getAvailability())) {
            throw new IllegalStateException("Facility is not active or available");
        }

        if (!"ACTIVE".equalsIgnoreCase(playingArea.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot create slot block for an inactive playing area");
        }

        if (!requestDTO.getStartTime()
                .isBefore(requestDTO.getEndTime())) {

            throw new IllegalArgumentException(
                    "Start time must be before end time");
        }

        if (requestDTO.getBlockDate()
                .isBefore(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Block date cannot be in the past");
        }

        boolean overlapping = slotBlockRepository
                .findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                        requestDTO.getPlayingAreaId(),
                        requestDTO.getBlockDate(),
                        requestDTO.getEndTime(),
                        requestDTO.getStartTime()
                )
                .stream()
                .anyMatch(existingBlock ->
                        "ACTIVE".equalsIgnoreCase(
                                existingBlock.getStatus()));

        if (overlapping) {
            throw new IllegalArgumentException(
                    "Slot block overlaps with an existing active slot block");
        }
        
        List<com.crimsonlogic.turfmanagementsystem.entity.Booking> existingBookings = bookingRepository.findByBookingDate(requestDTO.getBlockDate());
        boolean bookingConflict = existingBookings.stream()
            .filter(b -> b.getSlot().getPlayingArea().getPlayingAreaId().equals(requestDTO.getPlayingAreaId()))
            .filter(b -> List.of(com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.PENDING, 
                                 com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.CONFIRMED, 
                                 com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.RESCHEDULED, 
                                 com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.COMPLETED).contains(b.getStatus()))
            .anyMatch(b -> b.getStartTime().isBefore(requestDTO.getEndTime()) && b.getEndTime().isAfter(requestDTO.getStartTime()));
            
        if (bookingConflict) {
            throw new IllegalStateException("An active booking exists during this time block. Block cannot be created.");
        }

        SlotBlock slotBlock = new SlotBlock();

        slotBlock.setPlayingArea(playingArea);
        slotBlock.setBlockDate(requestDTO.getBlockDate());
        slotBlock.setStartTime(requestDTO.getStartTime());
        slotBlock.setEndTime(requestDTO.getEndTime());
        slotBlock.setReason(requestDTO.getReason());
        slotBlock.setStatus("ACTIVE");

        SlotBlock savedSlotBlock =
                slotBlockRepository.save(slotBlock);

        return mapToResponseDTO(savedSlotBlock);
    }

    @Override
    public SlotBlockResponseDTO getSlotBlockById(
            String slotBlockId) {

        SlotBlock slotBlock = slotBlockRepository
                .findById(slotBlockId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Slot block not found"));

        verifySlotBlockMutationAccess(slotBlock.getPlayingArea());

        return mapToResponseDTO(slotBlock);
    }

    @Override
    public List<SlotBlockResponseDTO> getAllSlotBlocks() {

        verifyAdminAccess();

        return slotBlockRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    public List<SlotBlockResponseDTO> getSlotBlocksByPlayingArea(
            String playingAreaId) {

        PlayingArea playingArea = playingAreaRepository.findById(playingAreaId)
                .orElseThrow(() -> new IllegalArgumentException("Playing area not found"));
        verifySlotBlockMutationAccess(playingArea);

        return slotBlockRepository
                .findByPlayingAreaPlayingAreaId(playingAreaId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    public List<SlotBlockResponseDTO> getSlotBlocksByDate(
            LocalDate blockDate) {

        verifyAdminAccess();

        return slotBlockRepository
                .findByBlockDate(blockDate)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    public List<SlotBlockResponseDTO>
    getSlotBlocksByPlayingAreaAndDate(
            String playingAreaId,
            LocalDate blockDate) {

        PlayingArea playingArea = playingAreaRepository.findById(playingAreaId)
                .orElseThrow(() -> new IllegalArgumentException("Playing area not found"));
        verifySlotBlockMutationAccess(playingArea);

        return slotBlockRepository
                .findByPlayingAreaPlayingAreaIdAndBlockDate(
                        playingAreaId,
                        blockDate)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    public SlotBlockResponseDTO updateSlotBlock(
            String slotBlockId,
            SlotBlockRequestDTO requestDTO) {

        SlotBlock slotBlock = slotBlockRepository
                .findById(slotBlockId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Slot block not found"));

        PlayingArea playingArea = playingAreaRepository
                .findByIdForUpdate(requestDTO.getPlayingAreaId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Playing area not found"));

        verifySlotBlockMutationAccess(playingArea);

        Facility facility = playingArea.getFacility();
        if (facility == null || !"ACTIVE".equalsIgnoreCase(facility.getStatus()) || Boolean.FALSE.equals(facility.getAvailability())) {
            throw new IllegalStateException("Facility is not active or available");
        }

        /*
         * Playing area cannot be changed during update.
         */
        if (!slotBlock.getPlayingArea()
                .getPlayingAreaId()
                .equals(requestDTO.getPlayingAreaId())) {

            throw new IllegalArgumentException(
                    "Playing area cannot be changed");
        }

        if (!"ACTIVE".equalsIgnoreCase(
                playingArea.getStatus())) {

            throw new IllegalArgumentException(
                    "Cannot update slot block for an inactive playing area");
        }

        if (!requestDTO.getStartTime()
                .isBefore(requestDTO.getEndTime())) {

            throw new IllegalArgumentException(
                    "Start time must be before end time");
        }

        if (requestDTO.getBlockDate()
                .isBefore(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Block date cannot be in the past");
        }

        /*
         * Check for overlapping ACTIVE blocks.
         *
         * The repository query also returns the current block,
         * so we explicitly exclude it using its ID.
         */
        boolean overlapping = slotBlockRepository
                .findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                        requestDTO.getPlayingAreaId(),
                        requestDTO.getBlockDate(),
                        requestDTO.getEndTime(),
                        requestDTO.getStartTime()
                )
                .stream()
                .anyMatch(existingBlock ->
                        !existingBlock.getSlotBlockId()
                                .equals(slotBlockId)
                                && "ACTIVE".equalsIgnoreCase(
                                existingBlock.getStatus()));

        if (overlapping) {
            throw new IllegalArgumentException(
                    "Slot block overlaps with an existing active slot block");
        }

        if (!slotBlock.getBlockDate().equals(requestDTO.getBlockDate()) ||
            !slotBlock.getStartTime().equals(requestDTO.getStartTime()) ||
            !slotBlock.getEndTime().equals(requestDTO.getEndTime()) ||
            "INACTIVE".equalsIgnoreCase(slotBlock.getStatus())) {

            List<com.crimsonlogic.turfmanagementsystem.entity.Booking> existingBookings = bookingRepository.findByBookingDate(requestDTO.getBlockDate());
            boolean bookingConflict = existingBookings.stream()
                .filter(b -> b.getSlot().getPlayingArea().getPlayingAreaId().equals(requestDTO.getPlayingAreaId()))
                .filter(b -> List.of(com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.PENDING, 
                                     com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.CONFIRMED, 
                                     com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.RESCHEDULED, 
                                     com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus.COMPLETED).contains(b.getStatus()))
                .anyMatch(b -> b.getStartTime().isBefore(requestDTO.getEndTime()) && b.getEndTime().isAfter(requestDTO.getStartTime()));
                
            if (bookingConflict) {
                throw new IllegalStateException("An active booking exists during this time block. Block cannot be updated/reactivated.");
            }
        }

        slotBlock.setBlockDate(requestDTO.getBlockDate());
        slotBlock.setStartTime(requestDTO.getStartTime());
        slotBlock.setEndTime(requestDTO.getEndTime());
        slotBlock.setReason(requestDTO.getReason());

        /*
         * PUT also reactivates an inactive SlotBlock.
         */
        if ("INACTIVE".equalsIgnoreCase(
                slotBlock.getStatus())) {

            slotBlock.setStatus("ACTIVE");
        }

        SlotBlock updatedSlotBlock =
                slotBlockRepository.save(slotBlock);

        return mapToResponseDTO(updatedSlotBlock);
    }

    @Override
    public void deactivateSlotBlock(String slotBlockId) {

        SlotBlock slotBlock = slotBlockRepository
                .findById(slotBlockId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Slot block not found"));

        PlayingArea playingArea = playingAreaRepository
                .findByIdForUpdate(slotBlock.getPlayingArea().getPlayingAreaId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Playing area not found"));

        Facility facility = playingArea.getFacility();
        if (facility == null || !"ACTIVE".equalsIgnoreCase(facility.getStatus()) || Boolean.FALSE.equals(facility.getAvailability())) {
            throw new IllegalStateException("Facility is not active or available");
        }

        verifySlotBlockMutationAccess(playingArea);

        if ("INACTIVE".equalsIgnoreCase(
                slotBlock.getStatus())) {

            throw new IllegalArgumentException(
                    "Slot block is already inactive");
        }

        slotBlock.setStatus("INACTIVE");

        slotBlockRepository.save(slotBlock);
    }

    private SlotBlockResponseDTO mapToResponseDTO(
            SlotBlock slotBlock) {

        SlotBlockResponseDTO responseDTO =
                new SlotBlockResponseDTO();

        responseDTO.setSlotBlockId(
                slotBlock.getSlotBlockId());

        responseDTO.setPlayingAreaId(
                slotBlock.getPlayingArea()
                        .getPlayingAreaId());

        responseDTO.setBlockDate(
                slotBlock.getBlockDate());

        responseDTO.setStartTime(
                slotBlock.getStartTime());

        responseDTO.setEndTime(
                slotBlock.getEndTime());

        responseDTO.setReason(
                slotBlock.getReason());

        responseDTO.setStatus(
                slotBlock.getStatus());

        return responseDTO;
    }

    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("Unable to verify user identity.");
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private void verifySlotBlockMutationAccess(PlayingArea playingArea) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }

        String currentUserId = userDetails.getUser().getUserId();
        com.crimsonlogic.turfmanagementsystem.entity.Facility facility = playingArea.getFacility();
        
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

        throw new AccessDeniedException("Only the facility owner or manager can access these slot blocks.");
    }

    private void verifyAdminAccess() {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin) {
            throw new AccessDeniedException("Only administrators can access this resource globally.");
        }
    }
}