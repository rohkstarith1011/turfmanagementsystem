import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { of } from 'rxjs';
import { MyBookings } from './my-bookings';
import { Booking } from '../../../services/booking';
import { Auth } from '../../../services/auth';
import { PaymentService } from '../../../services/payment';
import { PlayerService } from '../../../services/player';

describe('MyBookings', () => {
  let component: MyBookings;
  let fixture: ComponentFixture<MyBookings>;

  let bookingServiceMock: jasmine.SpyObj<Booking>;
  let authServiceMock: jasmine.SpyObj<Auth>;
  let paymentServiceMock: jasmine.SpyObj<PaymentService>;
  let playerServiceMock: jasmine.SpyObj<PlayerService>;

  beforeEach(async () => {
    bookingServiceMock = jasmine.createSpyObj('Booking', ['getPlayerBookings']);
    authServiceMock = jasmine.createSpyObj('Auth', [], {
      currentUserValue: { userId: 'USR_TEST', email: 'test@example.com' }
    });
    paymentServiceMock = jasmine.createSpyObj('PaymentService', ['getPaymentByBooking']);
    playerServiceMock = jasmine.createSpyObj('PlayerService', ['getPlayerByUserId']);

    playerServiceMock.getPlayerByUserId.and.returnValue(of({
      playerId: 'PLY_TEST',
      name: 'Test Player',
      email: 'test@example.com',
      userId: 'USR_TEST',
      phone: '1234567890',
      status: 'ACTIVE',
      locality: 'Bangalore',
      skillLevel: 'INTERMEDIATE',
      preferredSports: 'Football'
    }));

    bookingServiceMock.getPlayerBookings.and.returnValue(of([]));

    await TestBed.configureTestingModule({
      declarations: [MyBookings],
      schemas: [NO_ERRORS_SCHEMA],
      providers: [
        { provide: Booking, useValue: bookingServiceMock },
        { provide: Auth, useValue: authServiceMock },
        { provide: PaymentService, useValue: paymentServiceMock },
        { provide: PlayerService, useValue: playerServiceMock }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(MyBookings);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
