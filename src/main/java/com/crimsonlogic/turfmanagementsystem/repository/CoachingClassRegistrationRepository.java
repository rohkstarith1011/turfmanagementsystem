package com.crimsonlogic.turfmanagementsystem.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.crimsonlogic.turfmanagementsystem.entity.CoachingClassRegistration;

public interface CoachingClassRegistrationRepository
        extends JpaRepository<CoachingClassRegistration, String> {

    List<CoachingClassRegistration> findByCoachingClassCoachingClassId(
            String coachingClassId);

    List<CoachingClassRegistration> findByPlayerPlayerId(
            String playerId);

    boolean existsByCoachingClassCoachingClassIdAndPlayerPlayerId(
            String coachingClassId,
            String playerId);

    java.util.Optional<CoachingClassRegistration>
    findByCoachingClassCoachingClassIdAndPlayerPlayerId(
            String coachingClassId,
            String playerId);

    @org.springframework.data.jpa.repository.Query("""
            SELECT COUNT(r)
            FROM CoachingClassRegistration r
            WHERE r.coachingClass.coachingClassId = :classId
            AND UPPER(r.status) = 'ACTIVE'
            """)
    long countActiveByCoachingClassId(
            @org.springframework.data.repository.query.Param("classId") String classId);
    
    List<CoachingClassRegistration>
    findByCoachingClassNameContainingIgnoreCase(String name);

    List<CoachingClassRegistration>
    findByPlayerNameContainingIgnoreCase(String name);
}