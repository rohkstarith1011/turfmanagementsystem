export interface AuditLogResponseDTO {
  auditLogId: string;
  action: string;
  entityType: string;
  entityId: string;
  oldValue?: string;
  newValue?: string;
  performedByUserId?: string;
  performedByName?: string;
  timestamp: string;
}

export interface AuditLogPageResponse {
  content: AuditLogResponseDTO[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}
