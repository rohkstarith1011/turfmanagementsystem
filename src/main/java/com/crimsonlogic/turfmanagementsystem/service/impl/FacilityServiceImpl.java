package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.FacilityRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.FacilityResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.TurfManager;
import com.crimsonlogic.turfmanagementsystem.entity.TurfOwner;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfManagerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfOwnerRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IFacilityService;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.FacilityImageService;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import com.crimsonlogic.turfmanagementsystem.entity.AuditLog;
import com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository;
@Service
public class FacilityServiceImpl implements IFacilityService {

    private final FacilityRepository facilityRepository;
    private final TurfOwnerRepository turfOwnerRepository;
    private final TurfManagerRepository turfManagerRepository;
    private final FacilityImageService facilityImageService;
    private final AuditLogRepository auditLogRepository;

    public FacilityServiceImpl(FacilityRepository facilityRepository,
                               TurfOwnerRepository turfOwnerRepository,
                               TurfManagerRepository turfManagerRepository,
                               @Lazy FacilityImageService facilityImageService,
                               AuditLogRepository auditLogRepository) {
        this.facilityRepository = facilityRepository;
        this.turfOwnerRepository = turfOwnerRepository;
        this.turfManagerRepository = turfManagerRepository;
        this.facilityImageService = facilityImageService;
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public FacilityResponseDTO createFacility(FacilityRequestDTO requestDTO) {

        validateOperatingHours(requestDTO);

        TurfOwner owner = turfOwnerRepository.findById(requestDTO.getOwnerId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Turf Owner not found"));

        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin) {
            String currentUserId = userDetails.getUser().getUserId();
            if (!owner.getUser().getUserId().equals(currentUserId)) {
                throw new AccessDeniedException("Cannot create a facility for another owner.");
            }
        }

        if (owner.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Cannot create facility for an inactive Turf Owner");
        }

        TurfManager manager = turfManagerRepository.findById(requestDTO.getManagerId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Turf Manager not found"));

        if (manager.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Cannot create facility with an inactive Turf Manager");
        }

        if (facilityRepository.existsByOwnerTurfOwnerId(owner.getTurfOwnerId())) {
            throw new IllegalArgumentException(
                    "Turf Owner is already assigned to a facility");
        }

        if (facilityRepository.existsByManagerTurfManagerId(manager.getTurfManagerId())) {
            throw new IllegalArgumentException(
                    "Turf Manager is already assigned to a facility");
        }

        Facility facility = new Facility();

        facility.setName(requestDTO.getName());
        facility.setOwner(owner);
        facility.setManager(manager);
        facility.setLocation(requestDTO.getLocation());
        facility.setAddress(requestDTO.getAddress());
        facility.setLocality(requestDTO.getLocality());
        facility.setCity(requestDTO.getCity());
        facility.setState(requestDTO.getState());
       
        facility.setCapacity(requestDTO.getCapacity());
        facility.setOpeningTime(requestDTO.getOpeningTime());
        facility.setClosingTime(requestDTO.getClosingTime());
        facility.setBasePrice(requestDTO.getBasePrice());
        facility.setRules(requestDTO.getRules());

        facility.setRating(0.0);
        facility.setAvailability(false);
        facility.setStatus("PENDING_APPROVAL");

        Facility savedFacility = facilityRepository.save(facility);

        return mapToResponseDTO(savedFacility);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacilityResponseDTO> getPendingFacilities() {
        return facilityRepository.findByStatusIgnoreCase("PENDING_APPROVAL")
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public FacilityResponseDTO approveFacility(String facilityId) {
        Facility facility = facilityRepository.findById(facilityId)
                .orElseThrow(() -> new IllegalArgumentException("Facility not found"));

        if (!"PENDING_APPROVAL".equals(facility.getStatus())) {
            throw new IllegalStateException("Facility is not pending approval");
        }

        facility.setStatus("ACTIVE");
        facility.setAvailability(true);
        Facility saved = facilityRepository.save(facility);

        createAuditLog("APPROVE", "FACILITY", facilityId, "PENDING_APPROVAL", "ACTIVE");
        return mapToResponseDTO(saved);
    }

    @Override
    @Transactional
    public FacilityResponseDTO rejectFacility(String facilityId) {
        Facility facility = facilityRepository.findById(facilityId)
                .orElseThrow(() -> new IllegalArgumentException("Facility not found"));

        if (!"PENDING_APPROVAL".equals(facility.getStatus())) {
            throw new IllegalStateException("Facility is not pending approval");
        }

        facility.setStatus("REJECTED");
        facility.setAvailability(false);
        Facility saved = facilityRepository.save(facility);

        createAuditLog("REJECT", "FACILITY", facilityId, "PENDING_APPROVAL", "REJECTED");
        return mapToResponseDTO(saved);
    }

    private void createAuditLog(String action, String entityType, String entityId, String oldValue, String newValue) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        AuditLog log = new AuditLog();
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setOldValue(oldValue);
        log.setNewValue(newValue);
        log.setPerformedBy(userDetails.getUser());
        log.setTimestamp(LocalDateTime.now());
        auditLogRepository.save(log);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacilityResponseDTO> getAllFacilities() {

        return facilityRepository.findAll()
                .stream()
                .filter(f -> "ACTIVE".equals(f.getStatus()) && Boolean.TRUE.equals(f.getAvailability()))
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public FacilityResponseDTO getFacilityById(String facilityId) {

        Facility facility = facilityRepository.findById(facilityId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Facility not found"));

        // Allow owner/manager/admin to see any status; public callers see only ACTIVE+available
        if (!isOwnerOrManagerOrAdminOfFacility(facility)) {
            if (!"ACTIVE".equals(facility.getStatus()) || !Boolean.TRUE.equals(facility.getAvailability())) {
                throw new IllegalArgumentException("Facility not found");
            }
        }

        return mapToResponseDTO(facility);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacilityResponseDTO> getFacilitiesByName(String name) {

        return facilityRepository.findByNameIgnoreCase(name)
                .stream()
                .filter(f -> "ACTIVE".equals(f.getStatus()) && Boolean.TRUE.equals(f.getAvailability()))
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacilityResponseDTO> getFacilitiesByCity(String city) {

        return facilityRepository.findByCityIgnoreCase(city)
                .stream()
                .filter(f -> "ACTIVE".equals(f.getStatus()) && Boolean.TRUE.equals(f.getAvailability()))
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacilityResponseDTO> getFacilitiesByState(String state) {

        return facilityRepository.findByStateIgnoreCase(state)
                .stream()
                .filter(f -> "ACTIVE".equals(f.getStatus()) && Boolean.TRUE.equals(f.getAvailability()))
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacilityResponseDTO> getFacilitiesByLocality(String locality) {

        return facilityRepository.findByLocalityIgnoreCase(locality)
                .stream()
                .filter(f -> "ACTIVE".equals(f.getStatus()) && Boolean.TRUE.equals(f.getAvailability()))
                .map(this::mapToResponseDTO)
                .toList();
    }

  
    @Override
    @Transactional(readOnly = true)
    public List<FacilityResponseDTO> getFacilitiesByOwnerId(String ownerId) {
        
        TurfOwner owner = turfOwnerRepository.findById(ownerId)
                .orElseThrow(() -> new IllegalArgumentException("Turf Owner not found"));
        verifyOwnerSelfOrAdmin(owner.getUser().getUserId());

        return facilityRepository.findByOwnerTurfOwnerId(ownerId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacilityResponseDTO> getFacilitiesByManagerId(String managerId) {

        TurfManager manager = turfManagerRepository.findById(managerId)
                .orElseThrow(() -> new IllegalArgumentException("Turf Manager not found"));
        verifyManagerSelfOrAdmin(manager.getUser().getUserId());

        return facilityRepository.findByManagerTurfManagerId(managerId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    public FacilityResponseDTO updateFacility(
            String facilityId,
            FacilityRequestDTO requestDTO) {

        validateOperatingHours(requestDTO);

        Facility facility = facilityRepository.findById(facilityId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Facility not found"));

        verifyOwnership(facility);

        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        TurfOwner owner = facility.getOwner();
        if (isAdmin && requestDTO.getOwnerId() != null && !requestDTO.getOwnerId().isBlank()) {
            owner = turfOwnerRepository.findById(requestDTO.getOwnerId())
                    .orElseThrow(() ->
                            new IllegalArgumentException("Turf Owner not found"));

            if (owner.getStatus() != UserStatus.ACTIVE) {
                throw new IllegalArgumentException(
                        "Cannot assign an inactive Turf Owner");
            }
        }

        TurfManager manager = turfManagerRepository.findById(requestDTO.getManagerId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Turf Manager not found"));

        if (manager.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Cannot assign an inactive Turf Manager");
        }

        boolean ownerChanged =
                !facility.getOwner().getTurfOwnerId()
                        .equals(owner.getTurfOwnerId());

        boolean managerChanged =
                !facility.getManager().getTurfManagerId()
                        .equals(manager.getTurfManagerId());

        if (ownerChanged &&
                facilityRepository.existsByOwnerTurfOwnerId(owner.getTurfOwnerId())) {

            throw new IllegalArgumentException(
                    "Turf Owner is already assigned to another facility");
        }

        if (managerChanged &&
                facilityRepository.existsByManagerTurfManagerId(manager.getTurfManagerId())) {

            throw new IllegalArgumentException(
                    "Turf Manager is already assigned to another facility");
        }

        facility.setName(requestDTO.getName());
        facility.setOwner(owner);
        facility.setManager(manager);
        facility.setLocation(requestDTO.getLocation());
        facility.setAddress(requestDTO.getAddress());
        facility.setLocality(requestDTO.getLocality());
        facility.setCity(requestDTO.getCity());
        facility.setState(requestDTO.getState());
       
        facility.setCapacity(requestDTO.getCapacity());
        facility.setOpeningTime(requestDTO.getOpeningTime());
        facility.setClosingTime(requestDTO.getClosingTime());
        facility.setBasePrice(requestDTO.getBasePrice());
        facility.setRules(requestDTO.getRules());

        Facility updatedFacility = facilityRepository.save(facility);

        return mapToResponseDTO(updatedFacility);
    }

    @Override
    public void deactivateFacility(String facilityId) {

        Facility facility = facilityRepository.findById(facilityId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Facility not found"));

        verifyOwnership(facility);

        facility.setStatus("INACTIVE");
        facility.setAvailability(false);

        facilityRepository.save(facility);
    }

    private void validateOperatingHours(FacilityRequestDTO requestDTO) {

        if (!requestDTO.getOpeningTime()
                .isBefore(requestDTO.getClosingTime())) {

            throw new IllegalArgumentException(
                    "Opening time must be before closing time");
        }
    }

    private FacilityResponseDTO mapToResponseDTO(Facility facility) {

        FacilityResponseDTO responseDTO = new FacilityResponseDTO();

        responseDTO.setFacilityId(facility.getFacilityId());
        responseDTO.setName(facility.getName());

        responseDTO.setOwnerId(
                facility.getOwner().getTurfOwnerId());

        responseDTO.setManagerId(
                facility.getManager().getTurfManagerId());

        responseDTO.setLocation(facility.getLocation());
        responseDTO.setAddress(facility.getAddress());
        responseDTO.setLocality(facility.getLocality());
        responseDTO.setCity(facility.getCity());
        responseDTO.setState(facility.getState());
      
        responseDTO.setCapacity(facility.getCapacity());
        responseDTO.setOpeningTime(facility.getOpeningTime());
        responseDTO.setClosingTime(facility.getClosingTime());
        responseDTO.setBasePrice(facility.getBasePrice());
        responseDTO.setRules(facility.getRules());
        responseDTO.setRating(facility.getRating());
        responseDTO.setAvailability(facility.getAvailability());
        responseDTO.setStatus(facility.getStatus());

        try {
            responseDTO.setImages(facilityImageService.getFacilityImages(facility.getFacilityId()));
        } catch (Exception e) {
            // Ignore if images fail to load
        }

        return responseDTO;
    }

    private void verifyOwnership(Facility facility) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        String currentUserId = userDetails.getUser().getUserId();
        if (!facility.getOwner().getUser().getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("You do not have permission to modify this facility.");
        }
    }

    /**
     * Extracts the authenticated CustomUserDetails or throws AccessDeniedException.
     * Fail-closed: never silently bypasses.
     */
    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("Unable to verify user identity.");
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private boolean isOwnerOrManagerOrAdminOfFacility(Facility facility) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            return false;
        }
        CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return true;
        }
        String currentUserId = userDetails.getUser().getUserId();
        boolean isOwner = facility.getOwner() != null &&
                facility.getOwner().getUser() != null &&
                currentUserId.equals(facility.getOwner().getUser().getUserId());
        boolean isManager = facility.getManager() != null &&
                facility.getManager().getUser() != null &&
                currentUserId.equals(facility.getManager().getUser().getUserId());
        return isOwner || isManager;
    }

    private void verifyOwnerSelfOrAdmin(String targetUserId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        if (!userDetails.getUser().getUserId().equals(targetUserId)) {
            throw new AccessDeniedException("Access denied. You can only view your own facilities.");
        }
    }

    private void verifyManagerSelfOrAdmin(String targetUserId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        if (!userDetails.getUser().getUserId().equals(targetUserId)) {
            throw new AccessDeniedException("Access denied. You can only view your own facilities.");
        }
    }
}