import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  SportRequestDTO,
  SportResponseDTO,
  TurfSportRequestDTO,
  TurfSportResponseDTO,
  AmenityRequestDTO,
  AmenityResponseDTO,
  TurfAmenityRequestDTO,
  TurfAmenityResponseDTO,
  UserRoleRequestDTO,
  UserRoleResponseDTO
} from '../models/master-data.model';

@Injectable({
  providedIn: 'root'
})
export class MasterDataService {
  private sportsUrl = 'http://localhost:8080/api/sports';
  private turfSportsUrl = 'http://localhost:8080/api/turf-sports';
  private amenitiesUrl = 'http://localhost:8080/api/amenities';
  private turfAmenitiesUrl = 'http://localhost:8080/api/turf-amenities';
  private userRolesUrl = 'http://localhost:8080/api/user-roles';

  constructor(private http: HttpClient) {}

  // ============================================================
  // Sports
  // ============================================================

  createSport(requestDTO: SportRequestDTO): Observable<SportResponseDTO> {
    return this.http.post<SportResponseDTO>(this.sportsUrl, requestDTO);
  }

  getAllSports(): Observable<SportResponseDTO[]> {
    return this.http.get<SportResponseDTO[]>(this.sportsUrl);
  }

  getSportById(sportId: string): Observable<SportResponseDTO> {
    return this.http.get<SportResponseDTO>(`${this.sportsUrl}/${sportId}`);
  }

  getSportByName(name: string): Observable<SportResponseDTO> {
    return this.http.get<SportResponseDTO>(`${this.sportsUrl}/name/${name}`);
  }

  updateSport(sportId: string, requestDTO: SportRequestDTO): Observable<SportResponseDTO> {
    return this.http.put<SportResponseDTO>(`${this.sportsUrl}/${sportId}`, requestDTO);
  }

  deactivateSport(sportId: string): Observable<void> {
    return this.http.patch<void>(`${this.sportsUrl}/${sportId}/deactivate`, {});
  }

  // ============================================================
  // Turf Sports
  // ============================================================

  createTurfSport(requestDTO: TurfSportRequestDTO): Observable<TurfSportResponseDTO> {
    return this.http.post<TurfSportResponseDTO>(this.turfSportsUrl, requestDTO);
  }

  getAllTurfSports(): Observable<TurfSportResponseDTO[]> {
    return this.http.get<TurfSportResponseDTO[]>(this.turfSportsUrl);
  }

  getTurfSportById(turfSportId: string): Observable<TurfSportResponseDTO> {
    return this.http.get<TurfSportResponseDTO>(`${this.turfSportsUrl}/${turfSportId}`);
  }

  getTurfSportsByFacilityId(facilityId: string): Observable<TurfSportResponseDTO[]> {
    return this.http.get<TurfSportResponseDTO[]>(`${this.turfSportsUrl}/facility/${facilityId}`);
  }

  getTurfSportsBySportId(sportId: string): Observable<TurfSportResponseDTO[]> {
    return this.http.get<TurfSportResponseDTO[]>(`${this.turfSportsUrl}/sport/${sportId}`);
  }

  updateTurfSport(turfSportId: string, requestDTO: TurfSportRequestDTO): Observable<TurfSportResponseDTO> {
    return this.http.put<TurfSportResponseDTO>(`${this.turfSportsUrl}/${turfSportId}`, requestDTO);
  }

  deactivateTurfSport(turfSportId: string): Observable<void> {
    return this.http.patch<void>(`${this.turfSportsUrl}/${turfSportId}/deactivate`, {});
  }

  // ============================================================
  // Amenities
  // ============================================================

  createAmenity(requestDTO: AmenityRequestDTO): Observable<AmenityResponseDTO> {
    return this.http.post<AmenityResponseDTO>(this.amenitiesUrl, requestDTO);
  }

