import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { TurfManagerRequestDTO, TurfManagerResponseDTO } from '../models/manager.model';

@Injectable({
  providedIn: 'root'
})
export class TurfManagerService {
  private managersUrl = 'http://localhost:8080/api/turf-managers';

  constructor(private http: HttpClient) {}

  getManagerByUserId(userId: string): Observable<TurfManagerResponseDTO> {
    return this.http.get<TurfManagerResponseDTO>(`${this.managersUrl}/user/${userId}`);
  }

  getManagerById(turfManagerId: string): Observable<TurfManagerResponseDTO> {
    return this.http.get<TurfManagerResponseDTO>(`${this.managersUrl}/${turfManagerId}`);
  }

  getAllManagers(): Observable<TurfManagerResponseDTO[]> {
    return this.http.get<TurfManagerResponseDTO[]>(this.managersUrl);
  }

  createManager(requestDTO: TurfManagerRequestDTO): Observable<TurfManagerResponseDTO> {
    return this.http.post<TurfManagerResponseDTO>(this.managersUrl, requestDTO);
  }

  updateManager(turfManagerId: string, requestDTO: TurfManagerRequestDTO): Observable<TurfManagerResponseDTO> {
    return this.http.put<TurfManagerResponseDTO>(`${this.managersUrl}/${turfManagerId}`, requestDTO);
  }

  deactivateManager(turfManagerId: string): Observable<void> {
    return this.http.patch<void>(`${this.managersUrl}/${turfManagerId}/deactivate`, {});
  }
}
