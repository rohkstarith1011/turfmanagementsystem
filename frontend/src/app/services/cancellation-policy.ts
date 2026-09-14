import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CancellationPolicyResponseDTO } from '../models/cancellation-policy.model';

@Injectable({
  providedIn: 'root'
})
export class CancellationPolicyService {
  private apiUrl = 'http://localhost:8080/api/cancellation-policies';

  constructor(private http: HttpClient) {}

  getPolicyByFacility(facilityId: string): Observable<CancellationPolicyResponseDTO> {
    return this.http.get<CancellationPolicyResponseDTO>(`${this.apiUrl}/facility/${facilityId}`);
  }

  getPolicyById(policyId: string): Observable<CancellationPolicyResponseDTO> {
    return this.http.get<CancellationPolicyResponseDTO>(`${this.apiUrl}/${policyId}`);
  }
}
