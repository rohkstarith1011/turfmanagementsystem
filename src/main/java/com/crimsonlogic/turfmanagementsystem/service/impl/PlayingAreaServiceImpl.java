package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PlayingAreaRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.PlayingAreaResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;
import com.crimsonlogic.turfmanagementsystem.entity.TurfSport;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayingAreaRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfSportRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IPlayingAreaService;

@Service
public class PlayingAreaServiceImpl
        implements IPlayingAreaService {

    private final PlayingAreaRepository playingAreaRepository;
    private final FacilityRepository facilityRepository;
    private final TurfSportRepository turfSportRepository;

    public PlayingAreaServiceImpl(
            PlayingAreaRepository playingAreaRepository,
            FacilityRepository facilityRepository,
            TurfSportRepository turfSportRepository) {

        this.playingAreaRepository = playingAreaRepository;
        this.facilityRepository = facilityRepository;
        this.turfSportRepository = turfSportRepository;
    }

    @Override
    public PlayingAreaResponseDTO createPlayingArea(
            PlayingAreaRequestDTO requestDTO) {

        Facility facility = facilityRepository
                .findById(requestDTO.getFacilityId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Facility not found"));

        verifyFacilityOwnership(facility);

        if (!"ACTIVE".equalsIgnoreCase(facility.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot create Playing Area for an inactive Facility");
        }

        TurfSport turfSport = turfSportRepository
                .findById(requestDTO.getTurfSportId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Turf Sport not found"));

        if (!"ACTIVE".equalsIgnoreCase(turfSport.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot create Playing Area for an inactive Turf Sport");
        }

        if (!turfSport.getFacility().getFacilityId()
                .equals(facility.getFacilityId())) {

            throw new IllegalArgumentException(
                    "Turf Sport does not belong to the selected Facility");
        }

        boolean duplicate =
                playingAreaRepository
                        .findByTurfSportTurfSportId(
                                requestDTO.getTurfSportId())
                        .stream()
                        .anyMatch(existingArea ->
                                existingArea.getName()
                                        .equalsIgnoreCase(
                                                requestDTO.getName()));

        if (duplicate) {
            throw new IllegalArgumentException(
                    "Playing Area with this name already exists for this Turf Sport");
        }

        PlayingArea playingArea = new PlayingArea();

        playingArea.setFacility(facility);
        playingArea.setTurfSport(turfSport);
        playingArea.setName(requestDTO.getName());
        playingArea.setDescription(requestDTO.getDescription());
        playingArea.setStatus("ACTIVE");

        PlayingArea savedPlayingArea =
                playingAreaRepository.save(playingArea);

        return mapToResponseDTO(savedPlayingArea);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayingAreaResponseDTO> getAllPlayingAreas() {

        verifyAdminAccess();

        return playingAreaRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PlayingAreaResponseDTO getPlayingAreaById(
            String playingAreaId) {

        PlayingArea playingArea =
                playingAreaRepository.findById(playingAreaId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Playing Area not found"));

        verifyResourceReadAccess(playingArea.getFacility(), playingArea.getStatus());

        return mapToResponseDTO(playingArea);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayingAreaResponseDTO>
            getPlayingAreasByFacilityId(String facilityId) {

        Facility facility = facilityRepository.findById(facilityId)
                .orElseThrow(() -> new IllegalArgumentException("Facility not found"));
        verifyResourceReadAccess(facility, "ACTIVE"); // Facility-level check

        boolean hasAccess = isOwnerOrManagerOrAdmin(facility);

        return playingAreaRepository
                .findByFacilityFacilityId(facilityId)
                .stream()
                .filter(pa -> hasAccess || "ACTIVE".equalsIgnoreCase(pa.getStatus()))
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayingAreaResponseDTO>
            getPlayingAreasByTurfSportId(String turfSportId) {

        TurfSport turfSport = turfSportRepository.findById(turfSportId)
                .orElseThrow(() -> new IllegalArgumentException("Turf Sport not found"));
        verifyResourceReadAccess(turfSport.getFacility(), turfSport.getStatus());

        boolean hasAccess = isOwnerOrManagerOrAdmin(turfSport.getFacility());

        return playingAreaRepository
                .findByTurfSportTurfSportId(turfSportId)
                .stream()
                .filter(pa -> hasAccess || "ACTIVE".equalsIgnoreCase(pa.getStatus()))
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    public PlayingAreaResponseDTO updatePlayingArea(
            String playingAreaId,
            PlayingAreaRequestDTO requestDTO) {

        PlayingArea playingArea =
                playingAreaRepository.findById(playingAreaId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Playing Area not found"));

        Facility facility = facilityRepository
                .findById(requestDTO.getFacilityId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Facility not found"));

        verifyFacilityOwnership(facility);

        TurfSport turfSport = turfSportRepository
                .findById(requestDTO.getTurfSportId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Turf Sport not found"));

        if (!playingArea.getFacility().getFacilityId()
                .equals(requestDTO.getFacilityId())) {

            throw new IllegalArgumentException(
                    "Playing Area cannot be reassigned to another Facility");
        }

        if (!playingArea.getTurfSport().getTurfSportId()
                .equals(requestDTO.getTurfSportId())) {

            throw new IllegalArgumentException(
                    "Playing Area cannot be reassigned to another Turf Sport");
        }

        if (!"ACTIVE".equalsIgnoreCase(facility.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot update Playing Area for an inactive Facility");
        }

        if (!"ACTIVE".equalsIgnoreCase(turfSport.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot update Playing Area for an inactive Turf Sport");
        }

        if (!turfSport.getFacility().getFacilityId()
                .equals(facility.getFacilityId())) {

            throw new IllegalArgumentException(
                    "Turf Sport does not belong to the selected Facility");
        }

        boolean duplicate =
                playingAreaRepository
                        .findByTurfSportTurfSportId(
                                requestDTO.getTurfSportId())
                        .stream()
                        .anyMatch(existingArea ->
                                !existingArea.getPlayingAreaId()
                                        .equals(playingAreaId)
                                && existingArea.getName()
                                        .equalsIgnoreCase(
                                                requestDTO.getName()));

        if (duplicate) {
            throw new IllegalArgumentException(
                    "Playing Area with this name already exists for this Turf Sport");
        }

        playingArea.setFacility(facility);
        playingArea.setTurfSport(turfSport);
        playingArea.setName(requestDTO.getName());
        playingArea.setDescription(requestDTO.getDescription());

        if ("INACTIVE".equalsIgnoreCase(
                playingArea.getStatus())) {

            playingArea.setStatus("ACTIVE");
        }

        PlayingArea updatedPlayingArea =
                playingAreaRepository.save(playingArea);

        return mapToResponseDTO(updatedPlayingArea);
    }

    @Override
    public void deactivatePlayingArea(
            String playingAreaId) {

        PlayingArea playingArea =
                playingAreaRepository.findById(playingAreaId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Playing Area not found"));

        verifyFacilityOwnership(playingArea.getFacility());

        playingArea.setStatus("INACTIVE");

        playingAreaRepository.save(playingArea);
    }

    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("Unable to verify user identity.");
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private void verifyFacilityOwnership(Facility facility) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        String currentUserId = userDetails.getUser().getUserId();
        if (facility.getOwner() == null || !facility.getOwner().getUser().getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("You do not have permission to modify resources for this facility.");
        }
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
    
    @Override
    public List<PlayingAreaResponseDTO> searchByName(String name) {
        verifyAdminAccess();
        return playingAreaRepository
                .findByNameContainingIgnoreCase(name)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    private PlayingAreaResponseDTO mapToResponseDTO(
            PlayingArea playingArea) {

        PlayingAreaResponseDTO responseDTO =
                new PlayingAreaResponseDTO();

        responseDTO.setPlayingAreaId(
                playingArea.getPlayingAreaId());

        responseDTO.setFacilityId(
                playingArea.getFacility().getFacilityId());

        responseDTO.setTurfSportId(
                playingArea.getTurfSport().getTurfSportId());

        responseDTO.setName(
                playingArea.getName());

        responseDTO.setDescription(
                playingArea.getDescription());

        responseDTO.setStatus(
                playingArea.getStatus());

        return responseDTO;
    }
}