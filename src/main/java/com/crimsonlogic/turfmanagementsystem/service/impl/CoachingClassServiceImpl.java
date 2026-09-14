package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CoachingClassRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.CoachingClassResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Coach;
import com.crimsonlogic.turfmanagementsystem.entity.CoachingClass;
import com.crimsonlogic.turfmanagementsystem.entity.TurfSport;
import com.crimsonlogic.turfmanagementsystem.repository.CoachRepository;
import com.crimsonlogic.turfmanagementsystem.repository.CoachingClassRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfSportRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ICoachingClassService;

@Service
@Transactional
public class CoachingClassServiceImpl
        implements ICoachingClassService {

    private final CoachingClassRepository coachingClassRepository;
    private final CoachRepository coachRepository;
    private final TurfSportRepository turfSportRepository;
    private final com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository;

    public CoachingClassServiceImpl(
            CoachingClassRepository coachingClassRepository,
            CoachRepository coachRepository,
            TurfSportRepository turfSportRepository,
            com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository) {

        this.coachingClassRepository = coachingClassRepository;
        this.coachRepository = coachRepository;
        this.turfSportRepository = turfSportRepository;
        this.auditLogRepository = auditLogRepository;
    }

    private void logAudit(String entityType, String entityId, String action, String details) {
        logAudit(entityType, entityId, action, null, details);
    }

    private void logAudit(String entityType, String entityId, String action, String oldValue, String newValue) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        com.crimsonlogic.turfmanagementsystem.entity.User actor = null;
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails) {
            actor = ((CustomUserDetails) auth.getPrincipal()).getUser();
        }
        com.crimsonlogic.turfmanagementsystem.entity.AuditLog log = new com.crimsonlogic.turfmanagementsystem.entity.AuditLog();
        log.setEntityType(entityType);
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

    @Override
    public CoachingClassResponseDTO createCoachingClass(
            CoachingClassRequestDTO requestDTO) {

        Coach coach = coachRepository
                .findById(requestDTO.getCoachId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Coach not found"));

        if (!"ACTIVE".equalsIgnoreCase(coach.getStatus().name())) {
            throw new IllegalArgumentException(
                    "Cannot create Coaching Class using an inactive Coach");
        }

        verifyCoachSelfOrAdmin(coach.getUser().getUserId());

        TurfSport turfSport = turfSportRepository
                .findById(requestDTO.getTurfSportId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Turf Sport not found"));

        if (!"ACTIVE".equalsIgnoreCase(turfSport.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot create Coaching Class for an inactive Turf Sport");
        }

        if (turfSport.getFacility() == null || !"ACTIVE".equalsIgnoreCase(turfSport.getFacility().getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot create Coaching Class for an inactive or non-approved Facility");
        }

        if (!coach.getTurfSport().getTurfSportId()
                .equals(turfSport.getTurfSportId())) {

            throw new IllegalArgumentException(
                    "Coach is not assigned to the selected Turf Sport");
        }

        validateDates(requestDTO.getStartDate(),
                requestDTO.getEndDate());

        CoachingClass coachingClass = new CoachingClass();

        coachingClass.setCoach(coach);
        coachingClass.setTurfSport(turfSport);
        coachingClass.setName(requestDTO.getName());
        coachingClass.setDescription(requestDTO.getDescription());
        coachingClass.setClassType(requestDTO.getClassType());
        coachingClass.setRegistrationLimit(
                requestDTO.getRegistrationLimit());
        coachingClass.setFee(requestDTO.getFee());
        coachingClass.setStartDate(requestDTO.getStartDate());
        coachingClass.setEndDate(requestDTO.getEndDate());
        coachingClass.setStatus("ACTIVE");

        CoachingClass saved = coachingClassRepository.save(coachingClass);
        logAudit("COACHING_CLASS", saved.getCoachingClassId(), "CREATE", null, "ACTIVE");
        return mapToResponseDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public CoachingClassResponseDTO getCoachingClassById(
            String coachingClassId) {

        CoachingClass coachingClass =
                coachingClassRepository.findById(coachingClassId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Coaching Class not found"));

        verifyCoachingClassReadAccess(coachingClass);

        return mapToResponseDTO(coachingClass);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CoachingClassResponseDTO> getAllCoachingClasses() {

        return coachingClassRepository.findAll()
                .stream()
                .filter(this::canReadCoachingClass)
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CoachingClassResponseDTO>
            getCoachingClassesByCoach(String coachId) {

        return coachingClassRepository
                .findByCoachCoachId(coachId)
                .stream()
                .filter(this::canReadCoachingClass)
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CoachingClassResponseDTO>
            getCoachingClassesByTurfSport(String turfSportId) {

        return coachingClassRepository
                .findByTurfSportTurfSportId(turfSportId)
                .stream()
                .filter(this::canReadCoachingClass)
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    public CoachingClassResponseDTO updateCoachingClass(
            String coachingClassId,
            CoachingClassRequestDTO requestDTO) {

        CoachingClass coachingClass =
                coachingClassRepository.findById(coachingClassId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Coaching Class not found"));

        verifyCoachSelfOrAdmin(coachingClass.getCoach().getUser().getUserId());

        Coach coach = coachRepository
                .findById(requestDTO.getCoachId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Coach not found"));

        if (!coachingClass.getCoach().getCoachId()
                .equals(requestDTO.getCoachId())) {

            throw new IllegalArgumentException(
                    "Coaching Class cannot be reassigned to another Coach");
        }

        if (!"ACTIVE".equalsIgnoreCase(coach.getStatus().name())) {
            throw new IllegalArgumentException(
                    "Cannot update Coaching Class using an inactive Coach");
        }

        TurfSport turfSport = turfSportRepository
                .findById(requestDTO.getTurfSportId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Turf Sport not found"));

        if (!coachingClass.getTurfSport().getTurfSportId()
                .equals(requestDTO.getTurfSportId())) {

            throw new IllegalArgumentException(
                    "Coaching Class cannot be reassigned to another Turf Sport");
        }

        if (!"ACTIVE".equalsIgnoreCase(turfSport.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot update Coaching Class with an inactive Turf Sport");
        }

        if (turfSport.getFacility() == null || !"ACTIVE".equalsIgnoreCase(turfSport.getFacility().getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot update Coaching Class with an inactive or non-approved Facility");
        }

        if (!coach.getTurfSport().getTurfSportId()
                .equals(turfSport.getTurfSportId())) {

            throw new IllegalArgumentException(
                    "Coach is not assigned to the selected Turf Sport");
        }

        validateDates(requestDTO.getStartDate(),
                requestDTO.getEndDate());

        String oldName = coachingClass.getName();
        coachingClass.setCoach(coach);
        coachingClass.setTurfSport(turfSport);
        coachingClass.setName(requestDTO.getName());
        coachingClass.setDescription(requestDTO.getDescription());
        coachingClass.setClassType(requestDTO.getClassType());
        coachingClass.setRegistrationLimit(
                requestDTO.getRegistrationLimit());
        coachingClass.setFee(requestDTO.getFee());
        coachingClass.setStartDate(requestDTO.getStartDate());
        coachingClass.setEndDate(requestDTO.getEndDate());

        if ("INACTIVE".equalsIgnoreCase(
                coachingClass.getStatus())) {

            coachingClass.setStatus("ACTIVE");
        }

        CoachingClass saved = coachingClassRepository.save(coachingClass);
        logAudit("COACHING_CLASS", saved.getCoachingClassId(), "UPDATE", oldName, saved.getName());
        return mapToResponseDTO(saved);
    }

    @Override
    public void deactivateCoachingClass(
            String coachingClassId) {

        CoachingClass coachingClass =
                coachingClassRepository.findById(coachingClassId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Coaching Class not found"));

        verifyCoachSelfOrAdmin(coachingClass.getCoach().getUser().getUserId());

        if ("INACTIVE".equalsIgnoreCase(
                coachingClass.getStatus())) {

            throw new IllegalArgumentException(
                    "Coaching Class is already inactive");
        }

        coachingClass.setStatus("INACTIVE");

        CoachingClass saved = coachingClassRepository.save(coachingClass);
        logAudit("COACHING_CLASS", saved.getCoachingClassId(), "DEACTIVATE", "ACTIVE", "INACTIVE");
    }

    @Override
    public void activateCoachingClass(
            String coachingClassId) {

        CoachingClass coachingClass =
                coachingClassRepository.findById(coachingClassId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Coaching Class not found"));

        verifyCoachSelfOrAdmin(coachingClass.getCoach().getUser().getUserId());

        if ("ACTIVE".equalsIgnoreCase(
                coachingClass.getStatus())) {

            throw new IllegalArgumentException(
                    "Coaching Class is already active");
        }

        Coach coach = coachingClass.getCoach();
        if (coach == null || !"ACTIVE".equalsIgnoreCase(coach.getStatus().name())) {
            throw new IllegalArgumentException(
                    "Cannot activate Coaching Class with an inactive Coach");
        }

        TurfSport turfSport = coachingClass.getTurfSport();
        if (turfSport == null || !"ACTIVE".equalsIgnoreCase(turfSport.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot activate Coaching Class with an inactive Turf Sport");
        }

        if (turfSport.getFacility() == null || !"ACTIVE".equalsIgnoreCase(turfSport.getFacility().getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot activate Coaching Class with an inactive or non-approved Facility");
        }

        coachingClass.setStatus("ACTIVE");

        CoachingClass saved = coachingClassRepository.save(coachingClass);
        logAudit("COACHING_CLASS", saved.getCoachingClassId(), "ACTIVATE", "INACTIVE", "ACTIVE");
    }

    private void validateDates(
            LocalDateTime startDate,
            LocalDateTime endDate) {

        if (!startDate.isBefore(endDate)) {
            throw new IllegalArgumentException(
                    "Start date must be before end date");
        }

        if (startDate.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Coaching Class start date cannot be in the past");
        }
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<CoachingClassResponseDTO> searchCoachingClassesByName(
            String name) {

        return coachingClassRepository
                .findByNameContainingIgnoreCase(name)
                .stream()
                .filter(this::canReadCoachingClass)
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CoachingClassResponseDTO> searchCoachingClassesByCoachName(
            String name) {

        return coachingClassRepository
                .findByCoachNameContainingIgnoreCase(name)
                .stream()
                .filter(this::canReadCoachingClass)
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CoachingClassResponseDTO> searchCoachingClassesByTurfName(
            String name) {

        return coachingClassRepository
                .findByTurfSportFacilityNameContainingIgnoreCase(name)
                .stream()
                .filter(this::canReadCoachingClass)
                .map(this::mapToResponseDTO)
                .toList();
    }

    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        if (!(auth.getPrincipal() instanceof CustomUserDetails)) {
            return null;
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private void verifyCoachSelfOrAdmin(String targetUserId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        if (userDetails == null) {
            throw new AccessDeniedException("Access denied. Please authenticate.");
        }
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        if (!userDetails.getUser().getUserId().equals(targetUserId)) {
            throw new AccessDeniedException("Access denied. You can only manage your own coaching classes.");
        }
    }

    private boolean isClassEligibleForPublic(CoachingClass coachingClass) {
        if (!"ACTIVE".equalsIgnoreCase(coachingClass.getStatus())) {
            return false;
        }
        Coach coach = coachingClass.getCoach();
        if (coach == null || coach.getStatus() == null || !"ACTIVE".equalsIgnoreCase(coach.getStatus().name())) {
            return false;
        }
        TurfSport turfSport = coachingClass.getTurfSport();
        if (turfSport == null || !"ACTIVE".equalsIgnoreCase(turfSport.getStatus())) {
            return false;
        }
        if (turfSport.getFacility() == null || !"ACTIVE".equalsIgnoreCase(turfSport.getFacility().getStatus())) {
            return false;
        }
        return true;
    }

    private void verifyCoachingClassReadAccess(CoachingClass coachingClass) {
        if (isClassEligibleForPublic(coachingClass)) {
            return;
        }
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        if (userDetails == null) {
            throw new AccessDeniedException("Inactive or ineligible coaching classes are not publicly accessible.");
        }
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        if (coachingClass.getCoach() != null && coachingClass.getCoach().getUser() != null &&
                !userDetails.getUser().getUserId().equals(coachingClass.getCoach().getUser().getUserId())) {
            throw new AccessDeniedException("Access denied to inactive or ineligible coaching class.");
        }
    }

    private boolean canReadCoachingClass(CoachingClass coachingClass) {
        if (isClassEligibleForPublic(coachingClass)) {
            return true;
        }
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        if (userDetails == null) {
            return false;
        }
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return true;
        }
        return coachingClass.getCoach() != null && coachingClass.getCoach().getUser() != null &&
                userDetails.getUser().getUserId().equals(coachingClass.getCoach().getUser().getUserId());
    }

    private CoachingClassResponseDTO mapToResponseDTO(
            CoachingClass coachingClass) {

        CoachingClassResponseDTO responseDTO =
                new CoachingClassResponseDTO();

        responseDTO.setCoachingClassId(
                coachingClass.getCoachingClassId());

        responseDTO.setCoachId(
                coachingClass.getCoach().getCoachId());

        responseDTO.setTurfSportId(
                coachingClass.getTurfSport().getTurfSportId());

        responseDTO.setName(
                coachingClass.getName());

        responseDTO.setDescription(
                coachingClass.getDescription());

        responseDTO.setClassType(
                coachingClass.getClassType());

        responseDTO.setRegistrationLimit(
                coachingClass.getRegistrationLimit());

        responseDTO.setFee(
                coachingClass.getFee());

        responseDTO.setStartDate(
                coachingClass.getStartDate());

        responseDTO.setEndDate(
                coachingClass.getEndDate());

        responseDTO.setStatus(
                coachingClass.getStatus());

        return responseDTO;
    }
}