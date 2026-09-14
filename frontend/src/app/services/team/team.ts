import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  TeamRequestDTO,
  TeamResponseDTO,
  TeamPlayerRequestDTO,
  TeamPlayerResponseDTO
} from '../../models/team.model';

@Injectable({
  providedIn: 'root'
})
export class Team {
  private apiUrl = 'http://localhost:8080/api/teams';
  private teamPlayersUrl = 'http://localhost:8080/api/team-players';

  constructor(private http: HttpClient) {}

  createTeam(requestDTO: TeamRequestDTO): Observable<TeamResponseDTO> {
    return this.http.post<TeamResponseDTO>(this.apiUrl, requestDTO);
  }

  getAllTeams(): Observable<TeamResponseDTO[]> {
    return this.http.get<TeamResponseDTO[]>(this.apiUrl);
  }

  getTeamById(teamId: string): Observable<TeamResponseDTO> {
    return this.http.get<TeamResponseDTO>(`${this.apiUrl}/${teamId}`);
  }

  getTeamsByPlayer(playerId: string): Observable<TeamResponseDTO[]> {
    return this.http.get<TeamResponseDTO[]>(`${this.apiUrl}/player/${playerId}`);
  }

  getTeamsBySport(sportId: string): Observable<TeamResponseDTO[]> {
    return this.http.get<TeamResponseDTO[]>(`${this.apiUrl}/sport/${sportId}`);
  }

  updateTeam(teamId: string, requestDTO: TeamRequestDTO): Observable<TeamResponseDTO> {
    return this.http.put<TeamResponseDTO>(`${this.apiUrl}/${teamId}`, requestDTO);
  }

  deactivateTeam(teamId: string): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${teamId}/deactivate`, {});
  }

  getTeamsByName(name: string): Observable<TeamResponseDTO[]> {
    return this.http.get<TeamResponseDTO[]>(`${this.apiUrl}/search`, { params: { name } });
  }

  // --- Team Players ---

  addPlayerToTeam(requestDTO: TeamPlayerRequestDTO): Observable<TeamPlayerResponseDTO> {
    return this.http.post<TeamPlayerResponseDTO>(this.teamPlayersUrl, requestDTO);
  }

  getTeamPlayers(teamId: string): Observable<TeamPlayerResponseDTO[]> {
    return this.http.get<TeamPlayerResponseDTO[]>(`${this.teamPlayersUrl}/team/${teamId}`);
  }

  getPlayerMemberships(playerId: string): Observable<TeamPlayerResponseDTO[]> {
    return this.http.get<TeamPlayerResponseDTO[]>(`${this.teamPlayersUrl}/player/${playerId}`);
  }

  removePlayerFromTeam(teamPlayerId: string): Observable<void> {
    return this.http.patch<void>(`${this.teamPlayersUrl}/${teamPlayerId}/remove`, {});
  }
}
