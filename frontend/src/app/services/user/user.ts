import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { UserRequestDTO, UserResponseDTO } from '../../models/user.model';

@Injectable({
  providedIn: 'root',
})
export class User {
  private apiUrl = 'http://localhost:8080/api/users';

  constructor(private http: HttpClient) {}

  getAllUsers(): Observable<UserResponseDTO[]> {
    return this.http.get<UserResponseDTO[]>(this.apiUrl);
  }

  getUserById(userId: string): Observable<UserResponseDTO> {
    return this.http.get<UserResponseDTO>(`${this.apiUrl}/${userId}`);
  }

  createUser(requestDTO: UserRequestDTO): Observable<UserResponseDTO> {
    return this.http.post<UserResponseDTO>(this.apiUrl, requestDTO);
  }

  updateUser(userId: string, requestDTO: UserRequestDTO): Observable<UserResponseDTO> {
    return this.http.put<UserResponseDTO>(`${this.apiUrl}/${userId}`, requestDTO);
  }

  deactivateUser(userId: string): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${userId}/deactivate`, {});
  }
}
