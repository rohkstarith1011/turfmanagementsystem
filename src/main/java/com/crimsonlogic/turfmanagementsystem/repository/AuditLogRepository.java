package com.crimsonlogic.turfmanagementsystem.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.crimsonlogic.turfmanagementsystem.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, String> {

    List<AuditLog> findByPerformedByUserId(String userId);

    List<AuditLog> findByEntityTypeAndEntityId(
            String entityType,
            String entityId);

    @Query(value = """
            SELECT a FROM AuditLog a
            WHERE (:entityType IS NULL OR a.entityType = :entityType)
            AND (:action IS NULL OR a.action = :action)
            AND (
                :search IS NULL
                OR LOWER(a.entityId) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(a.performedBy.name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(a.performedBy.email) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(a.oldValue) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(a.newValue) LIKE LOWER(CONCAT('%', :search, '%'))
            )
            ORDER BY a.timestamp DESC
            """,
            countQuery = """
            SELECT COUNT(a) FROM AuditLog a
            WHERE (:entityType IS NULL OR a.entityType = :entityType)
            AND (:action IS NULL OR a.action = :action)
            AND (
                :search IS NULL
                OR LOWER(a.entityId) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(a.performedBy.name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(a.performedBy.email) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(a.oldValue) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(a.newValue) LIKE LOWER(CONCAT('%', :search, '%'))
            )
            """)
    Page<AuditLog> searchAuditLogs(
            @Param("entityType") String entityType,
            @Param("action") String action,
            @Param("search") String search,
            Pageable pageable);

    @Query("SELECT DISTINCT a.entityType FROM AuditLog a ORDER BY a.entityType")
    List<String> findDistinctEntityTypes();

    @Query("SELECT DISTINCT a.action FROM AuditLog a ORDER BY a.action")
    List<String> findDistinctActions();
}