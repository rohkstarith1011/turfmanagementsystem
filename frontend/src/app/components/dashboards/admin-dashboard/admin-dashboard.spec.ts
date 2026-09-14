import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RouterTestingModule } from '@angular/router/testing';
import { HttpClientTestingModule } from '@angular/common/http/testing';
import { of, throwError } from 'rxjs';
import { AdminDashboard } from './admin-dashboard';
import { AdminService } from '../../../services/admin';
import { Facility } from '../../../services/facility';
import { AdminDashboardResponseDTO } from '../../../models/admin.model';
import { FacilityResponseDTO } from '../../../models/facility.model';

describe('AdminDashboard Component (5B Admin Experience, P5-15 Entry Points & P5-17 Honest States)', () => {
  let component: AdminDashboard;
  let fixture: ComponentFixture<AdminDashboard>;
  let adminServiceSpy: jasmine.SpyObj<AdminService>;
  let facilityServiceSpy: jasmine.SpyObj<Facility>;

  const mockDashboardData: AdminDashboardResponseDTO = {
    totalUsers: 45,
    totalTurfs: 12,
    activeTurfs: 10,
    totalBookings: 88,
    revenue: 14500.0,
    cancellations: 4,
    popularLocations: ['Downtown Arena', 'Uptown Complex'],
    popularSports: ['Football', 'Cricket'],
    peakBookingHours: ['18:00 - 19:00', '19:00 - 20:00'],
    occupancyRate: 75.5,
    ownerPerformance: [
      { ownerName: 'John Doe', facilityName: 'Downtown Turf', totalBookings: 50, revenue: 8000.0 }
    ],
    facilityPerformance: [
      { facilityName: 'Downtown Turf', location: 'Downtown', totalBookings: 50, revenue: 8000.0, rating: 4.8 }
    ]
  };

  const mockPendingFacilities: FacilityResponseDTO[] = [
    {
      facilityId: 'fac-pending-1',
      name: 'Skyline Turf',
      address: '100 Main St',
      city: 'Metro City',
      state: 'State A',
      locality: 'Downtown',
      location: '100 Main St',
      capacity: 20,
      basePrice: 1500.0,
      openingTime: '06:00:00',
      closingTime: '23:00:00',
      status: 'PENDING_APPROVAL',
      rating: 0.0,
      availability: true,
      rules: 'Standard rules',
      ownerId: 'owner-uuid-1',
      managerId: 'manager-uuid-1'
    }
  ];

  beforeEach(async () => {
    adminServiceSpy = jasmine.createSpyObj('AdminService', ['getDashboard']);
    facilityServiceSpy = jasmine.createSpyObj('Facility', [
      'getPendingFacilities',
      'approveFacility',
      'rejectFacility'
    ]);

    adminServiceSpy.getDashboard.and.returnValue(of(mockDashboardData));
    facilityServiceSpy.getPendingFacilities.and.returnValue(of(mockPendingFacilities));

    await TestBed.configureTestingModule({
      declarations: [AdminDashboard],
      imports: [RouterTestingModule, HttpClientTestingModule],
      providers: [
        { provide: AdminService, useValue: adminServiceSpy },
        { provide: Facility, useValue: facilityServiceSpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(AdminDashboard);
    component = fixture.componentInstance;
  });

  it('should create AdminDashboard and load metrics and pending facilities on init', () => {
    fixture.detectChanges();

    expect(component).toBeTruthy();
    expect(adminServiceSpy.getDashboard).toHaveBeenCalled();
    expect(facilityServiceSpy.getPendingFacilities).toHaveBeenCalled();
    expect(component.dashboardData).toEqual(mockDashboardData);
    expect(component.pendingFacilities).toEqual(mockPendingFacilities);
    expect(component.loadingMetrics).toBeFalse();
    expect(component.loadingFacilities).toBeFalse();
  });

  it('should render authentic KPI metrics in DOM without fabrication', () => {
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;

    // Check KPI metric card values
    expect(compiled.textContent).toContain('45'); // totalUsers
    expect(compiled.textContent).toContain('12'); // totalTurfs
    expect(compiled.textContent).toContain('10 Active Turfs'); // activeTurfs
    expect(compiled.textContent).toContain('88 Total Bookings'); // totalBookings
    expect(compiled.textContent).toContain('4'); // cancellations
    expect(compiled.textContent).toContain('Occupancy: 75.5%'); // occupancyRate
    expect(compiled.textContent).toContain('Football'); // popularSports
    expect(compiled.textContent).toContain('Downtown Arena'); // popularLocations
    expect(compiled.textContent).toContain('18:00 - 19:00'); // peakBookingHours
  });

  // =========================================================================
  // P5-15: ADMIN MANAGEMENT ENTRY POINTS (USERS, FACILITIES, MASTER DATA, PAYMENTS, REPORTS)
  // =========================================================================

  it('should render clean entry points to Users, Facilities, Master Data, Payments, and report notice', () => {
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.querySelector('a[routerLink="/admin/users"]')).not.toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/facilities"]')).not.toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/master-data"]')).not.toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/payments"]')).not.toBeNull();

    // Verify report capability is documented as unavailable in backend baseline (no fabricated endpoint)
    expect(compiled.textContent).toContain('System Reports:');
    expect(compiled.textContent).toContain('No dedicated backend report service or export controller is currently available');
  });

  it('should render owner and facility performance tables when data is present', () => {
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.textContent).toContain('John Doe');
    expect(compiled.textContent).toContain('Downtown Turf');
    expect(compiled.textContent).toContain('4.8'); // rating
  });

  it('should render pending facilities table with Approve and Reject actions', () => {
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.textContent).toContain('Skyline Turf');
    expect(compiled.textContent).toContain('Metro City, State A');
    expect(compiled.textContent).toContain('owner-uuid-1');

    const buttons = compiled.querySelectorAll('button');
    const buttonTexts = Array.from(buttons).map(b => b.textContent?.trim());
    expect(buttonTexts).toContain('Approve');
    expect(buttonTexts).toContain('Reject');
  });

  it('should successfully approve facility and refresh pending list and metrics', () => {
    facilityServiceSpy.approveFacility.and.returnValue(of(mockPendingFacilities[0]));
    fixture.detectChanges();

    component.approveFacility('fac-pending-1');

    expect(facilityServiceSpy.approveFacility).toHaveBeenCalledWith('fac-pending-1');
    expect(component.successMessage).toBe('Facility approved successfully.');
    expect(facilityServiceSpy.getPendingFacilities.calls.count()).toBe(2);
    expect(adminServiceSpy.getDashboard.calls.count()).toBe(2);
  });

  it('should successfully reject facility and refresh pending list and metrics', () => {
    facilityServiceSpy.rejectFacility.and.returnValue(of(mockPendingFacilities[0]));
    fixture.detectChanges();

    component.rejectFacility('fac-pending-1');

    expect(facilityServiceSpy.rejectFacility).toHaveBeenCalledWith('fac-pending-1');
    expect(component.successMessage).toBe('Facility rejected successfully.');
    expect(facilityServiceSpy.getPendingFacilities.calls.count()).toBe(2);
    expect(adminServiceSpy.getDashboard.calls.count()).toBe(2);
  });

  it('should handle facility approval failure with honest error message', () => {
    facilityServiceSpy.approveFacility.and.returnValue(throwError(() => new Error('Approval error')));
    fixture.detectChanges();

    component.approveFacility('fac-pending-1');

    expect(component.errorMessage).toBe('Failed to approve facility.');
  });

  it('should handle facility rejection failure with honest error message', () => {
    facilityServiceSpy.rejectFacility.and.returnValue(throwError(() => new Error('Rejection error')));
    fixture.detectChanges();

    component.rejectFacility('fac-pending-1');

    expect(component.errorMessage).toBe('Failed to reject facility.');
  });

  // =========================================================================
  // P5-17: HONEST LOADING, EMPTY, AND UNAVAILABLE/ERROR STATES
  // =========================================================================

  it('should display honest empty state when there are no pending facilities', () => {
    facilityServiceSpy.getPendingFacilities.and.returnValue(of([]));
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('No facility submissions currently pending review.');
  });

  it('should display explicit user-facing unavailable state when dashboard metrics API fails', () => {
    adminServiceSpy.getDashboard.and.returnValue(throwError(() => new Error('Backend 500 error')));
    fixture.detectChanges();

    expect(component.loadingMetrics).toBeFalse();
    expect(component.dashboardData).toBeNull();
    expect(component.metricsError).toBe('Platform metrics are currently unavailable. Please try again later.');

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Platform Metrics Unavailable:');
    expect(compiled.textContent).toContain('Platform metrics are currently unavailable. Please try again later.');

    // Ensure no fake metric values or display-6 elements are rendered
    expect(compiled.querySelector('.display-6')).toBeNull();

    // Verify Retry button exists
    const retryBtn = Array.from(compiled.querySelectorAll('button')).find(b => b.textContent?.includes('Retry'));
    expect(retryBtn).toBeTruthy();
  });

  it('should display explicit user-facing unavailable state when pending facilities API fails', () => {
    facilityServiceSpy.getPendingFacilities.and.returnValue(throwError(() => new Error('Facilities 500 error')));
    fixture.detectChanges();

    expect(component.loadingFacilities).toBeFalse();
    expect(component.facilitiesError).toBe('Pending facility submissions are currently unavailable.');

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Pending facility submissions are currently unavailable.');

    // Verify Retry button exists
    const retryBtns = Array.from(compiled.querySelectorAll('button')).filter(b => b.textContent?.includes('Retry'));
    expect(retryBtns.length).toBeGreaterThanOrEqual(1);
  });
});
