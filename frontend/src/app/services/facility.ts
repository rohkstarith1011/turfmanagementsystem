import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { FacilityRequestDTO, FacilityResponseDTO, FacilityImageResponseDTO } from '../models/facility.model';

@Injectable({
  providedIn: 'root'
})
export class Facility {
  private apiUrl = 'http://localhost:8080/api/facilities';

  constructor(private http: HttpClient) {}

  getAllFacilities(): Observable<FacilityResponseDTO[]> {
    return this.http.get<FacilityResponseDTO[]>(this.apiUrl);
  }

  getFacilityById(id: string): Observable<FacilityResponseDTO> {
    return this.http.get<FacilityResponseDTO>(`${this.apiUrl}/${id}`);
  }

  getPendingFacilities(): Observable<FacilityResponseDTO[]> {
    return this.http.get<FacilityResponseDTO[]>(`${this.apiUrl}/pending`);
  }

  approveFacility(id: string): Observable<FacilityResponseDTO> {
    return this.http.patch<FacilityResponseDTO>(`${this.apiUrl}/${id}/approve`, {});
  }

  rejectFacility(id: string): Observable<FacilityResponseDTO> {
    return this.http.patch<FacilityResponseDTO>(`${this.apiUrl}/${id}/reject`, {});
  }

  getFacilitiesByOwner(ownerId: string): Observable<FacilityResponseDTO[]> {
    return this.http.get<FacilityResponseDTO[]>(`${this.apiUrl}/owner/${ownerId}`);
  }

  getFacilitiesByManager(managerId: string): Observable<FacilityResponseDTO[]> {
    return this.http.get<FacilityResponseDTO[]>(`${this.apiUrl}/manager/${managerId}`);
  }

  getFacilitiesByName(name: string): Observable<FacilityResponseDTO[]> {
    return this.http.get<FacilityResponseDTO[]>(`${this.apiUrl}/name/${encodeURIComponent(name)}`);
  }

  getFacilitiesByCity(city: string): Observable<FacilityResponseDTO[]> {
    return this.http.get<FacilityResponseDTO[]>(`${this.apiUrl}/city/${encodeURIComponent(city)}`);
  }

  getFacilitiesByState(state: string): Observable<FacilityResponseDTO[]> {
    return this.http.get<FacilityResponseDTO[]>(`${this.apiUrl}/state/${encodeURIComponent(state)}`);
  }

  getFacilitiesByLocality(locality: string): Observable<FacilityResponseDTO[]> {
    return this.http.get<FacilityResponseDTO[]>(`${this.apiUrl}/locality/${encodeURIComponent(locality)}`);
  }

  createFacility(facility: FacilityRequestDTO): Observable<FacilityResponseDTO> {
    return this.http.post<FacilityResponseDTO>(this.apiUrl, facility);
  }

  updateFacility(id: string, facility: FacilityRequestDTO): Observable<FacilityResponseDTO> {
    return this.http.put<FacilityResponseDTO>(`${this.apiUrl}/${id}`, facility);
  }

  deactivateFacility(id: string): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${id}/deactivate`, {});
  }

  // --- Image Operations ---

  getFacilityImages(facilityId: string): Observable<FacilityImageResponseDTO[]> {
    return this.http.get<FacilityImageResponseDTO[]>(`${this.apiUrl}/${facilityId}/images`);
  }

  uploadImage(facilityId: string, file: File, isPrimary: boolean = false): Observable<FacilityImageResponseDTO> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('isPrimary', isPrimary.toString());

    return this.http.post<FacilityImageResponseDTO>(`${this.apiUrl}/${facilityId}/images`, formData);
  }

  deleteImage(imageId: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/images/${imageId}`);
  }

  setPrimaryImage(imageId: string): Observable<FacilityImageResponseDTO> {
    return this.http.put<FacilityImageResponseDTO>(`${this.apiUrl}/images/${imageId}/primary`, {});
  }
}
