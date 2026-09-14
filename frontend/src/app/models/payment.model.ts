export interface PaymentRequestDTO {
  bookingId: string;
  amount: number;
  paymentMethod: string;
  transactionReference?: string;
}

export type PaymentStatus = 'INITIATED' | 'SUCCESS' | 'FAILED' | 'REFUNDED' | 'PARTIALLY_REFUNDED';

export interface PaymentResponseDTO {
  paymentId: string;
  bookingId: string;
  amount: number;
  refundAmount?: number;
  paymentMethod: string;
  transactionReference?: string;
  paymentDate: string;
  status: PaymentStatus | string;
}

export interface MockOrderRequestDTO {
  bookingId: string;
}

export interface MockOrderResponseDTO {
  orderId: string;
  bookingId: string;
  amount: number;
  status: string;
  transactionReference: string;
}

export interface MockCheckoutRequestDTO {
  orderId: string;
  outcome: string; // SUCCESS, FAILED, CANCELLED
  paymentMethod?: string;
}