  getAllAmenities(): Observable<AmenityResponseDTO[]> {
    return this.http.get<AmenityResponseDTO[]>(this.amenitiesUrl);
  }

  getAmenityById(amenityId: string): Observable<AmenityResponseDTO> {
    return this.http.get<AmenityResponseDTO>(`${this.amenitiesUrl}/${amenityId}`);
  }

  getAmenityByName(name: string): Observable<AmenityResponseDTO> {
    return this.http.get<AmenityResponseDTO>(`${this.amenitiesUrl}/name/${name}`);
  }

  updateAmenity(amenityId: string, requestDTO: AmenityRequestDTO): Observable<AmenityResponseDTO> {
    return this.http.put<AmenityResponseDTO>(`${this.amenitiesUrl}/${amenityId}`, requestDTO);
  }

  deactivateAmenity(amenityId: string): Observable<void> {
    return this.http.patch<void>(`${this.amenitiesUrl}/${amenityId}/deactivate`, {});
  }

  // ============================================================
  // Turf Amenities
  // ============================================================

  createTurfAmenity(requestDTO: TurfAmenityRequestDTO): Observable<TurfAmenityResponseDTO> {
    return this.http.post<TurfAmenityResponseDTO>(this.turfAmenitiesUrl, requestDTO);
  }

  getAllTurfAmenities(): Observable<TurfAmenityResponseDTO[]> {
    return this.http.get<TurfAmenityResponseDTO[]>(this.turfAmenitiesUrl);
  }

  getTurfAmenityById(turfAmenityId: string): Observable<TurfAmenityResponseDTO> {
    return this.http.get<TurfAmenityResponseDTO>(`${this.turfAmenitiesUrl}/${turfAmenityId}`);
  }

  getTurfAmenitiesByFacilityId(facilityId: string): Observable<TurfAmenityResponseDTO[]> {
    return this.http.get<TurfAmenityResponseDTO[]>(`${this.turfAmenitiesUrl}/facility/${facilityId}`);
  }

  getTurfAmenitiesByAmenityId(amenityId: string): Observable<TurfAmenityResponseDTO[]> {
    return this.http.get<TurfAmenityResponseDTO[]>(`${this.turfAmenitiesUrl}/amenity/${amenityId}`);
  }

  updateTurfAmenity(turfAmenityId: string, requestDTO: TurfAmenityRequestDTO): Observable<TurfAmenityResponseDTO> {
    return this.http.put<TurfAmenityResponseDTO>(`${this.turfAmenitiesUrl}/${turfAmenityId}`, requestDTO);
  }

  deactivateTurfAmenity(turfAmenityId: string): Observable<void> {
    return this.http.patch<void>(`${this.turfAmenitiesUrl}/${turfAmenityId}/deactivate`, {});
  }

  // ============================================================
  // User Roles
  // ============================================================

  assignRole(requestDTO: UserRoleRequestDTO): Observable<UserRoleResponseDTO> {
    return this.http.post<UserRoleResponseDTO>(this.userRolesUrl, requestDTO);
  }

  getAllUserRoles(): Observable<UserRoleResponseDTO[]> {
    return this.http.get<UserRoleResponseDTO[]>(this.userRolesUrl);
  }

  getUserRoleById(userRoleId: string): Observable<UserRoleResponseDTO> {
    return this.http.get<UserRoleResponseDTO>(`${this.userRolesUrl}/${userRoleId}`);
  }

  getRolesByUserId(userId: string): Observable<UserRoleResponseDTO[]> {
    return this.http.get<UserRoleResponseDTO[]>(`${this.userRolesUrl}/user/${userId}`);
  }

  removeRole(userRoleId: string): Observable<void> {
    return this.http.delete<void>(`${this.userRolesUrl}/${userRoleId}`);
  }

  getRolesByUserName(name: string): Observable<UserRoleResponseDTO[]> {
    return this.http.get<UserRoleResponseDTO[]>(`${this.userRolesUrl}/user/name/${name}`);
  }
}
