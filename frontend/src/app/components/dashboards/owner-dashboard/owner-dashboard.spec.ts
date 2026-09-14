import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RouterTestingModule } from '@angular/router/testing';
import { of, throwError } from 'rxjs';
import { OwnerDashboard } from './owner-dashboard';
import { TurfOwnerService } from '../../../services/turf-owner';
import { Facility } from '../../../services/facility';
import { Auth } from '../../../services/auth';
import { TurfOwnerDashboardResponseDTO, TurfOwnerResponseDTO } from '../../../models/owner.model';
import { FacilityResponseDTO } from '../../../models/facility.model';

describe('OwnerDashboard Component (5C Objectives P5-22, P5-23, P5-24, P5-25)', () => {
  let component: OwnerDashboard;
  let fixture: ComponentFixture<OwnerDashboard>;
  let mockTurfOwnerService: jasmine.SpyObj<TurfOwnerService>;
  let mockFacilityService: jasmine.SpyObj<Facility>;
  let mockAuthService: jasmine.SpyObj<Auth>;

  const mockOwner: TurfOwnerResponseDTO = {
    turfOwnerId: 'TFO-101',
    userId: 'u-owner-1',
    name: 'Robert Owner',
    email: 'robert@turf.com',
    phone: '9876543210',
    status: 'ACTIVE'
  };

  const mockDashboardData: TurfOwnerDashboardResponseDTO = {
    ownerId: 'TFO-101',
    facilityId: 'FAC-101',
    facilityName: 'Downtown Turf Arena',
    todayBookings: 12,
    upcomingBookings: 45,
    occupancyRate: 85.5,
    revenue: 12500,
    cancellationRate: 3.2,
    noShowRate: 1.5,
    popularSports: ['Football', 'Cricket'],
    peakHours: ['18:00', '19:00', '20:00'],
    customerRating: 4.8
  };

  const mockFacilities: FacilityResponseDTO[] = [
    {
      facilityId: 'FAC-101',
      ownerId: 'TFO-101',
      managerId: 'MGR-101',
      name: 'Downtown Turf Arena',
      location: 'Downtown',
      address: '123 Main St',
      city: 'Bangalore',
      state: 'Karnataka',
      locality: 'Indiranagar',
      capacity: 25,
      openingTime: '06:00:00',
      closingTime: '23:00:00',
      basePrice: 1500,
      rules: 'Standard arena rules',
      status: 'ACTIVE'
    },
    {
      facilityId: 'FAC-102',
      ownerId: 'TFO-101',
      managerId: 'MGR-102',
      name: 'Uptown Sports Complex',
      location: 'Uptown',
      address: '456 North Rd',
      city: 'Bangalore',
      state: 'Karnataka',
      locality: 'Whitefield',
      capacity: 35,
      openingTime: '06:00:00',
      closingTime: '22:00:00',
      basePrice: 2000,
      rules: 'Standard arena rules',
      status: 'PENDING_APPROVAL'
    }
  ];

  beforeEach(async () => {
    mockTurfOwnerService = jasmine.createSpyObj('TurfOwnerService', ['getOwnerByUserId', 'getDashboard']);
    mockFacilityService = jasmine.createSpyObj('Facility', ['getFacilitiesByOwner']);
    mockAuthService = jasmine.createSpyObj('Auth', [], {
      currentUserValue: { userId: 'u-owner-1', name: 'Robert Owner', email: 'robert@turf.com', roles: ['ROLE_OWNER'], token: 'jwt' }
    });

    mockTurfOwnerService.getOwnerByUserId.and.returnValue(of(mockOwner));
    mockTurfOwnerService.getDashboard.and.returnValue(of(mockDashboardData));
    mockFacilityService.getFacilitiesByOwner.and.returnValue(of(mockFacilities));

    await TestBed.configureTestingModule({
      declarations: [OwnerDashboard],
      imports: [RouterTestingModule],
      providers: [
        { provide: TurfOwnerService, useValue: mockTurfOwnerService },
        { provide: Facility, useValue: mockFacilityService },
        { provide: Auth, useValue: mockAuthService }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(OwnerDashboard);
    component = fixture.componentInstance;
  });

  it('should create and initialize owner dashboard data correctly (P5-22)', () => {
    fixture.detectChanges();
    expect(component).toBeTruthy();
    expect(mockTurfOwnerService.getOwnerByUserId).toHaveBeenCalledWith('u-owner-1');
    expect(mockTurfOwnerService.getDashboard).toHaveBeenCalledWith('TFO-101');
    expect(mockFacilityService.getFacilitiesByOwner).toHaveBeenCalledWith('TFO-101');
    expect(component.owner).toEqual(mockOwner);
    expect(component.dashboardData).toEqual(mockDashboardData);
    expect(component.facilities.length).toBe(2);
    expect(component.loading).toBeFalse();
  });

  it('should display facility-specific performance notice with actual facility name and ID (P5-22, P5-23)', () => {
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Facility-Specific Metrics:');
    expect(el.textContent).toContain('Downtown Turf Arena');
    expect(el.textContent).toContain('Facility ID: FAC-101');
  });

  it('should bind all authentic DTO KPI metrics including noShowRate and ratings (P5-23)', () => {
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('12'); // todayBookings
    expect(el.textContent).toContain('Upcoming: 45'); // upcomingBookings
    expect(el.textContent).toContain('$12,500.00'); // revenue
    expect(el.textContent).toContain('Occupancy: 85.5%'); // occupancyRate
    expect(el.textContent).toContain('4.8'); // customerRating
    expect(el.textContent).toContain('Cancellation: 3.2%'); // cancellationRate
    expect(el.textContent).toContain('No-show: 1.5%'); // noShowRate
    expect(el.textContent).toContain('Football'); // popularSports
    expect(el.textContent).toContain('Cricket');
    expect(el.textContent).toContain('18:00'); // peakHours
    expect(el.textContent).toContain('19:00');
    expect(el.textContent).toContain('20:00');
  });

  it('should render facilities table with accurate statuses and badges (P5-24)', () => {
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Downtown Turf Arena');
    expect(el.textContent).toContain('Uptown Sports Complex');
    expect(el.textContent).toContain('ACTIVE');
    expect(el.textContent).toContain('PENDING_APPROVAL');

    const badges = el.querySelectorAll('table tbody .badge');
    expect(badges.length).toBe(2);
    expect(badges[0].classList.contains('bg-success')).toBeTrue();
    expect(badges[1].classList.contains('bg-warning')).toBeTrue();
  });

  it('should render management entry points for facilities, slots, photos, and AI pricing (P5-25)', () => {
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('a[routerLink="/facilities"]')).not.toBeNull();
    expect(el.querySelector('a[routerLink="/facilities/create"]')).not.toBeNull();
    expect(el.querySelector('a[href*="/facilities/FAC-101/slots"]')).not.toBeNull();
    expect(el.querySelector('a[href*="/facilities/FAC-101/images"]')).not.toBeNull();
    expect(el.querySelector('a[routerLink="/ai/pricing-simulation"]')).not.toBeNull();
  });

  it('should render honest empty state when owner has no registered facilities (P5-24)', () => {
    mockFacilityService.getFacilitiesByOwner.and.returnValue(of([]));
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('No facilities registered under your owner profile.');
    expect(el.querySelector('a[routerLink="/facilities/create"]')).not.toBeNull();
  });

  it('should render honest error alert when owner profile resolution fails (P5-22)', () => {
    mockTurfOwnerService.getOwnerByUserId.and.returnValue(throwError(() => new Error('Not found')));
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(component.errorMessage).toBe('Failed to load turf owner profile.');
    expect(el.querySelector('.alert-danger')).not.toBeNull();
  });
});
