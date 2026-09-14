import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  CoachRequestDTO,
  CoachResponseDTO,
  CoachingClassRequestDTO,
  CoachingClassResponseDTO,
  CoachingClassRegistrationRequestDTO,
  CoachingClassRegistrationResponseDTO
} from '../../models/coach.model';

@Injectable({
  providedIn: 'root'
})
export class Coach {
  private coachesUrl = 'http://localhost:8080/api/coaches';
  private classesUrl = 'http://localhost:8080/api/coaching-classes';
  private registrationsUrl = 'http://localhost:8080/api/coaching-class-registrations';

  constructor(private http: HttpClient) {}

  // --- Coaches ---

  createCoach(requestDTO: CoachRequestDTO): Observable<CoachResponseDTO> {
    return this.http.post<CoachResponseDTO>(this.coachesUrl, requestDTO);
  }

  getAllCoaches(): Observable<CoachResponseDTO[]> {
    return this.http.get<CoachResponseDTO[]>(this.coachesUrl);
  }

  getCoachById(coachId: string): Observable<CoachResponseDTO> {
    return this.http.get<CoachResponseDTO>(`${this.coachesUrl}/${coachId}`);
  }

  getCoachByUserId(userId: string): Observable<CoachResponseDTO> {
    return this.http.get<CoachResponseDTO>(`${this.coachesUrl}/user/${userId}`);
  }

  getCoachesByTurfSport(turfSportId: string): Observable<CoachResponseDTO[]> {
    return this.http.get<CoachResponseDTO[]>(`${this.coachesUrl}/turf-sport/${turfSportId}`);
  }

  updateCoach(coachId: string, requestDTO: CoachRequestDTO): Observable<CoachResponseDTO> {
    return this.http.put<CoachResponseDTO>(`${this.coachesUrl}/${coachId}`, requestDTO);
  }

  deactivateCoach(coachId: string): Observable<void> {
    return this.http.patch<void>(`${this.coachesUrl}/${coachId}/deactivate`, {});
  }

  // --- Coaching Classes ---

  createCoachingClass(requestDTO: CoachingClassRequestDTO): Observable<CoachingClassResponseDTO> {
    return this.http.post<CoachingClassResponseDTO>(this.classesUrl, requestDTO);
  }

  getAllCoachingClasses(): Observable<CoachingClassResponseDTO[]> {
    return this.http.get<CoachingClassResponseDTO[]>(this.classesUrl);
  }

  getCoachingClassById(coachingClassId: string): Observable<CoachingClassResponseDTO> {
    return this.http.get<CoachingClassResponseDTO>(`${this.classesUrl}/${coachingClassId}`);
  }

  getCoachingClassesByCoach(coachId: string): Observable<CoachingClassResponseDTO[]> {
    return this.http.get<CoachingClassResponseDTO[]>(`${this.classesUrl}/coach/${coachId}`);
  }

  getCoachingClassesByTurfSport(turfSportId: string): Observable<CoachingClassResponseDTO[]> {
    return this.http.get<CoachingClassResponseDTO[]>(`${this.classesUrl}/turf-sport/${turfSportId}`);
  }

  updateCoachingClass(coachingClassId: string, requestDTO: CoachingClassRequestDTO): Observable<CoachingClassResponseDTO> {
    return this.http.put<CoachingClassResponseDTO>(`${this.classesUrl}/${coachingClassId}`, requestDTO);
  }

  deactivateCoachingClass(coachingClassId: string): Observable<void> {
    return this.http.patch<void>(`${this.classesUrl}/${coachingClassId}/deactivate`, {});
  }

  activateCoachingClass(coachingClassId: string): Observable<void> {
    return this.http.patch<void>(`${this.classesUrl}/${coachingClassId}/activate`, {});
  }

  searchCoachingClassesByName(name: string): Observable<CoachingClassResponseDTO[]> {
    return this.http.get<CoachingClassResponseDTO[]>(`${this.classesUrl}/search`, {
      params: { name }
    });
  }

  searchCoachingClassesByCoachName(name: string): Observable<CoachingClassResponseDTO[]> {
    return this.http.get<CoachingClassResponseDTO[]>(`${this.classesUrl}/search/coach`, {
      params: { name }
    });
  }

  searchCoachingClassesByTurfName(name: string): Observable<CoachingClassResponseDTO[]> {
    return this.http.get<CoachingClassResponseDTO[]>(`${this.classesUrl}/search/turf`, {
      params: { name }
    });
  }

  // --- Registrations ---

  createRegistration(requestDTO: CoachingClassRegistrationRequestDTO): Observable<CoachingClassRegistrationResponseDTO> {
    return this.http.post<CoachingClassRegistrationResponseDTO>(this.registrationsUrl, requestDTO);
  }

  // Alias for backward compatibility
  registerForClass(requestDTO: CoachingClassRegistrationRequestDTO): Observable<CoachingClassRegistrationResponseDTO> {
    return this.createRegistration(requestDTO);
  }

  getAllRegistrations(): Observable<CoachingClassRegistrationResponseDTO[]> {
    return this.http.get<CoachingClassRegistrationResponseDTO[]>(this.registrationsUrl);
  }

  getRegistrationById(registrationId: string): Observable<CoachingClassRegistrationResponseDTO> {
    return this.http.get<CoachingClassRegistrationResponseDTO>(`${this.registrationsUrl}/${registrationId}`);
  }

  getRegistrationsByPlayer(playerId: string): Observable<CoachingClassRegistrationResponseDTO[]> {
    return this.http.get<CoachingClassRegistrationResponseDTO[]>(`${this.registrationsUrl}/player/${playerId}`);
  }

  getRegistrationsByCoachingClass(coachingClassId: string): Observable<CoachingClassRegistrationResponseDTO[]> {
    return this.http.get<CoachingClassRegistrationResponseDTO[]>(`${this.registrationsUrl}/coaching-class/${coachingClassId}`);
  }

  searchRegistrationsByCoachingClassName(name: string): Observable<CoachingClassRegistrationResponseDTO[]> {
    return this.http.get<CoachingClassRegistrationResponseDTO[]>(`${this.registrationsUrl}/search/coaching-class`, {
      params: { name }
    });
  }

  searchRegistrationsByPlayerName(name: string): Observable<CoachingClassRegistrationResponseDTO[]> {
    return this.http.get<CoachingClassRegistrationResponseDTO[]>(`${this.registrationsUrl}/search/player`, {
      params: { name }
    });
  }

  updateRegistration(registrationId: string, requestDTO: CoachingClassRegistrationRequestDTO): Observable<CoachingClassRegistrationResponseDTO> {
    return this.http.put<CoachingClassRegistrationResponseDTO>(`${this.registrationsUrl}/${registrationId}`, requestDTO);
  }

  deactivateRegistration(registrationId: string): Observable<void> {
    return this.http.patch<void>(`${this.registrationsUrl}/${registrationId}/deactivate`, {});
  }
}
