import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuditLogPageResponse } from '../models/audit-log.model';

@Injectable({
  providedIn: 'root'
})
export class AuditLogService {
  private auditLogsUrl = 'http://localhost:8080/api/audit-logs';

  constructor(private http: HttpClient) {}

  getAuditLogs(
    entityType: string,
    action: string,
    search: string,
    page: number,
    size: number
  ): Observable<AuditLogPageResponse> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (entityType) {
      params = params.set('entityType', entityType);
    }
    if (action) {
      params = params.set('action', action);
    }
    if (search) {
      params = params.set('search', search);
    }

    return this.http.get<AuditLogPageResponse>(this.auditLogsUrl, { params });
  }

  getEntityTypes(): Observable<string[]> {
    return this.http.get<string[]>(`${this.auditLogsUrl}/entity-types`);
  }

  getActions(): Observable<string[]> {
    return this.http.get<string[]>(`${this.auditLogsUrl}/actions`);
  }
}
