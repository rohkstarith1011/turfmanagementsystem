import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { of, throwError } from 'rxjs';
import { MockCheckoutModal } from './mock-checkout-modal';
import { PaymentService } from '../../../services/payment';
import { BookingResponseDTO } from '../../../models/booking.model';
import { SimpleChange } from '@angular/core';

describe('MockCheckoutModal', () => {
  let component: MockCheckoutModal;
  let fixture: ComponentFixture<MockCheckoutModal>;
  let paymentServiceSpy: jasmine.SpyObj<PaymentService>;

  const mockBooking: BookingResponseDTO = {
    bookingId: 'BKI_TEST_123',
    playerId: 'PLY_TEST_123',
    slotId: 'SLT_TEST_123',
    bookingDate: '2026-09-15',
    startTime: '10:00:00',
    endTime: '11:30:00',
    numberOfPlayers: 4,
    price: 1800,
    discount: 0,
    tax: 0,
    totalAmount: 1800,
    status: 'PENDING',
    createdAt: '2026-09-14T17:00:00',
    updatedAt: '2026-09-14T17:00:00',
    needCoach: false
  };

  const mockOrder = {
    orderId: 'ORD_TEST_456',
    bookingId: 'BKI_TEST_123',
    amount: 1800,
    status: 'CREATED',
    transactionReference: 'TXN_TEST_456'
  };

  const mockPaymentSuccess = {
    paymentId: 'PAY_TEST_789',
    bookingId: 'BKI_TEST_123',
    amount: 1800,
    paymentMethod: 'UPI',
    transactionReference: 'TXN_TEST_456',
    paymentDate: '2026-09-14T17:45:00',
    status: 'SUCCESS'
  };

  beforeEach(async () => {
    paymentServiceSpy = jasmine.createSpyObj('PaymentService', [
      'getSupportedPaymentMethods',
      'createOrder',
      'processCheckout'
    ]);

    paymentServiceSpy.getSupportedPaymentMethods.and.returnValue(of(['UPI', 'CARD', 'NET_BANKING', 'WALLET']));
    paymentServiceSpy.createOrder.and.returnValue(of(mockOrder));
    paymentServiceSpy.processCheckout.and.returnValue(of(mockPaymentSuccess));

    await TestBed.configureTestingModule({
      declarations: [MockCheckoutModal],
      imports: [FormsModule],
      providers: [
        { provide: PaymentService, useValue: paymentServiceSpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(MockCheckoutModal);
    component = fixture.componentInstance;
  });

  it('should create the checkout modal component', () => {
    expect(component).toBeTruthy();
  });

  it('P6-21 & P6-23: should fetch supported methods and create mock order when opened', () => {
    component.booking = mockBooking;
    component.isVisible = true;

    component.ngOnChanges({
      isVisible: new SimpleChange(false, true, true)
    });

    expect(paymentServiceSpy.getSupportedPaymentMethods).toHaveBeenCalled();
    expect(paymentServiceSpy.createOrder).toHaveBeenCalledWith({ bookingId: 'BKI_TEST_123' });
    expect(component.checkoutState).toBe('READY');
    expect(component.currentOrder).toEqual(mockOrder);
    expect(component.supportedMethods).toEqual(['UPI', 'CARD', 'NET_BANKING', 'WALLET']);
  });

  it('P6-22 & P6-24: should execute successful checkout with chosen payment method and emit paymentCompleted', () => {
    component.booking = mockBooking;
    component.currentOrder = mockOrder;
    component.selectedMethod = 'UPI';

    spyOn(component.paymentCompleted, 'emit');

    component.simulateSuccess();

    expect(paymentServiceSpy.processCheckout).toHaveBeenCalledWith({
      orderId: 'ORD_TEST_456',
      outcome: 'SUCCESS',
      paymentMethod: 'UPI'
    });
    expect(component.checkoutState).toBe('SUCCESS');
    expect(component.completedPayment).toEqual(mockPaymentSuccess);
    expect(component.paymentCompleted.emit).toHaveBeenCalledWith(mockPaymentSuccess);
  });

  it('P6-25: should handle failed checkout simulation and emit paymentFailed without false confirmation', () => {
    paymentServiceSpy.processCheckout.and.returnValue(of({
      paymentId: 'PAY_FAILED_999',
      bookingId: 'BKI_TEST_123',
      amount: 1800,
      paymentMethod: 'CARD',
      transactionReference: 'TXN_TEST_456',
      paymentDate: '2026-09-14T17:45:00',
      status: 'FAILED'
    }));

    component.booking = mockBooking;
    component.currentOrder = mockOrder;
    component.selectedMethod = 'CARD';

    spyOn(component.paymentFailed, 'emit');

    component.simulateFailure();

    expect(paymentServiceSpy.processCheckout).toHaveBeenCalledWith({
      orderId: 'ORD_TEST_456',
      outcome: 'FAILED',
      paymentMethod: 'CARD'
    });
    expect(component.checkoutState).toBe('FAILED');
    expect(component.paymentFailed.emit).toHaveBeenCalled();
    expect(component.completedPayment).toBeNull();
  });

  it('P6-26: should handle checkout cancellation truthfully', () => {
    paymentServiceSpy.processCheckout.and.returnValue(of({
      paymentId: '',
      bookingId: 'BKI_TEST_123',
      amount: 1800,
      paymentMethod: '',
      transactionReference: 'TXN_TEST_456',
      paymentDate: '',
      status: 'CANCELLED'
    }));

    component.booking = mockBooking;
    component.currentOrder = mockOrder;

    spyOn(component.checkoutCancelled, 'emit');

    component.cancelCheckout();

    expect(paymentServiceSpy.processCheckout).toHaveBeenCalledWith({
      orderId: 'ORD_TEST_456',
      outcome: 'CANCELLED'
    });
    expect(component.checkoutState).toBe('CANCELLED');
    expect(component.checkoutCancelled.emit).toHaveBeenCalled();
  });

  it('P6-27: should retry payment by re-initializing order creation', () => {
    component.booking = mockBooking;
    spyOn(component, 'initiateCheckout');

    component.retryPayment();

    expect(component.initiateCheckout).toHaveBeenCalled();
  });
});
