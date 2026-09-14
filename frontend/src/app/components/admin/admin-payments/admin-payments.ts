import { Component, OnInit } from '@angular/core';
import { PaymentService } from '../../../services/payment';
import { PaymentResponseDTO } from '../../../models/payment.model';

@Component({
  selector: 'app-admin-payments',
  standalone: false,
  templateUrl: './admin-payments.html',
  styleUrl: './admin-payments.css',
})
export class AdminPayments implements OnInit {
  payments: PaymentResponseDTO[] = [];
  loading = true;
  errorMessage = '';

  constructor(private paymentService: PaymentService) {}

  ngOnInit(): void {
    this.loadPayments();
  }

  loadPayments(): void {
    this.loading = true;
    this.errorMessage = '';
    this.paymentService.getAllPayments().subscribe({
      next: (data) => {
        this.payments = data || [];
        this.loading = false;
      },
      error: (err) => {
        this.errorMessage = 'Failed to load payment transactions.';
        this.loading = false;
      }
    });
  }
}
