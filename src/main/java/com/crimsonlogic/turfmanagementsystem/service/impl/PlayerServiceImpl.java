package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PlayerRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.PlayerResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.RoleRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRoleRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IPlayerService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
@Transactional
public class PlayerServiceImpl implements IPlayerService {

    private final PlayerRepository playerRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;

    public PlayerServiceImpl(
            PlayerRepository playerRepository,
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            RoleRepository roleRepository) {

        this.playerRepository = playerRepository;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    public PlayerResponseDTO createPlayer(PlayerRequestDTO requestDTO) {

        verifyPlayerSelfOrAdmin(requestDTO.getUserId());
        
        User user = getActiveUser(requestDTO.getUserId());

        validatePlayerRole(user.getUserId());

        validateUserDetails(user, requestDTO);

        Player existingPlayer = playerRepository
                .findByUserUserId(user.getUserId())
                .orElse(null);

        if (existingPlayer != null) {

            if (existingPlayer.getStatus() == UserStatus.ACTIVE) {
                throw new IllegalArgumentException(
                        "Player profile already exists for this user");
            }

            existingPlayer.setName(requestDTO.getName());
            existingPlayer.setEmail(requestDTO.getEmail());
            existingPlayer.setPhone(requestDTO.getPhone());
            existingPlayer.setLocality(requestDTO.getLocality());
            existingPlayer.setSkillLevel(requestDTO.getSkillLevel());
            existingPlayer.setPreferredSports(
                    requestDTO.getPreferredSports());
            existingPlayer.setStatus(UserStatus.ACTIVE);

            return mapToResponseDTO(
                    playerRepository.save(existingPlayer), false);
        }

        Player player = new Player();

        player.setUser(user);
        player.setName(requestDTO.getName());
        player.setEmail(requestDTO.getEmail());
        player.setPhone(requestDTO.getPhone());
        player.setLocality(requestDTO.getLocality());
        player.setSkillLevel(requestDTO.getSkillLevel());
        player.setPreferredSports(requestDTO.getPreferredSports());
        player.setStatus(UserStatus.ACTIVE);

        return mapToResponseDTO(
                playerRepository.save(player), false);
    }

    @Override
    @Transactional(readOnly = true)
    public PlayerResponseDTO getPlayerById(String playerId) {

        Player player = playerRepository.findById(playerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Player not found"));
                                
        verifyPlayerSelfOrAdmin(player.getUser().getUserId());

        return mapToResponseDTO(player, false);
    }

    @Override
    @Transactional(readOnly = true)
    public PlayerResponseDTO getPlayerByUserId(String userId) {

        verifyPlayerSelfOrAdmin(userId);

        Player player = playerRepository.findByUserUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Player profile not found for user: " + userId));

        return mapToResponseDTO(player, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerResponseDTO> getAllPlayers() {

        verifyAdminAccess();

        return playerRepository.findAll()
                .stream()
                .map(player -> mapToResponseDTO(player, false))
                .collect(Collectors.toList());
    }

    @Override
    public PlayerResponseDTO updatePlayer(
            String playerId,
            PlayerRequestDTO requestDTO) {

        Player player = playerRepository.findById(playerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Player not found"));

        verifyPlayerSelfOrAdmin(player.getUser().getUserId());

        User user = getActiveUser(requestDTO.getUserId());

        if (!player.getUser().getUserId()
                .equals(user.getUserId())) {

            throw new IllegalArgumentException(
                    "Player cannot be reassigned to another user");
        }

        validatePlayerRole(user.getUserId());

        validateUserDetails(user, requestDTO);

        player.setName(requestDTO.getName());
        player.setEmail(requestDTO.getEmail());
        player.setPhone(requestDTO.getPhone());
        player.setLocality(requestDTO.getLocality());
        player.setSkillLevel(requestDTO.getSkillLevel());
        player.setPreferredSports(
                requestDTO.getPreferredSports());

        if (player.getStatus() == UserStatus.INACTIVE) {
            player.setStatus(UserStatus.ACTIVE);
        }

        return mapToResponseDTO(
                playerRepository.save(player), false);
    }

    @Override
    public void deactivatePlayer(String playerId) {

        Player player = playerRepository.findById(playerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Player not found"));

        verifyPlayerSelfOrAdmin(player.getUser().getUserId());

        if (player.getStatus() == UserStatus.INACTIVE) {
            throw new IllegalArgumentException(
                    "Player is already inactive");
        }

        player.setStatus(UserStatus.INACTIVE);

        playerRepository.save(player);
    }

    private User getActiveUser(String userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "User is inactive");
        }

        return user;
    }

    private void validatePlayerRole(String userId) {

        Role playerRole = roleRepository
                .findByRoleName("PLAYER")
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "PLAYER role not found"));

        List<UserRole> userRoles =
                userRoleRepository.findByUserUserId(userId);

        boolean hasActivePlayerRole = userRoles
                .stream()
                .anyMatch(userRole ->
                        userRole.getRole().getRoleId()
                                .equals(playerRole.getRoleId())
                        && userRole.getStatus() == UserStatus.ACTIVE);

        if (!hasActivePlayerRole) {
            throw new IllegalArgumentException(
                    "User does not have an active PLAYER role");
        }
    }

    private void validateUserDetails(
            User user,
            PlayerRequestDTO requestDTO) {

        if (!user.getName().equals(requestDTO.getName())) {
            throw new IllegalArgumentException(
                    "Player name must match user name");
        }

        if (!user.getEmail().equalsIgnoreCase(
                requestDTO.getEmail())) {

            throw new IllegalArgumentException(
                    "Player email must match user email");
        }

        if (!user.getPhone().equals(requestDTO.getPhone())) {
            throw new IllegalArgumentException(
                    "Player phone must match user phone");
        }
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<PlayerResponseDTO> getPlayersByName(String name) {
        
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        return playerRepository
                .findByNameContainingIgnoreCase(name)
                .stream()
                .map(player -> mapToResponseDTO(player, !isAdmin))
                .collect(Collectors.toList());
    }

    private PlayerResponseDTO mapToResponseDTO(Player player, boolean stripPrivateFields) {

        PlayerResponseDTO responseDTO = new PlayerResponseDTO();

        responseDTO.setPlayerId(player.getPlayerId());
        
        if (!stripPrivateFields) {
            responseDTO.setUserId(player.getUser().getUserId());
            responseDTO.setEmail(player.getEmail());
            responseDTO.setPhone(player.getPhone());
        }
        
        responseDTO.setName(player.getName());
        responseDTO.setStatus(player.getStatus());
        responseDTO.setLocality(player.getLocality());
        responseDTO.setSkillLevel(player.getSkillLevel());
        responseDTO.setPreferredSports(player.getPreferredSports());

        return responseDTO;
    }

    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("Unable to verify user identity.");
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private void verifyAdminAccess() {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin) {
            throw new AccessDeniedException("Only administrators can access this resource globally.");
        }
    }

    private void verifyPlayerSelfOrAdmin(String targetUserId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }
        boolean isPlayer = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PLAYER"));
        if (!isPlayer) {
            throw new AccessDeniedException("Access denied. Only genuine players can access or modify player profiles.");
        }
        if (!userDetails.getUser().getUserId().equals(targetUserId)) {
            throw new AccessDeniedException("Access denied. You can only modify or access your own player profile.");
        }
    }
}