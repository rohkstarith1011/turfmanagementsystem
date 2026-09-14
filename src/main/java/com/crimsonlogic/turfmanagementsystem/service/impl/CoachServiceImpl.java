package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.CoachRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.CoachResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Coach;
import com.crimsonlogic.turfmanagementsystem.entity.TurfSport;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.CoachRepository;
import com.crimsonlogic.turfmanagementsystem.repository.RoleRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfSportRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRoleRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ICoachService;

@Service
@Transactional
public class CoachServiceImpl implements ICoachService {

    private final CoachRepository coachRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final TurfSportRepository turfSportRepository;
    private final com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService notificationService;

    public CoachServiceImpl(
            CoachRepository coachRepository,
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            RoleRepository roleRepository,
            TurfSportRepository turfSportRepository,
            com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService notificationService) {

        this.coachRepository = coachRepository;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleRepository = roleRepository;
        this.turfSportRepository = turfSportRepository;
        this.notificationService = notificationService;
    }

    @Override
    public CoachResponseDTO createCoach(CoachRequestDTO requestDTO) {

        User user = userRepository.findById(requestDTO.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getStatus() == null
                || !"ACTIVE".equalsIgnoreCase(user.getStatus().name())) {
            throw new IllegalArgumentException(
                    "Cannot create Coach profile for an inactive User");
        }

        if (!hasActiveCoachRole(user.getUserId())) {
            throw new IllegalArgumentException(
                    "User does not have an active COACH role");
        }

        verifyCoachSelfOrAdmin(user.getUserId());

        validateUserDetails(user, requestDTO);

        TurfSport turfSport = turfSportRepository
                .findById(requestDTO.getTurfSportId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "TurfSport not found"));

        if (!"ACTIVE".equalsIgnoreCase(turfSport.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot assign Coach to an inactive TurfSport");
        }
        if (!requestDTO.getSpecialization()
                .equalsIgnoreCase(turfSport.getSport().getName())) {

            throw new IllegalArgumentException(
                    "Coach specialization must match the TurfSport sport");
        }    
        Coach existingCoach = coachRepository
                .findByUserUserId(requestDTO.getUserId())
                .orElse(null);

        if (existingCoach != null) {

            if ("ACTIVE".equalsIgnoreCase(existingCoach.getStatus().name())) {
                throw new IllegalArgumentException(
                        "Coach profile already exists for this user");
            }
          
            existingCoach.setName(user.getName());
            existingCoach.setEmail(user.getEmail());
            existingCoach.setPhone(user.getPhone());
            existingCoach.setSpecialization(requestDTO.getSpecialization());
            existingCoach.setTurfSport(turfSport);
            existingCoach.setStatus(UserStatus.ACTIVE);

            Coach saved = coachRepository.save(existingCoach);
            
            com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO notif = new com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO();
            notif.setUserId(user.getUserId());
            notif.setTitle("Coaching Registration");
            notif.setMessage("Your coach profile has been successfully registered.");
            notif.setType("COACH_REGISTRATION");
            notificationService.createNotification(notif);
            
            return mapToResponseDTO(saved, false);
        }

        Coach coach = new Coach();

        coach.setUser(user);
        coach.setName(user.getName());
        coach.setEmail(user.getEmail());
        coach.setPhone(user.getPhone());
        coach.setTurfSport(turfSport);
        coach.setSpecialization(requestDTO.getSpecialization());
        coach.setStatus(UserStatus.ACTIVE);

        Coach saved = coachRepository.save(coach);
        
        com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO notif = new com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO();
        notif.setUserId(user.getUserId());
        notif.setTitle("Coaching Registration");
        notif.setMessage("Your coach profile has been successfully registered.");
        notif.setType("COACH_REGISTRATION");
        notificationService.createNotification(notif);

        return mapToResponseDTO(saved, false);
    }

