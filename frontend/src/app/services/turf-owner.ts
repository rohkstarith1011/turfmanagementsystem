import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  TurfOwnerRequestDTO,
  TurfOwnerResponseDTO,
  TurfOwnerDashboardResponseDTO
} from '../models/owner.model';

@Injectable({
  providedIn: 'root'
})
export class TurfOwnerService {
  private ownersUrl = 'http://localhost:8080/api/turf-owners';
  private dashboardUrl = 'http://localhost:8080/api/turf-owner-dashboard';

  constructor(private http: HttpClient) {}

  getOwnerByUserId(userId: string): Observable<TurfOwnerResponseDTO> {
    return this.http.get<TurfOwnerResponseDTO>(`${this.ownersUrl}/user/${userId}`);
  }

  getOwnerById(turfOwnerId: string): Observable<TurfOwnerResponseDTO> {
    return this.http.get<TurfOwnerResponseDTO>(`${this.ownersUrl}/${turfOwnerId}`);
  }

  getAllOwners(): Observable<TurfOwnerResponseDTO[]> {
    return this.http.get<TurfOwnerResponseDTO[]>(this.ownersUrl);
  }

  createOwner(requestDTO: TurfOwnerRequestDTO): Observable<TurfOwnerResponseDTO> {
    return this.http.post<TurfOwnerResponseDTO>(this.ownersUrl, requestDTO);
  }

  updateOwner(turfOwnerId: string, requestDTO: TurfOwnerRequestDTO): Observable<TurfOwnerResponseDTO> {
    return this.http.put<TurfOwnerResponseDTO>(`${this.ownersUrl}/${turfOwnerId}`, requestDTO);
  }

  deactivateOwner(turfOwnerId: string): Observable<void> {
    return this.http.patch<void>(`${this.ownersUrl}/${turfOwnerId}/deactivate`, {});
  }

  getDashboard(ownerId: string): Observable<TurfOwnerDashboardResponseDTO> {
    return this.http.get<TurfOwnerDashboardResponseDTO>(`${this.dashboardUrl}/${ownerId}`);
  }
}
