package com.crimsonlogic.turfmanagementsystem.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;

public interface PlayingAreaRepository extends JpaRepository<PlayingArea, String> {

    List<PlayingArea> findByFacilityFacilityId(String facilityId);

    List<PlayingArea> findByTurfSportTurfSportId(String turfSportId);
    
    List<PlayingArea> findByNameContainingIgnoreCase(String name);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT p FROM PlayingArea p WHERE p.playingAreaId = :id")
    java.util.Optional<PlayingArea> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") String id);
}