import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  PlayerRequestDTO,
  PlayerResponseDTO,
  BookingPlayerRequestDTO,
  BookingPlayerResponseDTO
} from '../models/player.model';

@Injectable({
  providedIn: 'root'
})
export class PlayerService {
  private playersUrl = 'http://localhost:8080/api/players';
  private bookingPlayersUrl = 'http://localhost:8080/api/booking-players';

  constructor(private http: HttpClient) {}

  createPlayer(requestDTO: PlayerRequestDTO): Observable<PlayerResponseDTO> {
    return this.http.post<PlayerResponseDTO>(this.playersUrl, requestDTO);
  }

  getAllPlayers(): Observable<PlayerResponseDTO[]> {
    return this.http.get<PlayerResponseDTO[]>(this.playersUrl);
  }

  getPlayerById(playerId: string): Observable<PlayerResponseDTO> {
    return this.http.get<PlayerResponseDTO>(`${this.playersUrl}/${playerId}`);
  }

  getPlayerByUserId(userId: string): Observable<PlayerResponseDTO> {
    return this.http.get<PlayerResponseDTO>(`${this.playersUrl}/user/${userId}`);
  }

  updatePlayer(playerId: string, requestDTO: PlayerRequestDTO): Observable<PlayerResponseDTO> {
    return this.http.put<PlayerResponseDTO>(`${this.playersUrl}/${playerId}`, requestDTO);
  }

  deactivatePlayer(playerId: string): Observable<void> {
    return this.http.patch<void>(`${this.playersUrl}/${playerId}/deactivate`, {});
  }

  searchPlayersByName(name: string): Observable<PlayerResponseDTO[]> {
    return this.http.get<PlayerResponseDTO[]>(`${this.playersUrl}/search?name=${encodeURIComponent(name)}`);
  }

  // --- Booking Players ---

  createBookingPlayer(requestDTO: BookingPlayerRequestDTO): Observable<BookingPlayerResponseDTO> {
    return this.http.post<BookingPlayerResponseDTO>(this.bookingPlayersUrl, requestDTO);
  }

  getBookingPlayersByBooking(bookingId: string): Observable<BookingPlayerResponseDTO[]> {
    return this.http.get<BookingPlayerResponseDTO[]>(`${this.bookingPlayersUrl}/booking/${bookingId}`);
  }

  getBookingPlayersByPlayer(playerId: string): Observable<BookingPlayerResponseDTO[]> {
    return this.http.get<BookingPlayerResponseDTO[]>(`${this.bookingPlayersUrl}/player/${playerId}`);
  }
}
