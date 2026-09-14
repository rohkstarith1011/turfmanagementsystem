package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TurfSportRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.TurfSportResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.Sport;
import com.crimsonlogic.turfmanagementsystem.entity.TurfSport;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SportRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfSportRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ITurfSportService;

@Service
public class TurfSportServiceImpl implements ITurfSportService {

    private final TurfSportRepository turfSportRepository;
    private final FacilityRepository facilityRepository;
    private final SportRepository sportRepository;

    public TurfSportServiceImpl(
            TurfSportRepository turfSportRepository,
            FacilityRepository facilityRepository,
            SportRepository sportRepository) {

        this.turfSportRepository = turfSportRepository;
        this.facilityRepository = facilityRepository;
        this.sportRepository = sportRepository;
    }

    @Override
    public TurfSportResponseDTO createTurfSport(
            TurfSportRequestDTO requestDTO) {

        Facility facility = facilityRepository
                .findById(requestDTO.getFacilityId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Facility not found"));

        verifyFacilityOwnership(facility);

        if (!"ACTIVE".equalsIgnoreCase(facility.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot assign sport to an inactive Facility");
        }

        Sport sport = sportRepository
                .findById(requestDTO.getSportId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Sport not found"));

        if (!"ACTIVE".equalsIgnoreCase(sport.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot assign an inactive Sport to a Facility");
        }

        if (turfSportRepository
                .existsByFacilityFacilityIdAndSportSportId(
                        requestDTO.getFacilityId(),
                        requestDTO.getSportId())) {

            throw new IllegalArgumentException(
                    "This Sport is already assigned to this Facility");
        }

        TurfSport turfSport = new TurfSport();

        turfSport.setFacility(facility);
        turfSport.setSport(sport);
        turfSport.setStatus("ACTIVE");

        TurfSport savedTurfSport =
                turfSportRepository.save(turfSport);

        return mapToResponseDTO(savedTurfSport);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TurfSportResponseDTO> getAllTurfSports() {

        verifyAdminAccess();

        return turfSportRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TurfSportResponseDTO getTurfSportById(
            String turfSportId) {

        TurfSport turfSport =
                turfSportRepository.findById(turfSportId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Turf Sport not found"));

        verifyResourceReadAccess(turfSport.getFacility(), turfSport.getStatus());

        return mapToResponseDTO(turfSport);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TurfSportResponseDTO> getTurfSportsByFacilityId(
            String facilityId) {

        Facility facility = facilityRepository.findById(facilityId)
                .orElseThrow(() -> new IllegalArgumentException("Facility not found"));
        verifyResourceReadAccess(facility, "ACTIVE"); // Facility-level check

        boolean hasAccess = isOwnerOrManagerOrAdmin(facility);

        return turfSportRepository
                .findByFacilityFacilityId(facilityId)
                .stream()
                .filter(ts -> hasAccess || "ACTIVE".equalsIgnoreCase(ts.getStatus()))
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TurfSportResponseDTO> getTurfSportsBySportId(
            String sportId) {

        verifyAdminAccess();

        return turfSportRepository
                .findBySportSportId(sportId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    public TurfSportResponseDTO updateTurfSport(
            String turfSportId,
            TurfSportRequestDTO requestDTO) {

        TurfSport turfSport =
                turfSportRepository.findById(turfSportId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Turf Sport not found"));

        Facility facility = facilityRepository
                .findById(requestDTO.getFacilityId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Facility not found"));

        verifyFacilityOwnership(facility);

        Sport sport = sportRepository
                .findById(requestDTO.getSportId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Sport not found"));

        if (!turfSport.getFacility().getFacilityId()
                .equals(requestDTO.getFacilityId())) {

            throw new IllegalArgumentException(
                    "Turf Sport cannot be reassigned to another Facility");
        }

        if (!turfSport.getSport().getSportId()
                .equals(requestDTO.getSportId())) {

            throw new IllegalArgumentException(
                    "Turf Sport cannot be reassigned to another Sport");
        }

        if (!"ACTIVE".equalsIgnoreCase(facility.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot update Turf Sport for an inactive Facility");
        }

        if (!"ACTIVE".equalsIgnoreCase(sport.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot update Turf Sport with an inactive Sport");
        }

        turfSport.setFacility(facility);
        turfSport.setSport(sport);
        if ("INACTIVE".equalsIgnoreCase(turfSport.getStatus())) {
            turfSport.setStatus("ACTIVE");
        }
        TurfSport updatedTurfSport =
                turfSportRepository.save(turfSport);

        return mapToResponseDTO(updatedTurfSport);
    }

    @Override
    public void deactivateTurfSport(
            String turfSportId) {

        TurfSport turfSport =
                turfSportRepository.findById(turfSportId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Turf Sport not found"));

        verifyFacilityOwnership(turfSport.getFacility());

        turfSport.setStatus("INACTIVE");

        turfSportRepository.save(turfSport);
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

    private TurfSportResponseDTO mapToResponseDTO(
            TurfSport turfSport) {

        TurfSportResponseDTO responseDTO =
                new TurfSportResponseDTO();

        responseDTO.setTurfSportId(
                turfSport.getTurfSportId());

        responseDTO.setFacilityId(
                turfSport.getFacility().getFacilityId());

        responseDTO.setSportId(
                turfSport.getSport().getSportId());

        responseDTO.setStatus(
                turfSport.getStatus());

        return responseDTO;
    }
}