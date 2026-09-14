import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  PaymentRequestDTO,
  PaymentResponseDTO,
  MockOrderRequestDTO,
  MockOrderResponseDTO,
  MockCheckoutRequestDTO
} from '../models/payment.model';

@Injectable({
  providedIn: 'root'
})
export class PaymentService {
  private apiUrl = 'http://localhost:8080/api/payments';
  private mockGatewayUrl = 'http://localhost:8080/api/mock-gateway';

  constructor(private http: HttpClient) {}

  createPayment(requestDTO: PaymentRequestDTO): Observable<PaymentResponseDTO> {
    return this.http.post<PaymentResponseDTO>(this.apiUrl, requestDTO);
  }

  getPaymentById(paymentId: string): Observable<PaymentResponseDTO> {
    return this.http.get<PaymentResponseDTO>(`${this.apiUrl}/${paymentId}`);
  }

  getPaymentByBooking(bookingId: string): Observable<PaymentResponseDTO[]> {
    return this.http.get<PaymentResponseDTO[]>(`${this.apiUrl}/booking/${bookingId}`);
  }

  getAllPayments(): Observable<PaymentResponseDTO[]> {
    return this.http.get<PaymentResponseDTO[]>(this.apiUrl);
  }

  markPaymentSuccess(paymentId: string): Observable<PaymentResponseDTO> {
    return this.http.patch<PaymentResponseDTO>(`${this.apiUrl}/${paymentId}/success`, {});
  }

  markPaymentFailed(paymentId: string): Observable<PaymentResponseDTO> {
    return this.http.patch<PaymentResponseDTO>(`${this.apiUrl}/${paymentId}/failed`, {});
  }

  refundPayment(paymentId: string, refundAmount?: number): Observable<PaymentResponseDTO> {
    const query = refundAmount !== undefined ? `?refundAmount=${refundAmount}` : '';
    return this.http.patch<PaymentResponseDTO>(`${this.apiUrl}/${paymentId}/refund${query}`, {});
  }

  // --- Mock Gateway ---

  createOrder(requestDTO: MockOrderRequestDTO): Observable<MockOrderResponseDTO> {
    return this.http.post<MockOrderResponseDTO>(`${this.mockGatewayUrl}/create-order`, requestDTO);
  }

  processCheckout(requestDTO: MockCheckoutRequestDTO): Observable<PaymentResponseDTO> {
    return this.http.post<PaymentResponseDTO>(`${this.mockGatewayUrl}/checkout`, requestDTO);
  }

  getOrderById(orderId: string): Observable<MockOrderResponseDTO> {
    return this.http.get<MockOrderResponseDTO>(`${this.mockGatewayUrl}/orders/${orderId}`);
  }

  getSupportedPaymentMethods(): Observable<string[]> {
    return this.http.get<string[]>(`${this.mockGatewayUrl}/payment-methods`);
  }
}
