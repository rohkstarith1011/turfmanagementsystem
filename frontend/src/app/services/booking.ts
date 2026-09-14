import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  BookingRequestDTO,
  CreateBookingRequest,
  BACKEND_REQUIRED_PRICING_TRANSPORT_PLACEHOLDER,
  BookingResponseDTO,
  CancellationRequestDTO,
  CancellationResponseDTO,
  RescheduleBookingRequestDTO
} from '../models/booking.model';

@Injectable({
  providedIn: 'root'
})
export class Booking {
  private apiUrl = 'http://localhost:8080/api/bookings';

  constructor(private http: HttpClient) {}

  /**
   * Submits a booking creation request.
   *
   * Architecture & Contract Separation:
   * 1. Genuine client input (CreateBookingRequest): Contains ONLY authentic user and slot context
   *    (playerId, slotId, bookingDate, startTime, endTime, numberOfPlayers, needCoach).
   * 2. Backend-required transport placeholders (BACKEND_REQUIRED_PRICING_TRANSPORT_PLACEHOLDER):
   *    Spring Boot BookingRequestDTO enforces @NotNull and @DecimalMin(0.0) on price, discount,
   *    tax, and totalAmount. These 0.0 values are attached strictly at the transport boundary to satisfy
   *    wire Bean Validation and are explicitly non-authoritative.
   * 3. Authoritative server pricing (BookingResponseDTO):
   *    BookingServiceImpl authoritatively calculates and sets price, discount, tax, and totalAmount
   *    server-side, returning them in BookingResponseDTO.
   */
  createBooking(request: CreateBookingRequest): Observable<BookingResponseDTO> {
    const payload: BookingRequestDTO = {
      ...request,
      ...BACKEND_REQUIRED_PRICING_TRANSPORT_PLACEHOLDER
    };
    return this.http.post<BookingResponseDTO>(this.apiUrl, payload);
  }

  getBookingById(bookingId: string): Observable<BookingResponseDTO> {
    return this.http.get<BookingResponseDTO>(`${this.apiUrl}/${bookingId}`);
  }

  getPlayerBookings(playerId: string): Observable<BookingResponseDTO[]> {
    return this.http.get<BookingResponseDTO[]>(`${this.apiUrl}/player/${playerId}`);
  }

  getAllBookings(): Observable<BookingResponseDTO[]> {
    return this.http.get<BookingResponseDTO[]>(this.apiUrl);
  }

  cancelBooking(bookingId: string, reason: string): Observable<CancellationResponseDTO> {
    const requestDTO: CancellationRequestDTO = { bookingId, reason };
    return this.http.patch<CancellationResponseDTO>(`${this.apiUrl}/${bookingId}/cancel`, requestDTO);
  }

  rescheduleBooking(bookingId: string, req: string | RescheduleBookingRequestDTO): Observable<BookingResponseDTO> {
    const requestDTO: RescheduleBookingRequestDTO = typeof req === 'string' ? { newSlotId: req } : req;
    return this.http.post<BookingResponseDTO>(`${this.apiUrl}/${bookingId}/reschedule`, requestDTO);
  }

  completeBooking(bookingId: string): Observable<BookingResponseDTO> {
    return this.http.post<BookingResponseDTO>(`${this.apiUrl}/${bookingId}/complete`, {});
  }

  noShowBooking(bookingId: string): Observable<BookingResponseDTO> {
    return this.http.post<BookingResponseDTO>(`${this.apiUrl}/${bookingId}/no-show`, {});
  }
}
