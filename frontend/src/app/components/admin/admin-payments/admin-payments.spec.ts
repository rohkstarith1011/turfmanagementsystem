import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RouterTestingModule } from '@angular/router/testing';
import { HttpClientTestingModule } from '@angular/common/http/testing';
import { of, throwError } from 'rxjs';
import { AdminPayments } from './admin-payments';
import { PaymentService } from '../../../services/payment';
import { PaymentResponseDTO } from '../../../models/payment.model';

describe('AdminPayments Component (P5-15 & P5-17)', () => {
  let component: AdminPayments;
  let fixture: ComponentFixture<AdminPayments>;
  let paymentServiceSpy: jasmine.SpyObj<PaymentService>;

  const mockPayments: PaymentResponseDTO[] = [
    {
      paymentId: 'pay-1',
      bookingId: 'book-1',
      amount: 1200.0,
      paymentMethod: 'UPI',
      transactionReference: 'TXN-987654',
      paymentDate: '2026-09-14 10:00:00',
      status: 'SUCCESS'
    },
    {
      paymentId: 'pay-2',
      bookingId: 'book-2',
      amount: 2500.0,
      paymentMethod: 'CARD',
      transactionReference: 'TXN-987655',
      paymentDate: '2026-09-14 11:30:00',
      status: 'FAILED'
    }
  ];

  beforeEach(async () => {
    paymentServiceSpy = jasmine.createSpyObj('PaymentService', ['getAllPayments']);
    paymentServiceSpy.getAllPayments.and.returnValue(of(mockPayments));

    await TestBed.configureTestingModule({
      declarations: [AdminPayments],
      imports: [RouterTestingModule, HttpClientTestingModule],
      providers: [
        { provide: PaymentService, useValue: paymentServiceSpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(AdminPayments);
    component = fixture.componentInstance;
  });

  it('should create and load payment transactions on init', () => {
    fixture.detectChanges();
    expect(component).toBeTruthy();
    expect(paymentServiceSpy.getAllPayments).toHaveBeenCalled();
    expect(component.payments.length).toBe(2);
    expect(component.loading).toBeFalse();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('pay-1');
    expect(compiled.textContent).toContain('book-1');
    expect(compiled.textContent).toContain('SUCCESS');
    expect(compiled.textContent).toContain('TXN-987654');
    expect(compiled.textContent).toContain('pay-2');
    expect(compiled.textContent).toContain('FAILED');
  });

  it('should display honest empty state when no payments exist', () => {
    paymentServiceSpy.getAllPayments.and.returnValue(of([]));
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('No payment transactions found in the system.');
  });

  it('should display honest error state when payments API fails', () => {
    paymentServiceSpy.getAllPayments.and.returnValue(throwError(() => new Error('Payment 500 error')));
    fixture.detectChanges();

    expect(component.loading).toBeFalse();
    expect(component.errorMessage).toBe('Failed to load payment transactions.');
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Failed to load payment transactions.');
  });
});
