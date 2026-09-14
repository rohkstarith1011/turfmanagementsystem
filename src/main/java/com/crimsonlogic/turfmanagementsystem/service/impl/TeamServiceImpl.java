package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TeamRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.TeamResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.Sport;
import com.crimsonlogic.turfmanagementsystem.entity.Team;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.entity.TeamPlayer;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SportRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TeamPlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TeamRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.ITeamService;

@Service
@Transactional
public class TeamServiceImpl implements ITeamService {

    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final SportRepository sportRepository;
    private final TeamPlayerRepository teamPlayerRepository;
    private final com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository;

    public TeamServiceImpl(
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            SportRepository sportRepository,
            TeamPlayerRepository teamPlayerRepository,
            com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository auditLogRepository) {

        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.sportRepository = sportRepository;
        this.teamPlayerRepository = teamPlayerRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public TeamResponseDTO createTeam(TeamRequestDTO requestDTO) {

        Player player = playerRepository.findById(requestDTO.getCreatedBy())
                .orElseThrow(() ->
                        new IllegalArgumentException("Player not found"));

        verifyPlayerIdentityForCreate(player.getPlayerId());

        if (player.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Cannot create Team using an inactive Player");
        }

        Sport sport = sportRepository.findById(requestDTO.getSportId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Sport not found"));

        if (!"ACTIVE".equalsIgnoreCase(sport.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot create Team for an inactive Sport");
        }

        Team team = new Team();

        team.setName(requestDTO.getName());
        team.setDescription(requestDTO.getDescription());
        team.setSport(sport);
        team.setCreatedBy(player);
        team.setStatus("ACTIVE");
        team.setCreatedAt(LocalDateTime.now());

        Team saved = teamRepository.save(team);

        TeamPlayer creatorMembership = new TeamPlayer();
        creatorMembership.setTeam(saved);
        creatorMembership.setPlayer(player);
        creatorMembership.setJoinedAt(LocalDateTime.now());
        creatorMembership.setStatus("ACTIVE");
        teamPlayerRepository.save(creatorMembership);

        logAudit("TEAM", saved.getTeamId(), "CREATE", null, "ACTIVE");
        return mapToResponseDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TeamResponseDTO getTeamById(String teamId) {

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Team not found"));

        return mapToResponseDTO(team);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeamResponseDTO> getAllTeams() {

        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (!isAdmin) {
            throw new AccessDeniedException("Only administrators can access all teams globally.");
        }

        return teamRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeamResponseDTO> getTeamsByPlayer(String playerId) {

        verifyPlayerAccess(playerId);

        return teamRepository.findByCreatedByPlayerId(playerId)
                .stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeamResponseDTO> getTeamsBySport(String sportId) {

        return teamRepository.findBySportSportId(sportId)
                .stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeamResponseDTO> getTeamsByName(String name) {

        return teamRepository.findByNameContainingIgnoreCase(name)
                .stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public TeamResponseDTO updateTeam(
            String teamId,
            TeamRequestDTO requestDTO) {

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Team not found"));

        verifyCaptainMutationAccess(team);

        Player player = playerRepository.findById(requestDTO.getCreatedBy())
                .orElseThrow(() ->
                        new IllegalArgumentException("Player not found"));

        if (!team.getCreatedBy().getPlayerId()
                .equals(player.getPlayerId())) {

            throw new IllegalArgumentException(
                    "Team cannot be reassigned to another Player");
        }

        if (player.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Cannot update Team using an inactive Player");
        }

        Sport sport = sportRepository.findById(requestDTO.getSportId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Sport not found"));

        if (!"ACTIVE".equalsIgnoreCase(sport.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot update Team with an inactive Sport");
        }

        String oldName = team.getName();
        team.setName(requestDTO.getName());
        team.setDescription(requestDTO.getDescription());
        team.setSport(sport);

        if ("INACTIVE".equalsIgnoreCase(team.getStatus())) {
            team.setStatus("ACTIVE");
        }

        Team saved = teamRepository.save(team);
        logAudit("TEAM", saved.getTeamId(), "UPDATE", oldName, saved.getName());
        return mapToResponseDTO(saved);
    }

    @Override
    public void deactivateTeam(String teamId) {

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Team not found"));

        verifyCaptainMutationAccess(team);

        if ("INACTIVE".equalsIgnoreCase(team.getStatus())) {
            throw new IllegalArgumentException(
                    "Team is already inactive");
        }

        team.setStatus("INACTIVE");

        Team saved = teamRepository.save(team);
        logAudit("TEAM", saved.getTeamId(), "DEACTIVATE", "ACTIVE", "INACTIVE");
    }

    private TeamResponseDTO mapToResponseDTO(Team team) {

        TeamResponseDTO responseDTO = new TeamResponseDTO();

        responseDTO.setTeamId(team.getTeamId());
        responseDTO.setName(team.getName());
        responseDTO.setDescription(team.getDescription());
        responseDTO.setSportId(team.getSport().getSportId());
        responseDTO.setCreatedBy(team.getCreatedBy().getPlayerId());
        responseDTO.setStatus(team.getStatus());
        responseDTO.setCreatedAt(team.getCreatedAt());

        return responseDTO;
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
        if (!team.getCreatedBy().getUser().getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("Only the team captain can modify the team.");
        }
    }

    private void verifyPlayerIdentityForCreate(String requestedPlayerId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }

        String currentUserId = userDetails.getUser().getUserId();
        Player player = playerRepository.findById(requestedPlayerId)
                .orElseThrow(() -> new IllegalArgumentException("Player not found"));
        if (!player.getUser().getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("Cannot create a team for another player.");
        }
    }

    private void verifyPlayerAccess(String playerId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return;

        Player player = playerRepository.findById(playerId)
            .orElseThrow(() -> new IllegalArgumentException("Player not found"));
            
        if (!player.getUser().getUserId().equals(userDetails.getUser().getUserId())) {
            throw new AccessDeniedException("You do not have permission to view this player's data.");
        }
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