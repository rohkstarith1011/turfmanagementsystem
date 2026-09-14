package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TeamPlayerRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.TeamPlayerResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.Team;
import com.crimsonlogic.turfmanagementsystem.entity.TeamPlayer;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TeamPlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TeamRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ITeamPlayerService;

@Service
@Transactional
public class TeamPlayerServiceImpl implements ITeamPlayerService {

    private final TeamPlayerRepository teamPlayerRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository;

    public TeamPlayerServiceImpl(
            TeamPlayerRepository teamPlayerRepository,
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository) {

        this.teamPlayerRepository = teamPlayerRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public TeamPlayerResponseDTO addPlayerToTeam(
            TeamPlayerRequestDTO requestDTO) {

        Team team = teamRepository.findById(requestDTO.getTeamId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Team not found"));

        Player targetPlayer = playerRepository.findById(requestDTO.getPlayerId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Player not found"));

        verifyCaptainMutationAccess(team);

        if (!"ACTIVE".equalsIgnoreCase(team.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot add player to an inactive Team");
        }

        Player player = targetPlayer;

        if (player.getStatus() == null
                || !player.getStatus().name().equalsIgnoreCase("ACTIVE")) {

            throw new IllegalArgumentException(
                    "Cannot add an inactive Player to a Team");
        }

        /*
         * Existing membership:
         * ACTIVE   -> already a member
         * INACTIVE -> reactivate same membership
         */
        TeamPlayer existing =
                teamPlayerRepository
                        .findByTeamTeamIdAndPlayerPlayerId(
                                requestDTO.getTeamId(),
                                requestDTO.getPlayerId())
                        .orElse(null);

        if (existing != null) {

            if ("ACTIVE".equalsIgnoreCase(existing.getStatus())) {
                throw new IllegalArgumentException(
                        "Player is already a member of this Team");
            }

            existing.setStatus("ACTIVE");

            TeamPlayer saved =
                    teamPlayerRepository.save(existing);
            logAudit("TEAM_PLAYER", saved.getTeamPlayerId(), "REACTIVATE", "INACTIVE", "ACTIVE");

            return mapToResponseDTO(saved);
        }

        TeamPlayer teamPlayer = new TeamPlayer();

        teamPlayer.setTeam(team);
        teamPlayer.setPlayer(player);
        teamPlayer.setJoinedAt(LocalDateTime.now());
        teamPlayer.setStatus("ACTIVE");

        TeamPlayer saved;
        try {
            saved = teamPlayerRepository.saveAndFlush(teamPlayer);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new IllegalArgumentException("Player is already a member of this Team", ex);
        }

        logAudit("TEAM_PLAYER", saved.getTeamPlayerId(), "ADD", null, "ACTIVE");

        return mapToResponseDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TeamPlayerResponseDTO getTeamPlayerById(
            String teamPlayerId) {

        TeamPlayer teamPlayer =
                teamPlayerRepository.findById(teamPlayerId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "TeamPlayer membership not found"));

        return mapToResponseDTO(teamPlayer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeamPlayerResponseDTO> getAllTeamPlayers() {

        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (!isAdmin) {
            throw new AccessDeniedException("Only administrators can access all team players globally.");
        }

        return teamPlayerRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeamPlayerResponseDTO> getPlayersByTeam(
            String teamId) {

        if (!teamRepository.existsById(teamId)) {
            throw new IllegalArgumentException("Team not found");
        }

        return teamPlayerRepository
                .findByTeamTeamId(teamId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeamPlayerResponseDTO> getTeamsByPlayer(
            String playerId) {

        if (!playerRepository.existsById(playerId)) {
            throw new IllegalArgumentException("Player not found");
        }

        return teamPlayerRepository
                .findByPlayerPlayerId(playerId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    public void removePlayerFromTeam(
            String teamPlayerId) {

        TeamPlayer teamPlayer =
                teamPlayerRepository.findById(teamPlayerId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "TeamPlayer membership not found"));

        verifyCaptainOrSelfMutationAccess(teamPlayer.getTeam(), teamPlayer.getPlayer());

        if (teamPlayer.getTeam().getCreatedBy().getPlayerId()
                .equals(teamPlayer.getPlayer().getPlayerId())) {
            throw new IllegalArgumentException(
                    "The team captain cannot be removed from the team");
        }

        if ("INACTIVE".equalsIgnoreCase(
                teamPlayer.getStatus())) {

            throw new IllegalArgumentException(
                    "Player is already removed from this Team");
        }

        teamPlayer.setStatus("INACTIVE");

        TeamPlayer saved = teamPlayerRepository.save(teamPlayer);
        logAudit("TEAM_PLAYER", saved.getTeamPlayerId(), "REMOVE", "ACTIVE", "INACTIVE");
    }

    private TeamPlayerResponseDTO mapToResponseDTO(
            TeamPlayer teamPlayer) {

        TeamPlayerResponseDTO response =
                new TeamPlayerResponseDTO();

        response.setTeamPlayerId(
                teamPlayer.getTeamPlayerId());

        response.setTeamId(
                teamPlayer.getTeam().getTeamId());

        response.setPlayerId(
                teamPlayer.getPlayer().getPlayerId());

        response.setJoinedAt(
                teamPlayer.getJoinedAt());

        response.setStatus(
                teamPlayer.getStatus());

        return response;
    }

    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("Unable to verify user identity.");
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private void verifyCaptainMutationAccess(Team team) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }

        String currentUserId = userDetails.getUser().getUserId();
        
        if (team.getCreatedBy().getUser().getUserId().equals(currentUserId)) {
            return;
        }

        throw new AccessDeniedException("Only the team captain can add players to the team.");
    }

    private void verifyCaptainOrSelfMutationAccess(Team team, Player targetPlayer) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }

        String currentUserId = userDetails.getUser().getUserId();
        
        // Captain can modify
        if (team.getCreatedBy().getUser().getUserId().equals(currentUserId)) {
            return;
        }
        
        // The player themselves can leave
        if (targetPlayer.getUser().getUserId().equals(currentUserId)) {
            return;
        }

        throw new AccessDeniedException("Only the team captain or the player themselves can perform this action.");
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
}