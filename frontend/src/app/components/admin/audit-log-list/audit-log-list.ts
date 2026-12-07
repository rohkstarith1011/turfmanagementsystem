import { Component, OnInit } from '@angular/core';
import { AuditLogService } from '../../../services/audit-log';
import { AuditLogResponseDTO } from '../../../models/audit-log.model';

@Component({
  selector: 'app-audit-log-list',
  standalone: false,
  templateUrl: './audit-log-list.html',
  styleUrl: './audit-log-list.css'
})
export class AuditLogList implements OnInit {
  logs: AuditLogResponseDTO[] = [];
  entityTypes: string[] = [];
  actions: string[] = [];

  entityTypeFilter = '';
  actionFilter = '';
  searchFilter = '';

  page = 0;
  size = 20;
  totalElements = 0;
  totalPages = 0;
  loading = true;
  errorMessage = '';

  showDetailModal = false;
  selectedLog: AuditLogResponseDTO | null = null;

  constructor(private auditLogService: AuditLogService) {}

  ngOnInit(): void {
    this.loadFilterOptions();
    this.loadAuditLogs();
  }

  loadFilterOptions(): void {
    this.auditLogService.getEntityTypes().subscribe({
      next: (entityTypes) => (this.entityTypes = entityTypes || []),
      error: () => (this.entityTypes = [])
    });

    this.auditLogService.getActions().subscribe({
      next: (actions) => (this.actions = actions || []),
      error: () => (this.actions = [])
    });
  }

  loadAuditLogs(): void {
    this.loading = true;
    this.errorMessage = '';

    this.auditLogService
      .getAuditLogs(
        this.entityTypeFilter,
        this.actionFilter,
        this.searchFilter.trim(),
        this.page,
        this.size
      )
      .subscribe({
        next: (response) => {
          this.logs = response?.content || [];
          this.totalElements = response?.totalElements || 0;
          this.totalPages = response?.totalPages || 0;
          this.page = response?.number || 0;
          this.loading = false;
        },
        error: () => {
          this.errorMessage = 'Failed to load audit logs. Please try again.';
          this.loading = false;
        }
      });
  }

  applyFilters(): void {
    this.page = 0;
    this.loadAuditLogs();
  }

  clearFilters(): void {
    this.entityTypeFilter = '';
    this.actionFilter = '';
    this.searchFilter = '';
    this.page = 0;
    this.loadAuditLogs();
  }

  trackByAuditLogId(index: number, log: AuditLogResponseDTO): string {
    return log.auditLogId;
  }

  goToPage(page: number): void {
    if (page < 0 || (this.totalPages > 0 && page >= this.totalPages) || page === this.page) {
      return;
    }
    this.page = page;
    this.loadAuditLogs();
  }

  openDetail(log: AuditLogResponseDTO): void {
    this.selectedLog = log;
    this.showDetailModal = true;
  }

  closeDetail(): void {
    this.showDetailModal = false;
    this.selectedLog = null;
  }

  getActionBadgeClass(action: string): string {
    switch ((action || '').toUpperCase()) {
      case 'CREATED':
      case 'CONFIRMED':
      case 'COMPLETED':
        return 'bg-success';
      case 'UPDATED':
      case 'RESCHEDULED':
        return 'bg-warning text-dark';
      case 'CANCELLED':
      case 'HOLD_EXPIRED':
      case 'NO_SHOW':
      case 'DELETED':
      case 'REJECTED':
        return 'bg-danger';
      default:
        return 'bg-secondary';
    }
  }

  truncate(value: string | undefined, maxLength = 70): string {
    if (!value) {
      return '—';
    }
    return value.length > maxLength ? `${value.slice(0, maxLength)}…` : value;
  }

  exportCsv(): void {
    if (this.logs.length === 0) {
      return;
    }

    const headers = [
      'Audit Log ID',
      'Timestamp',
      'Entity Type',
      'Entity ID',
      'Action',
      'Performed By',
      'Performed By User ID',
      'Old Value',
      'New Value'
    ];

    const rows = this.logs.map((log) => [
      log.auditLogId,
      log.timestamp,
      log.entityType,
      log.entityId,
      log.action,
      log.performedByName || 'System',
      log.performedByUserId || '',
      log.oldValue || '',
      log.newValue || ''
    ]);

    const csvContent = [headers, ...rows]
      .map((row) => row.map((value) => this.escapeCsv(value)).join(','))
      .join('\r\n');

    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `audit-logs-page-${this.page + 1}-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  }

  private escapeCsv(value: string | number | undefined | null): string {
    const text = value === null || value === undefined ? '' : String(value);
    return `"${text.replace(/"/g, '""')}"`;
  }
}
