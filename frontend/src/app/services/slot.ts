import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of, forkJoin } from 'rxjs';
import { switchMap, map, catchError } from 'rxjs/operators';
import { SlotRequestDTO, SlotResponseDTO } from '../models/slot.model';
import { PlayingAreaResponseDTO } from '../models/playing-area.model';

@Injectable({
  providedIn: 'root'
})
export class Slot {
  private apiUrl = 'http://localhost:8080/api/slots';
  private playingAreasUrl = 'http://localhost:8080/api/playing-areas';

  constructor(private http: HttpClient) {}

  getSlotsByPlayingAreaAndDate(playingAreaId: string, date: string): Observable<SlotResponseDTO[]> {
    return this.http.get<SlotResponseDTO[]>(`${this.apiUrl}/playing-area/${playingAreaId}/date/${date}`);
  }

  getSlotsByDate(date: string): Observable<SlotResponseDTO[]> {
    return this.http.get<SlotResponseDTO[]>(`${this.apiUrl}/date/${date}`);
  }

  getSlotsByPlayingArea(playingAreaId: string): Observable<SlotResponseDTO[]> {
    return this.http.get<SlotResponseDTO[]>(`${this.apiUrl}/playing-area/${playingAreaId}`);
  }

  getSlotById(slotId: string): Observable<SlotResponseDTO> {
    return this.http.get<SlotResponseDTO>(`${this.apiUrl}/${slotId}`);
  }

  getAllSlots(): Observable<SlotResponseDTO[]> {
    return this.http.get<SlotResponseDTO[]>(this.apiUrl);
  }

  createSlot(slot: SlotRequestDTO): Observable<SlotResponseDTO> {
    return this.http.post<SlotResponseDTO>(this.apiUrl, slot);
  }

  updateSlot(slotId: string, slot: SlotRequestDTO): Observable<SlotResponseDTO> {
    return this.http.put<SlotResponseDTO>(`${this.apiUrl}/${slotId}`, slot);
  }

  deactivateSlot(slotId: string): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${slotId}/deactivate`, {});
  }

  /**
   * Resolves slots for all playing areas belonging to a facility on the specified date
   * using authoritative backend endpoints: GET /api/playing-areas/facility/{facilityId}
   * and GET /api/slots/playing-area/{playingAreaId}/date/{date}.
   */
  getSlotsByFacilityAndDate(facilityId: string, date: string): Observable<SlotResponseDTO[]> {
    return this.http.get<PlayingAreaResponseDTO[]>(`${this.playingAreasUrl}/facility/${facilityId}`).pipe(
      switchMap(playingAreas => {
        if (!playingAreas || playingAreas.length === 0) {
          return of([]);
        }
        const requests = playingAreas.map(pa =>
          this.getSlotsByPlayingAreaAndDate(pa.playingAreaId, date).pipe(
            catchError(() => of([] as SlotResponseDTO[]))
          )
        );
        return forkJoin(requests).pipe(
          map(nestedSlots => nestedSlots.flat())
        );
      }),
      catchError(() => of([]))
    );
  }
}
