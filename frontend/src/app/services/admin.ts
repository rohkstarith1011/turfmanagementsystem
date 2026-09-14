import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  AdminRequestDTO,
  AdminResponseDTO,
  AdminDashboardResponseDTO
} from '../models/admin.model';

@Injectable({
  providedIn: 'root'
})
export class AdminService {
  private adminsUrl = 'http://localhost:8080/api/admins';
  private dashboardUrl = 'http://localhost:8080/api/admin-dashboard';

  constructor(private http: HttpClient) {}

  getDashboard(): Observable<AdminDashboardResponseDTO> {
    return this.http.get<AdminDashboardResponseDTO>(this.dashboardUrl);
  }

  getAllAdmins(): Observable<AdminResponseDTO[]> {
    return this.http.get<AdminResponseDTO[]>(this.adminsUrl);
  }

  getAdminById(adminId: string): Observable<AdminResponseDTO> {
    return this.http.get<AdminResponseDTO>(`${this.adminsUrl}/${adminId}`);
  }

  getAdminByUserId(userId: string): Observable<AdminResponseDTO> {
    return this.http.get<AdminResponseDTO>(`${this.adminsUrl}/user/${userId}`);
  }

  createAdmin(requestDTO: AdminRequestDTO): Observable<AdminResponseDTO> {
    return this.http.post<AdminResponseDTO>(this.adminsUrl, requestDTO);
  }

  updateAdmin(adminId: string, requestDTO: AdminRequestDTO): Observable<AdminResponseDTO> {
    return this.http.put<AdminResponseDTO>(`${this.adminsUrl}/${adminId}`, requestDTO);
  }

  deactivateAdmin(adminId: string): Observable<void> {
    return this.http.patch<void>(`${this.adminsUrl}/${adminId}/deactivate`, {});
  }
}
