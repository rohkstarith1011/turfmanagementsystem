import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { FacilityView } from './facility-view';
import { Facility } from '../../../services/facility';
import { Slot } from '../../../services/slot';
import { Booking } from '../../../services/booking';
import { Auth } from '../../../services/auth';
import { PlayerService } from '../../../services/player';
import { PlayingAreaService } from '../../../services/playing-area';
import { MasterDataService } from '../../../services/master-data';
import { ActivatedRoute, Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { FormsModule } from '@angular/forms';
import { RouterTestingModule } from '@angular/router/testing';
import { FacilityResponseDTO, FacilityImageResponseDTO } from '../../../models/facility.model';
import { SlotResponseDTO } from '../../../models/slot.model';
import { BookingResponseDTO } from '../../../models/booking.model';
import { PlayingAreaResponseDTO } from '../../../models/playing-area.model';
import { TurfSportResponseDTO, SportResponseDTO, TurfAmenityResponseDTO, AmenityResponseDTO } from '../../../models/master-data.model';
import { PlayerResponseDTO } from '../../../models/player.model';

describe('FacilityView', () => {
  let component: FacilityView;
  let fixture: ComponentFixture<FacilityView>;

  let facilityServiceMock: jasmine.SpyObj<Facility>;
  let slotServiceMock: jasmine.SpyObj<Slot>;
  let bookingServiceMock: jasmine.SpyObj<Booking>;
  let authServiceMock: jasmine.SpyObj<Auth>;
  let playerServiceMock: jasmine.SpyObj<PlayerService>;
  let playingAreaServiceMock: jasmine.SpyObj<PlayingAreaService>;
  let masterDataServiceMock: jasmine.SpyObj<MasterDataService>;

  const mockFacility: FacilityResponseDTO = {
    facilityId: 'fac-1',
    name: 'Koramangala Football Arena',
    ownerId: 'own-1',
    managerId: 'man-1',
    location: 'Koramangala 5th Block',
    address: '100 Feet Road',
    locality: 'Koramangala',
    city: 'Bangalore',
    state: 'Karnataka',
    capacity: 14,
    openingTime: '06:00:00',
    closingTime: '23:00:00',
    basePrice: 1200,
    rules: 'Proper football shoes required. No chewing gum.',
    rating: 4.8,
    availability: true,
    status: 'ACTIVE',
    images: [
      { imageId: 'img-1', facilityId: 'fac-1', isPrimary: true, imageUrl: '/api/facilities/images/img-1' },
      { imageId: 'img-2', facilityId: 'fac-1', isPrimary: false, imageUrl: '/api/facilities/images/img-2' }
    ]
  };

  const mockImages: FacilityImageResponseDTO[] = [
    { imageId: 'img-1', facilityId: 'fac-1', isPrimary: true, imageUrl: '/api/facilities/images/img-1' },
    { imageId: 'img-2', facilityId: 'fac-1', isPrimary: false, imageUrl: '/api/facilities/images/img-2' }
  ];

  const mockTurfSports: TurfSportResponseDTO[] = [
    { turfSportId: 'ts-1', facilityId: 'fac-1', sportId: 'sp-1', status: 'ACTIVE' }
  ];

  const mockSports: SportResponseDTO[] = [
    { sportId: 'sp-1', name: 'Football', description: 'Association Football', status: 'ACTIVE' }
  ];

  const mockTurfAmenities: TurfAmenityResponseDTO[] = [
    { turfAmenityId: 'ta-1', facilityId: 'fac-1', amenityId: 'am-1', status: 'ACTIVE' }
  ];

  const mockAmenities: AmenityResponseDTO[] = [
    { amenityId: 'am-1', name: 'Floodlights', description: 'Night lighting', status: 'ACTIVE' }
  ];

  const mockPlayingAreas: PlayingAreaResponseDTO[] = [
    {
      playingAreaId: 'pa-1',
      facilityId: 'fac-1',
      turfSportId: 'ts-1',
      name: '7v7 Main Turf',
      description: 'FIFA quality synthetic turf',
      status: 'ACTIVE'
    }
  ];

  const mockSlots: SlotResponseDTO[] = [
    {
      slotId: 'slot-1',
      playingAreaId: 'pa-1',
      slotDate: '2026-09-15',
      startTime: '10:00:00',
      endTime: '11:00:00',
      status: 'AVAILABLE'
    },
    {
      slotId: 'slot-2',
      playingAreaId: 'pa-1',
      slotDate: '2026-09-15',
      startTime: '11:00:00',
      endTime: '12:00:00',
      status: 'BOOKED'
    }
  ];

  const mockPlayer: PlayerResponseDTO = {
    playerId: 'ply-100',
    userId: 'usr-100',
    name: 'Rahul Player',
    email: 'rahul@example.com',
    phone: '9876543210',
    status: 'ACTIVE',
    locality: 'Koramangala',
    skillLevel: 'INTERMEDIATE',
    preferredSports: 'Football'
  };

  beforeEach(async () => {
    facilityServiceMock = jasmine.createSpyObj('Facility', ['getFacilityById', 'getFacilityImages']);
    slotServiceMock = jasmine.createSpyObj('Slot', ['getSlotsByPlayingAreaAndDate']);
    bookingServiceMock = jasmine.createSpyObj('Booking', ['createBooking']);
    authServiceMock = jasmine.createSpyObj('Auth', [], {
      currentUserValue: { userId: 'usr-100', name: 'Rahul', email: 'rahul@example.com', roles: ['ROLE_PLAYER'], token: 'jwt-token' }
    });
    playerServiceMock = jasmine.createSpyObj('PlayerService', ['getPlayerByUserId']);
    playingAreaServiceMock = jasmine.createSpyObj('PlayingAreaService', ['getPlayingAreasByTurfSportId', 'getPlayingAreasByFacilityId']);
    masterDataServiceMock = jasmine.createSpyObj('MasterDataService', [
      'getTurfSportsByFacilityId',
      'getAllSports',
      'getTurfAmenitiesByFacilityId',
      'getAllAmenities'
    ]);

    facilityServiceMock.getFacilityById.and.returnValue(of(mockFacility));
    facilityServiceMock.getFacilityImages.and.returnValue(of(mockImages));
    masterDataServiceMock.getTurfSportsByFacilityId.and.returnValue(of(mockTurfSports));
    masterDataServiceMock.getAllSports.and.returnValue(of(mockSports));
    masterDataServiceMock.getTurfAmenitiesByFacilityId.and.returnValue(of(mockTurfAmenities));
    masterDataServiceMock.getAllAmenities.and.returnValue(of(mockAmenities));
    playingAreaServiceMock.getPlayingAreasByTurfSportId.and.returnValue(of(mockPlayingAreas));
    slotServiceMock.getSlotsByPlayingAreaAndDate.and.returnValue(of(mockSlots));
    playerServiceMock.getPlayerByUserId.and.returnValue(of(mockPlayer));

    await TestBed.configureTestingModule({
      declarations: [FacilityView],
      imports: [FormsModule, RouterTestingModule],
      schemas: [NO_ERRORS_SCHEMA],
      providers: [
        { provide: Facility, useValue: facilityServiceMock },
        { provide: Slot, useValue: slotServiceMock },
        { provide: Booking, useValue: bookingServiceMock },
        { provide: Auth, useValue: authServiceMock },
        { provide: PlayerService, useValue: playerServiceMock },
        { provide: PlayingAreaService, useValue: playingAreaServiceMock },
        { provide: MasterDataService, useValue: masterDataServiceMock },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: { paramMap: { get: () => 'fac-1' } },
            queryParams: of({})
          }
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(FacilityView);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should load authoritative facility details adhering to Option A (P6-07)', () => {
    expect(component).toBeTruthy();
    expect(facilityServiceMock.getFacilityById).toHaveBeenCalledWith('fac-1');
    expect(component.facility).toEqual(mockFacility);
    expect(component.facility?.name).toBe('Koramangala Football Arena');
    expect(component.facility?.basePrice).toBe(1200);
    expect(component.facility?.capacity).toBe(14);
    expect(component.facility?.rules).toBe('Proper football shoes required. No chewing gum.');
    // Check that NO facility description is on component or facility
    expect((component.facility as any).description).toBeUndefined();
  });

  it('should load photo gallery and support carousel navigation (P6-08)', () => {
    expect(component.facilityImages.length).toBe(2);
    expect(component.activeImageIndex).toBe(0);

    component.nextImage();
    expect(component.activeImageIndex).toBe(1);

    component.prevImage();
    expect(component.activeImageIndex).toBe(0);
  });

  it('should load enriched sports and amenities for the venue (P6-08)', () => {
    expect(component.facilitySports.length).toBe(1);
    expect(component.facilitySports[0].name).toBe('Football');

    expect(component.facilityAmenities.length).toBe(1);
    expect(component.facilityAmenities[0].name).toBe('Floodlights');
  });

  it('should initiate progressive selection and scope playing areas to selected sport (P6-11, P6-12)', () => {
    expect(component.selectedSport).toBeTruthy();
    expect(component.selectedSport?.name).toBe('Football');
    expect(playingAreaServiceMock.getPlayingAreasByTurfSportId).toHaveBeenCalledWith('ts-1');
    expect(component.playingAreas.length).toBe(1);
    expect(component.selectedPlayingArea?.name).toBe('7v7 Main Turf');
  });

  it('should load authoritative slots for selected playing area and date (P6-12, P6-13)', () => {
    expect(slotServiceMock.getSlotsByPlayingAreaAndDate).toHaveBeenCalled();
    expect(component.slots.length).toBe(2);
    expect(component.slots[0].status).toBe('AVAILABLE');
    expect(component.slots[1].status).toBe('BOOKED');
  });

  it('should only allow selection of AVAILABLE slots (P6-13)', () => {
    // Attempt selecting booked slot
    component.selectSlot(mockSlots[1]);
    expect(component.selectedSlot).toBeNull();

    // Select available slot
    component.selectSlot(mockSlots[0]);
    expect(component.selectedSlot).toEqual(mockSlots[0]);
  });

  it('should reload slots when date changes while preserving playing area context (P6-14)', () => {
    slotServiceMock.getSlotsByPlayingAreaAndDate.calls.reset();
    component.onDateChange('2026-09-15');
    expect(component.selectedDate).toBe('2026-09-15');
    expect(slotServiceMock.getSlotsByPlayingAreaAndDate).toHaveBeenCalledWith('pa-1', '2026-09-15');
  });

  it('should validate inputs and submit booking with authenticated player ID (P6-15, P6-16, P6-17)', () => {
    component.selectedDate = '2026-09-15';
    component.selectSlot(mockSlots[0]);
    component.numberOfPlayers = 10;
    component.needCoach = true;

    const mockBookingResponse: BookingResponseDTO = {
      bookingId: 'bkg-12345',
      playerId: 'ply-100',
      slotId: 'slot-1',
      bookingDate: '2026-09-15',
      startTime: '10:00:00',
      endTime: '11:00:00',
      numberOfPlayers: 10,
      price: 1200,
      discount: 0,
      tax: 0,
      totalAmount: 1200,
      status: 'PENDING',
      createdAt: '2026-09-14T06:00:00',
      updatedAt: '2026-09-14T06:00:00',
      needCoach: true
    };

    bookingServiceMock.createBooking.and.returnValue(of(mockBookingResponse));

    component.bookSlot();

    expect(bookingServiceMock.createBooking).toHaveBeenCalledWith({
      playerId: 'ply-100',
      playingAreaId: 'pa-1',
      slotId: 'slot-1',
      bookingDate: '2026-09-15',
      startTime: '10:00:00',
      endTime: '11:00:00',
      numberOfPlayers: 10,
      needCoach: true
    });

    // P6-18: Truthful confirmation
    expect(component.bookingConfirmation).toEqual(mockBookingResponse);
    expect(component.bookingError).toBe('');
  });

  it('should calculate flexible duration and authoritative price based on start and end time (P6-15)', () => {
    component.selectedDate = '2026-09-15';
    component.occupiedIntervals = [];
    component.selectedStartTime = '10:00';
    component.selectedEndTime = '12:00'; // 2 hours
    component.onTimeRangeChange();

    expect(component.durationHours).toBe(2);
    expect(component.calculatedPrice).toBe(2400); // 1200 * 2
    expect(component.timeRangeConflict).toBe('');
  });

  it('should handle booking conflict (double-booking) without false success and reload slots (P6-19)', () => {
    component.selectedDate = '2026-09-15';
    component.selectSlot(mockSlots[0]);
    component.numberOfPlayers = 10;

    slotServiceMock.getSlotsByPlayingAreaAndDate.calls.reset();
    bookingServiceMock.createBooking.and.returnValue(
      throwError(() => ({ status: 400, error: { message: 'Slot is already booked' } }))
    );

    component.bookSlot();

    expect(component.bookingConfirmation).toBeNull();
    expect(component.bookingError).toBe('Slot is already booked');
    // Verifies live slot availability is refreshed from backend upon conflict
    expect(slotServiceMock.getSlotsByPlayingAreaAndDate).toHaveBeenCalled();
  });

  it('should reject past booking time for today and display user guidance', () => {
    component.selectedDate = component.todayDateStr;
    component.selectedStartTime = '06:00';
    component.selectedEndTime = '07:00';
    component.onTimeRangeChange();

    expect(component.timeRangeConflict).toBe('Selected booking date and start time cannot be in the past.');
    expect(component.durationHours).toBe(0);

    component.bookSlot();
    expect(component.bookingError).toBe('Selected booking date and start time cannot be in the past.');
    expect(bookingServiceMock.createBooking).not.toHaveBeenCalled();
  });
});
