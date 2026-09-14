package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CoachingClassRegistrationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.CoachingClassRegistrationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.CoachingClass;
import com.crimsonlogic.turfmanagementsystem.entity.CoachingClassRegistration;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.CoachingClassRegistrationRepository;
import com.crimsonlogic.turfmanagementsystem.repository.CoachingClassRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.RoleRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRoleRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ICoachingClassRegistrationService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CoachingClassRegistrationServiceImpl
        implements ICoachingClassRegistrationService {

    private final CoachingClassRegistrationRepository registrationRepository;
    private final CoachingClassRepository coachingClassRepository;
    private final PlayerRepository playerRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository;
    private final com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService notificationService;

    public CoachingClassRegistrationServiceImpl(
            CoachingClassRegistrationRepository registrationRepository,
            CoachingClassRepository coachingClassRepository,
            PlayerRepository playerRepository,
            UserRoleRepository userRoleRepository,
            RoleRepository roleRepository,
            com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository,
            com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService notificationService) {

        this.registrationRepository = registrationRepository;
        this.coachingClassRepository = coachingClassRepository;
        this.playerRepository = playerRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleRepository = roleRepository;
        this.auditLogRepository = auditLogRepository;
        this.notificationService = notificationService;
    }

    // =========================
    // CREATE REGISTRATION
    // =========================

    @Override
    @Transactional
    public CoachingClassRegistrationResponseDTO createRegistration(
            CoachingClassRegistrationRequestDTO requestDTO) {

        verifyRegistrationCreateAccess(requestDTO.getPlayerId());

        CoachingClass coachingClass = coachingClassRepository
                .findByIdForUpdate(requestDTO.getCoachingClassId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Coaching class not found"));

        if (!"ACTIVE".equalsIgnoreCase(coachingClass.getStatus())) {
            throw new IllegalArgumentException(
                    "Coaching class must be ACTIVE");
        }

        Player player = playerRepository
                .findById(requestDTO.getPlayerId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Player not found"));

        if (player.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException("Player must be ACTIVE");
        }

        if (!hasActivePlayerRole(player.getUser().getUserId())) {
            throw new IllegalArgumentException(
                    "Player does not have an ACTIVE PLAYER role");
        }

        java.util.Optional<CoachingClassRegistration> existingOpt =
                registrationRepository
                        .findByCoachingClassCoachingClassIdAndPlayerPlayerId(
                                coachingClass.getCoachingClassId(),
                                player.getPlayerId());

        CoachingClassRegistration registrationToSave;
        boolean isReactivation = false;

        if (existingOpt.isPresent()) {
            CoachingClassRegistration existing = existingOpt.get();
            if ("ACTIVE".equalsIgnoreCase(existing.getStatus())) {
                throw new IllegalArgumentException(
                        "Player is already registered for this coaching class");
            }

            long activeRegistrations =
                    registrationRepository.countActiveByCoachingClassId(
                            coachingClass.getCoachingClassId());

            if (activeRegistrations >= coachingClass.getRegistrationLimit()) {
                throw new IllegalArgumentException(
                        "Coaching class registration limit is full");
            }

            existing.setStatus("ACTIVE");
            existing.setRegistrationDate(LocalDateTime.now());
            registrationToSave = existing;
            isReactivation = true;
        } else {
            long activeRegistrations =
                    registrationRepository.countActiveByCoachingClassId(
                            coachingClass.getCoachingClassId());

            if (activeRegistrations >= coachingClass.getRegistrationLimit()) {
                throw new IllegalArgumentException(
                        "Coaching class registration limit is full");
            }

            CoachingClassRegistration registration =
                    new CoachingClassRegistration();

            registration.setCoachingClass(coachingClass);
            registration.setPlayer(player);
            registration.setRegistrationDate(LocalDateTime.now());
            registration.setStatus("ACTIVE");
            registrationToSave = registration;
        }

        CoachingClassRegistration savedRegistration;
        try {
            savedRegistration = registrationRepository.saveAndFlush(registrationToSave);
        } catch (org.springframework.dao.DataIntegrityViolationException dive) {
            throw new IllegalArgumentException(
                    "Duplicate registration detected or registration constraint violated");
        }

        logAudit("COACHING_REGISTRATION", savedRegistration.getCoachingClassRegistrationId(),
                isReactivation ? "REACTIVATE" : "CREATE",
                isReactivation ? "INACTIVE" : null,
                "ACTIVE");
        com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO notif = new com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO();
        notif.setUserId(player.getUser().getUserId());
        notif.setTitle("Coaching Class Registration");
        notif.setMessage("You have successfully registered for " + coachingClass.getName());
        notif.setType("COACHING_REGISTRATION");
        notificationService.createNotification(notif);

        return mapToResponseDTO(savedRegistration);
    }

    // =========================
    // GET BY ID
    // =========================

    @Override
    @Transactional(readOnly = true)
    public CoachingClassRegistrationResponseDTO getRegistrationById(
            String registrationId) {

        CoachingClassRegistration registration =
                registrationRepository.findById(registrationId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Registration not found"));

        verifyRegistrationReadAccess(registration);

        return mapToResponseDTO(registration);
    }

    // =========================
    // GET ALL
    // =========================

    @Override
    @Transactional(readOnly = true)
    public List<CoachingClassRegistrationResponseDTO>
    getAllRegistrations() {

        verifyAdminAccess();

        return registrationRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    // =========================
    // GET BY COACHING CLASS
    // =========================

    @Override
    @Transactional(readOnly = true)
    public List<CoachingClassRegistrationResponseDTO>
    getRegistrationsByCoachingClass(String coachingClassId) {

        verifyCoachOrAdmin(coachingClassId);

        return registrationRepository
                .findByCoachingClassCoachingClassId(coachingClassId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    // =========================
    // GET BY PLAYER
    // =========================

    @Override
    @Transactional(readOnly = true)
    public List<CoachingClassRegistrationResponseDTO>
    getRegistrationsByPlayer(String playerId) {

        verifyPlayerOrAdmin(playerId);

        return registrationRepository
                .findByPlayerPlayerId(playerId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    // =========================
    // SEARCH BY COACHING CLASS NAME
    // =========================

    @Override
    @Transactional(readOnly = true)
    public List<CoachingClassRegistrationResponseDTO>
    searchRegistrationsByCoachingClassName(String name) {

        verifyAdminAccess();

        return registrationRepository
                .findByCoachingClassNameContainingIgnoreCase(name)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    // =========================
    // SEARCH BY PLAYER NAME
    // =========================

    @Override
    @Transactional(readOnly = true)
    public List<CoachingClassRegistrationResponseDTO>
    searchRegistrationsByPlayerName(String name) {

        verifyAdminAccess();

        return registrationRepository
                .findByPlayerNameContainingIgnoreCase(name)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    // =========================
    // UPDATE REGISTRATION
    // =========================

    @Override
    @Transactional
    public CoachingClassRegistrationResponseDTO updateRegistration(
            String registrationId,
            CoachingClassRegistrationRequestDTO requestDTO) {

        CoachingClassRegistration registration =
                registrationRepository.findById(registrationId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Registration not found"));

        verifyRegistrationReadAccess(registration);

        // Registration cannot be moved to another class
        if (!registration.getCoachingClass()
                .getCoachingClassId()
                .equals(requestDTO.getCoachingClassId())) {

            throw new IllegalArgumentException(
                    "Coaching class cannot be changed");
        }

        // Registration cannot be assigned to another player
        if (!registration.getPlayer()
                .getPlayerId()
                .equals(requestDTO.getPlayerId())) {

            throw new IllegalArgumentException(
                    "Player cannot be changed");
        }

        CoachingClass coachingClass =
                coachingClassRepository.findByIdForUpdate(registration.getCoachingClass().getCoachingClassId())
                        .orElseThrow(() -> new IllegalArgumentException("Coaching class not found"));

        Player player =
                registration.getPlayer();

        if (!"ACTIVE".equalsIgnoreCase(
                coachingClass.getStatus())) {

            throw new IllegalArgumentException(
                    "Coaching class must be ACTIVE");
        }

        if (player.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException("Player must be ACTIVE");
        }

        if (!hasActivePlayerRole(
                player.getUser().getUserId())) {

            throw new IllegalArgumentException(
                    "Player does not have an ACTIVE PLAYER role");
        }

        // Reactivate an inactive registration
        if ("INACTIVE".equalsIgnoreCase(
                registration.getStatus())) {

            long activeRegistrations =
                    registrationRepository.countActiveByCoachingClassId(
                            coachingClass.getCoachingClassId());

            if (activeRegistrations >=
                    coachingClass.getRegistrationLimit()) {

                throw new IllegalArgumentException(
                        "Coaching class registration limit is full");
            }

            registration.setStatus("ACTIVE");
        }

        CoachingClassRegistration updatedRegistration =
                registrationRepository.saveAndFlush(registration);

        logAudit("COACHING_REGISTRATION", updatedRegistration.getCoachingClassRegistrationId(), "UPDATE", null, updatedRegistration.getStatus());

        return mapToResponseDTO(updatedRegistration);
    }

    // =========================
    // DEACTIVATE
    // =========================

    @Override
    @Transactional
    public void deactivateRegistration(
            String registrationId) {

        CoachingClassRegistration registration =
                registrationRepository.findById(registrationId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Registration not found"));

        verifyRegistrationReadAccess(registration);

        if ("INACTIVE".equalsIgnoreCase(
                registration.getStatus())) {

            throw new IllegalArgumentException(
                    "Registration is already INACTIVE");
        }

        registration.setStatus("INACTIVE");

        registrationRepository.save(registration);
        logAudit("COACHING_REGISTRATION", registration.getCoachingClassRegistrationId(), "DEACTIVATE", "ACTIVE", "INACTIVE");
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
        log.setTimestamp(LocalDateTime.now());
        auditLogRepository.save(log);
    }

    // =========================
    // CHECK ACTIVE PLAYER ROLE
    // =========================

    private boolean hasActivePlayerRole(String userId) {

        Role playerRole =
                roleRepository
                        .findByRoleName("PLAYER")
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "PLAYER role not found"));

        return userRoleRepository
                .findByUserUserId(userId)
                .stream()
                .anyMatch(userRole ->
                        userRole.getRole().getRoleId()
                                .equals(playerRole.getRoleId())
                        && userRole.getStatus() == UserStatus.ACTIVE);
    }

    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new AccessDeniedException("Access denied. Please authenticate.");
        }
        if (!(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("Access denied. Invalid authentication.");
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private void verifyAdminAccess() {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin) {
            throw new AccessDeniedException("Only administrators can access this resource.");
        }
    }

    private void verifyRegistrationReadAccess(CoachingClassRegistration registration) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        String authenticatedUserId = userDetails.getUser().getUserId();
        
        if (registration.getPlayer().getUser().getUserId().equals(authenticatedUserId)) {
            return;
        }
        
        if (registration.getCoachingClass().getCoach().getUser().getUserId().equals(authenticatedUserId)) {
            return;
        }
        throw new AccessDeniedException("Access denied. You can only access your own registrations or registrations for your classes.");
    }

    private void verifyRegistrationCreateAccess(String playerId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        Player player = playerRepository.findById(playerId).orElseThrow(() -> new IllegalArgumentException("Player not found"));
        if (!player.getUser().getUserId().equals(userDetails.getUser().getUserId())) {
            throw new AccessDeniedException("Access denied. You can only register for yourself.");
        }
    }

    private void verifyCoachOrAdmin(String coachingClassId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        CoachingClass coachingClass = coachingClassRepository.findById(coachingClassId)
                .orElseThrow(() -> new IllegalArgumentException("Coaching class not found"));
        if (!coachingClass.getCoach().getUser().getUserId().equals(userDetails.getUser().getUserId())) {
            throw new AccessDeniedException("Access denied. You can only access registrations for your own classes.");
        }
    }

    private void verifyPlayerOrAdmin(String playerId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        Player player = playerRepository.findById(playerId).orElseThrow(() -> new IllegalArgumentException("Player not found"));
        if (!player.getUser().getUserId().equals(userDetails.getUser().getUserId())) {
            throw new AccessDeniedException("Access denied. You can only access your own registrations.");
        }
    }

    // =========================
    // MAP ENTITY → RESPONSE DTO
    // =========================

    private CoachingClassRegistrationResponseDTO
    mapToResponseDTO(
            CoachingClassRegistration registration) {

        CoachingClassRegistrationResponseDTO response =
                new CoachingClassRegistrationResponseDTO();

        response.setCoachingClassRegistrationId(
                registration.getCoachingClassRegistrationId());

        response.setCoachingClassId(
                registration.getCoachingClass()
                        .getCoachingClassId());

        response.setPlayerId(
                registration.getPlayer()
                        .getPlayerId());

        response.setRegistrationDate(
                registration.getRegistrationDate());

        response.setStatus(
                registration.getStatus());

        return response;
    }
}