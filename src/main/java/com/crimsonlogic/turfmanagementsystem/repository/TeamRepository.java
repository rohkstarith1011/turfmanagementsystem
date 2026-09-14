package com.crimsonlogic.turfmanagementsystem.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.crimsonlogic.turfmanagementsystem.entity.Team;

import jakarta.persistence.LockModeType;

public interface TeamRepository extends JpaRepository<Team, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Team t WHERE t.teamId = :teamId")
    Optional<Team> findByTeamIdForUpdate(@Param("teamId") String teamId);

    List<Team> findByCreatedByPlayerId(String playerId);

    List<Team> findBySportSportId(String sportId);

    List<Team> findByNameContainingIgnoreCase(String name);
}