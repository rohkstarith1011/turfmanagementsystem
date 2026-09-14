import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { PlayingAreaRequestDTO, PlayingAreaResponseDTO } from '../models/playing-area.model';

@Injectable({
  providedIn: 'root'
})
export class PlayingAreaService {
  private apiUrl = 'http://localhost:8080/api/playing-areas';

  constructor(private http: HttpClient) {}

  getAllPlayingAreas(): Observable<PlayingAreaResponseDTO[]> {
    return this.http.get<PlayingAreaResponseDTO[]>(this.apiUrl);
  }

  getPlayingAreaById(playingAreaId: string): Observable<PlayingAreaResponseDTO> {
    return this.http.get<PlayingAreaResponseDTO>(`${this.apiUrl}/${playingAreaId}`);
  }

  getPlayingAreasByFacilityId(facilityId: string): Observable<PlayingAreaResponseDTO[]> {
    return this.http.get<PlayingAreaResponseDTO[]>(`${this.apiUrl}/facility/${facilityId}`);
  }

  getPlayingAreasByTurfSportId(turfSportId: string): Observable<PlayingAreaResponseDTO[]> {
    return this.http.get<PlayingAreaResponseDTO[]>(`${this.apiUrl}/turf-sport/${turfSportId}`);
  }

  createPlayingArea(requestDTO: PlayingAreaRequestDTO): Observable<PlayingAreaResponseDTO> {
    return this.http.post<PlayingAreaResponseDTO>(this.apiUrl, requestDTO);
  }

  updatePlayingArea(playingAreaId: string, requestDTO: PlayingAreaRequestDTO): Observable<PlayingAreaResponseDTO> {
    return this.http.put<PlayingAreaResponseDTO>(`${this.apiUrl}/${playingAreaId}`, requestDTO);
  }

  deactivatePlayingArea(playingAreaId: string): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${playingAreaId}/deactivate`, {});
  }

  searchByName(name: string): Observable<PlayingAreaResponseDTO[]> {
    return this.http.get<PlayingAreaResponseDTO[]>(`${this.apiUrl}/search?name=${encodeURIComponent(name)}`);
  }
}
