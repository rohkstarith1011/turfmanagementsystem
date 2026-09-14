package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TurfAmenityRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.TurfAmenityResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Amenity;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.TurfAmenity;
import com.crimsonlogic.turfmanagementsystem.repository.AmenityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfAmenityRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ITurfAmenityService;

@Service
public class TurfAmenityServiceImpl implements ITurfAmenityService {

    private final TurfAmenityRepository turfAmenityRepository;
    private final FacilityRepository facilityRepository;
    private final AmenityRepository amenityRepository;

    public TurfAmenityServiceImpl(
            TurfAmenityRepository turfAmenityRepository,
            FacilityRepository facilityRepository,
            AmenityRepository amenityRepository) {

        this.turfAmenityRepository = turfAmenityRepository;
        this.facilityRepository = facilityRepository;
        this.amenityRepository = amenityRepository;
    }

    @Override
    public TurfAmenityResponseDTO createTurfAmenity(
            TurfAmenityRequestDTO requestDTO) {

        Facility facility = facilityRepository
                .findById(requestDTO.getFacilityId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Facility not found"));

        verifyFacilityOwnership(facility);

        if (!"ACTIVE".equalsIgnoreCase(facility.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot assign amenity to an inactive Facility");
        }

        Amenity amenity = amenityRepository
                .findById(requestDTO.getAmenityId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Amenity not found"));

        if (!"ACTIVE".equalsIgnoreCase(amenity.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot assign an inactive Amenity to a Facility");
        }

        if (turfAmenityRepository
                .existsByFacilityFacilityIdAndAmenityAmenityId(
                        requestDTO.getFacilityId(),
                        requestDTO.getAmenityId())) {

            throw new IllegalArgumentException(
                    "This Amenity is already assigned to this Facility");
        }

        TurfAmenity turfAmenity = new TurfAmenity();

        turfAmenity.setFacility(facility);
        turfAmenity.setAmenity(amenity);
        turfAmenity.setStatus("ACTIVE");

        TurfAmenity savedTurfAmenity =
                turfAmenityRepository.save(turfAmenity);

        return mapToResponseDTO(savedTurfAmenity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TurfAmenityResponseDTO> getAllTurfAmenities() {

        verifyAdminAccess();

        return turfAmenityRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TurfAmenityResponseDTO getTurfAmenityById(
            String turfAmenityId) {

        TurfAmenity turfAmenity =
                turfAmenityRepository.findById(turfAmenityId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Turf Amenity not found"));

        verifyResourceReadAccess(turfAmenity.getFacility(), turfAmenity.getStatus());

        return mapToResponseDTO(turfAmenity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TurfAmenityResponseDTO> getTurfAmenitiesByFacilityId(
            String facilityId) {

        Facility facility = facilityRepository.findById(facilityId)
                .orElseThrow(() -> new IllegalArgumentException("Facility not found"));
        verifyResourceReadAccess(facility, "ACTIVE"); // Facility-level check

        boolean hasAccess = isOwnerOrManagerOrAdmin(facility);

        return turfAmenityRepository
                .findByFacilityFacilityId(facilityId)
                .stream()
                .filter(ta -> hasAccess || "ACTIVE".equalsIgnoreCase(ta.getStatus()))
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TurfAmenityResponseDTO> getTurfAmenitiesByAmenityId(
            String amenityId) {

        verifyAdminAccess();

        return turfAmenityRepository
                .findByAmenityAmenityId(amenityId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    public TurfAmenityResponseDTO updateTurfAmenity(
            String turfAmenityId,
            TurfAmenityRequestDTO requestDTO) {

        TurfAmenity turfAmenity =
                turfAmenityRepository.findById(turfAmenityId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Turf Amenity not found"));

        Facility facility = facilityRepository
                .findById(requestDTO.getFacilityId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Facility not found"));

        verifyFacilityOwnership(facility);

        Amenity amenity = amenityRepository
                .findById(requestDTO.getAmenityId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Amenity not found"));

        if (!turfAmenity.getFacility().getFacilityId()
                .equals(requestDTO.getFacilityId())) {

            throw new IllegalArgumentException(
                    "Turf Amenity cannot be reassigned to another Facility");
        }

        if (!turfAmenity.getAmenity().getAmenityId()
                .equals(requestDTO.getAmenityId())) {

            throw new IllegalArgumentException(
                    "Turf Amenity cannot be reassigned to another Amenity");
        }

        if (!"ACTIVE".equalsIgnoreCase(facility.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot update Turf Amenity for an inactive Facility");
        }

        if (!"ACTIVE".equalsIgnoreCase(amenity.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot update Turf Amenity with an inactive Amenity");
        }

        turfAmenity.setFacility(facility);
        turfAmenity.setAmenity(amenity);

        if ("INACTIVE".equalsIgnoreCase(turfAmenity.getStatus())) {
            turfAmenity.setStatus("ACTIVE");
        }

        TurfAmenity updatedTurfAmenity =
                turfAmenityRepository.save(turfAmenity);

        return mapToResponseDTO(updatedTurfAmenity);
    }

    @Override
    public void deactivateTurfAmenity(
            String turfAmenityId) {

        TurfAmenity turfAmenity =
                turfAmenityRepository.findById(turfAmenityId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Turf Amenity not found"));

        verifyFacilityOwnership(turfAmenity.getFacility());

        turfAmenity.setStatus("INACTIVE");

        turfAmenityRepository.save(turfAmenity);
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

    private TurfAmenityResponseDTO mapToResponseDTO(
            TurfAmenity turfAmenity) {

        TurfAmenityResponseDTO responseDTO =
                new TurfAmenityResponseDTO();

        responseDTO.setTurfAmenityId(
                turfAmenity.getTurfAmenityId());

        responseDTO.setFacilityId(
                turfAmenity.getFacility().getFacilityId());

        responseDTO.setAmenityId(
                turfAmenity.getAmenity().getAmenityId());

        responseDTO.setStatus(
                turfAmenity.getStatus());

        return responseDTO;
    }
}