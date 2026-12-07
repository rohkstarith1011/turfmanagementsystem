package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AuditLogResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.AuditLog;
import com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IAuditLogService;

@Service
public class AuditLogServiceImpl implements IAuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLogResponseDTO> getAuditLogs(
            String entityType,
            String action,
            String search,
            int page,
            int size) {

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        Page<AuditLog> auditLogs = auditLogRepository.searchAuditLogs(
                normalize(entityType),
                normalize(action),
                normalize(search),
                PageRequest.of(safePage, safeSize));

        return auditLogs.map(this::mapToResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getEntityTypes() {
        return auditLogRepository.findDistinctEntityTypes();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getActions() {
        return auditLogRepository.findDistinctActions();
    }

    private AuditLogResponseDTO mapToResponseDTO(AuditLog auditLog) {
        AuditLogResponseDTO responseDTO = new AuditLogResponseDTO();
        responseDTO.setAuditLogId(auditLog.getAuditLogId());
        responseDTO.setAction(auditLog.getAction());
        responseDTO.setEntityType(auditLog.getEntityType());
        responseDTO.setEntityId(auditLog.getEntityId());
        responseDTO.setOldValue(auditLog.getOldValue());
        responseDTO.setNewValue(auditLog.getNewValue());
        responseDTO.setTimestamp(auditLog.getTimestamp());

        if (auditLog.getPerformedBy() != null) {
            responseDTO.setPerformedByUserId(auditLog.getPerformedBy().getUserId());
            responseDTO.setPerformedByName(auditLog.getPerformedBy().getName());
        } else {
            responseDTO.setPerformedByName("System");
        }

        return responseDTO;
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