    @Override
    @Transactional(readOnly = true)
    public CoachResponseDTO getCoachById(String coachId) {

        Coach coach = coachRepository.findById(coachId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Coach not found"));

        verifyCoachReadAccess(coach);

        boolean isSelfOrAdmin = isSelfOrAdmin(coach.getUser().getUserId());
        return mapToResponseDTO(coach, !isSelfOrAdmin);
    }

    @Override
    @Transactional(readOnly = true)
    public CoachResponseDTO getCoachByUserId(String userId) {

        verifyCoachSelfOrAdmin(userId);

        Coach coach = coachRepository.findByUserUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Coach profile not found for user: " + userId));

        return mapToResponseDTO(coach, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CoachResponseDTO> getAllCoaches() {

        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails != null && userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        String currentUserId = userDetails != null ? userDetails.getUser().getUserId() : null;

        return coachRepository.findAll()
                .stream()
                .filter(c -> isAdmin || currentUserId != null && currentUserId.equals(c.getUser().getUserId()) || c.getStatus() == UserStatus.ACTIVE)
                .map(c -> {
                    boolean isSelfOrAdmin = isAdmin || (currentUserId != null && currentUserId.equals(c.getUser().getUserId()));
                    return mapToResponseDTO(c, !isSelfOrAdmin);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CoachResponseDTO> getCoachesByTurfSport(String turfSportId) {

        if (!turfSportRepository.existsById(turfSportId)) {
            throw new IllegalArgumentException("TurfSport not found");
        }

        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails != null && userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        String currentUserId = userDetails != null ? userDetails.getUser().getUserId() : null;

        return coachRepository.findByTurfSportTurfSportId(turfSportId)
                .stream()
                .filter(c -> isAdmin || currentUserId != null && currentUserId.equals(c.getUser().getUserId()) || c.getStatus() == UserStatus.ACTIVE)
                .map(c -> {
                    boolean isSelfOrAdmin = isAdmin || (currentUserId != null && currentUserId.equals(c.getUser().getUserId()));
                    return mapToResponseDTO(c, !isSelfOrAdmin);
                })
                .toList();
    }

    @Override
    public CoachResponseDTO updateCoach(
            String coachId,
            CoachRequestDTO requestDTO) {

        Coach coach = coachRepository.findById(coachId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Coach not found"));

        verifyCoachSelfOrAdmin(coach.getUser().getUserId());

        if (!coach.getUser().getUserId()
                .equals(requestDTO.getUserId())) {

            throw new IllegalArgumentException(
                    "Coach cannot be reassigned to another User");
        }

        User user = userRepository.findById(requestDTO.getUserId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found"));

        if (user.getStatus() == null
                || !"ACTIVE".equalsIgnoreCase(user.getStatus().name())) {

            throw new IllegalArgumentException(
                    "Cannot update Coach for an inactive User");
        }

        if (!hasActiveCoachRole(user.getUserId())) {
            throw new IllegalArgumentException(
                    "User does not have an active COACH role");
        }

        validateUserDetails(user, requestDTO);

        TurfSport turfSport = turfSportRepository
                .findById(requestDTO.getTurfSportId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "TurfSport not found"));

        if (!"ACTIVE".equalsIgnoreCase(turfSport.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot assign Coach to an inactive TurfSport");
        }
        if (!requestDTO.getSpecialization()
                .equalsIgnoreCase(turfSport.getSport().getName())) {

            throw new IllegalArgumentException(
                    "Coach specialization must match the TurfSport sport");
        }
        coach.setName(user.getName());
        coach.setEmail(user.getEmail());
        coach.setPhone(user.getPhone());
        coach.setSpecialization(requestDTO.getSpecialization());
        coach.setTurfSport(turfSport);

        if ("INACTIVE".equalsIgnoreCase(coach.getStatus().name())) {
            coach.setStatus(
                    UserStatus.ACTIVE);
        }

        Coach saved = coachRepository.save(coach);

        return mapToResponseDTO(saved, false);
    }

    @Override
    public void deactivateCoach(String coachId) {

        Coach coach = coachRepository.findById(coachId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Coach not found"));

        verifyCoachSelfOrAdmin(coach.getUser().getUserId());

        if ("INACTIVE".equalsIgnoreCase(coach.getStatus().name())) {
            throw new IllegalArgumentException(
                    "Coach is already inactive");
        }

        coach.setStatus(
                UserStatus.INACTIVE);

        coachRepository.save(coach);

        String coachRoleId = roleRepository
                .findByRoleName("COACH")
                .orElseThrow(() -> new IllegalArgumentException(
                        "COACH role not found"))
                .getRoleId();

        UserRole userRole = userRoleRepository
                .findByUserUserId(coach.getUser().getUserId())
                .stream()
                .filter(ur -> ur.getRole().getRoleId().equals(coachRoleId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "COACH UserRole mapping not found"));

        userRole.setStatus(
                UserStatus.INACTIVE);

        userRoleRepository.save(userRole);
    }

    private boolean hasActiveCoachRole(String userId) {

        return userRoleRepository.findByUserUserId(userId)
                .stream()
                .anyMatch(userRole ->
                        "COACH".equalsIgnoreCase(
                                userRole.getRole().getRoleName())
                        && userRole.getStatus() != null
                        && "ACTIVE".equalsIgnoreCase(
                                userRole.getStatus().name()));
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
            throw new AccessDeniedException("Access denied. You can only access your own coach profile.");
        }
    }

    private void verifyCoachReadAccess(Coach coach) {
        if (coach.getStatus() == UserStatus.ACTIVE) {
            return;
        }
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        if (userDetails == null) {
            throw new AccessDeniedException("Inactive coach profiles are not publicly accessible.");
        }
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        if (!userDetails.getUser().getUserId().equals(coach.getUser().getUserId())) {
            throw new AccessDeniedException("Access denied to inactive coach profile.");
        }
    }

    private void validateUserDetails(
            User user,
            CoachRequestDTO requestDTO) {

        if (!user.getName().equals(requestDTO.getName())
                || !user.getEmail().equals(requestDTO.getEmail())
                || !user.getPhone().equals(requestDTO.getPhone())) {

            throw new IllegalArgumentException(
                    "Coach details must match the User details");
        }
    }

    private boolean isSelfOrAdmin(String targetUserId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        if (userDetails == null) return false;
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return true;
        return userDetails.getUser().getUserId().equals(targetUserId);
    }

    private CoachResponseDTO mapToResponseDTO(Coach coach, boolean stripPrivateFields) {

        CoachResponseDTO response = new CoachResponseDTO();

        response.setCoachId(coach.getCoachId());
        
        if (!stripPrivateFields) {
            response.setUserId(coach.getUser().getUserId());
            response.setEmail(coach.getEmail());
            response.setPhone(coach.getPhone());
        }

        response.setName(coach.getName());
        response.setStatus(coach.getStatus());
        response.setTurfSportId(
                coach.getTurfSport().getTurfSportId());
        response.setSpecialization(
                coach.getSpecialization());

        return response;
    }
}