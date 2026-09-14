package com.crimsonlogic.turfmanagementsystem.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.crimsonlogic.turfmanagementsystem.entity.CoachingClass;

public interface CoachingClassRepository extends JpaRepository<CoachingClass, String> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT c FROM CoachingClass c WHERE c.coachingClassId = :id")
    java.util.Optional<CoachingClass> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") String id);

    List<CoachingClass> findByCoachCoachId(String coachId);

    List<CoachingClass> findByTurfSportTurfSportId(String turfSportId);

    List<CoachingClass> findByNameContainingIgnoreCase(String name);

    List<CoachingClass> findByCoachNameContainingIgnoreCase(String name);

    List<CoachingClass> findByTurfSportFacilityNameContainingIgnoreCase(String name);
}