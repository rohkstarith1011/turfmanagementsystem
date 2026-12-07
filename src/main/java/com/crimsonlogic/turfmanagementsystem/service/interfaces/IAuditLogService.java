package com.crimsonlogic.turfmanagementsystem.service.interfaces;

import java.util.List;

import org.springframework.data.domain.Page;

import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AuditLogResponseDTO;

public interface IAuditLogService {

    Page<AuditLogResponseDTO> getAuditLogs(
            String entityType,
            String action,
            String search,
            int page,
            int size);

    List<String> getEntityTypes();

    List<String> getActions();
}
