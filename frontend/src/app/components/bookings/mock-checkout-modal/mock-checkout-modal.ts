import { Component, Input, Output, EventEmitter, OnChanges, SimpleChanges } from '@angular/core';
import { BookingResponseDTO } from '../../../models/booking.model';
import { PaymentService } from '../../../services/payment';
import {
  MockOrderResponseDTO,
  PaymentResponseDTO
} from '../../../models/payment.model';

@Component({
  selector: 'app-mock-checkout-modal',
  standalone: false,
  templateUrl: './mock-checkout-modal.html',
  styleUrls: ['./mock-checkout-modal.css']
})
export class MockCheckoutModal implements OnChanges {
  @Input() booking: BookingResponseDTO | null = null;
  @Input() isVisible = false;

  @Output() paymentCompleted = new EventEmitter<PaymentResponseDTO>();
  @Output() paymentFailed = new EventEmitter<void>();
  @Output() checkoutCancelled = new EventEmitter<void>();
  @Output() modalClosed = new EventEmitter<void>();

  loading = false;
  processingCheckout = false;
  checkoutState: 'INITIAL' | 'READY' | 'SUCCESS' | 'FAILED' | 'CANCELLED' = 'INITIAL';
  errorMessage = '';

  currentOrder: MockOrderResponseDTO | null = null;
  completedPayment: PaymentResponseDTO | null = null;

  supportedMethods: string[] = ['UPI', 'CARD', 'NET_BANKING', 'WALLET'];
  selectedMethod = 'UPI';

  // Mock form inputs
  upiId = 'demo.player@okhdfcbank';
  cardNumber = '4111 2222 3333 4444';
  cardExpiry = '12/28';
  cardCvv = '123';
  bankName = 'HDFC Bank';
  walletProvider = 'Paytm';

  constructor(private paymentService: PaymentService) {}

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['isVisible'] && this.isVisible && this.booking) {
      this.initiateCheckout();
    }
  }

  initiateCheckout(): void {
    if (!this.booking) return;

    this.loading = true;
    this.errorMessage = '';
    this.completedPayment = null;
    this.checkoutState = 'INITIAL';

    // 1. Fetch supported payment methods from authoritative contract
    this.paymentService.getSupportedPaymentMethods().subscribe({
      next: (methods) => {
        if (methods && methods.length > 0) {
          this.supportedMethods = methods;
          if (!this.supportedMethods.includes(this.selectedMethod)) {
            this.selectedMethod = this.supportedMethods[0];
          }
        }
      },
      error: () => {
        // Fallback to default supported methods if error
        this.supportedMethods = ['UPI', 'CARD', 'NET_BANKING', 'WALLET'];
      }
    });

    // 2. Create or retrieve active Mock Order for this booking
    this.paymentService.createOrder({ bookingId: this.booking.bookingId }).subscribe({
      next: (order) => {
        this.currentOrder = order;
        this.checkoutState = 'READY';
        this.loading = false;
      },
      error: (err) => {
        this.errorMessage = this.extractErrorMessage(err, 'Failed to initialize checkout session.');
        this.loading = false;
      }
    });
  }

  selectPaymentMethod(method: string): void {
    this.selectedMethod = method;
  }

  simulateSuccess(): void {
    if (!this.currentOrder) return;

    this.processingCheckout = true;
    this.errorMessage = '';

    this.paymentService.processCheckout({
      orderId: this.currentOrder.orderId,
      outcome: 'SUCCESS',
      paymentMethod: this.selectedMethod
    }).subscribe({
      next: (payment) => {
        this.completedPayment = payment;
        this.checkoutState = 'SUCCESS';
        this.processingCheckout = false;
        this.paymentCompleted.emit(payment);
      },
      error: (err) => {
        this.errorMessage = this.extractErrorMessage(err, 'Payment processing failed.');
        this.processingCheckout = false;
      }
    });
  }

  simulateFailure(): void {
    if (!this.currentOrder) return;

    this.processingCheckout = true;
    this.errorMessage = '';

    this.paymentService.processCheckout({
      orderId: this.currentOrder.orderId,
      outcome: 'FAILED',
      paymentMethod: this.selectedMethod
    }).subscribe({
      next: () => {
        this.checkoutState = 'FAILED';
        this.errorMessage = 'Payment declined by Mock Gateway. Your booking remains securely preserved in PENDING status.';
        this.processingCheckout = false;
        this.paymentFailed.emit();
      },
      error: (err) => {
        this.errorMessage = this.extractErrorMessage(err, 'Payment failure simulation error.');
        this.processingCheckout = false;
      }
    });
  }

  cancelCheckout(): void {
    if (!this.currentOrder) {
      this.closeModal();
      return;
    }

    if (this.currentOrder.status === 'CREATED') {
      this.paymentService.processCheckout({
        orderId: this.currentOrder.orderId,
        outcome: 'CANCELLED'
      }).subscribe({
        next: () => {
          this.checkoutState = 'CANCELLED';
          this.checkoutCancelled.emit();
        },
        error: () => {
          this.checkoutState = 'CANCELLED';
          this.checkoutCancelled.emit();
        }
      });
    } else {
      this.checkoutState = 'CANCELLED';
      this.checkoutCancelled.emit();
    }
  }

  retryPayment(): void {
    this.initiateCheckout();
  }

  closeModal(): void {
    this.isVisible = false;
    this.checkoutState = 'INITIAL';
    this.currentOrder = null;
    this.completedPayment = null;
    this.errorMessage = '';
    this.modalClosed.emit();
  }

  private extractErrorMessage(error: any, fallback: string): string {
    if (!error) return fallback;
    if (typeof error === 'string') return error;
    if (error.error?.message) return error.error.message;
    if (error.message) return error.message;
    return fallback;
  }
}
