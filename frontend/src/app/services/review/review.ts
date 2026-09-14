import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ReviewRequestDTO, ReviewResponseDTO } from '../../models/review.model';

@Injectable({
  providedIn: 'root'
})
export class Review {
  private apiUrl = 'http://localhost:8080/api/reviews';

  constructor(private http: HttpClient) {}

  createReview(requestDTO: ReviewRequestDTO): Observable<ReviewResponseDTO> {
    return this.http.post<ReviewResponseDTO>(this.apiUrl, requestDTO);
  }

  getReviewById(reviewId: string): Observable<ReviewResponseDTO> {
    return this.http.get<ReviewResponseDTO>(`${this.apiUrl}/${reviewId}`);
  }

  getReviewsByFacility(facilityId: string): Observable<ReviewResponseDTO[]> {
    return this.http.get<ReviewResponseDTO[]>(`${this.apiUrl}/facility/${facilityId}`);
  }

  getReviewsByPlayer(playerId: string): Observable<ReviewResponseDTO[]> {
    return this.http.get<ReviewResponseDTO[]>(`${this.apiUrl}/player/${playerId}`);
  }

  updateReview(reviewId: string, requestDTO: ReviewRequestDTO): Observable<ReviewResponseDTO> {
    return this.http.put<ReviewResponseDTO>(`${this.apiUrl}/${reviewId}`, requestDTO);
  }

  deleteReview(reviewId: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${reviewId}`);
  }
}
