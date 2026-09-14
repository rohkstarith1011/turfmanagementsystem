import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RouterTestingModule } from '@angular/router/testing';
import { of, throwError } from 'rxjs';
import { ManagerDashboard } from './manager-dashboard';
import { TurfManagerService } from '../../../services/turf-manager';
import { Facility } from '../../../services/facility';
import { Auth } from '../../../services/auth';
import { TurfManagerResponseDTO } from '../../../models/manager.model';
import { FacilityResponseDTO } from '../../../models/facility.model';

describe('ManagerDashboard Component (5C Objectives P5-26, P5-27, P5-28)', () => {
  let component: ManagerDashboard;
  let fixture: ComponentFixture<ManagerDashboard>;
  let mockTurfManagerService: jasmine.SpyObj<TurfManagerService>;
  let mockFacilityService: jasmine.SpyObj<Facility>;
  let mockAuthService: jasmine.SpyObj<Auth>;

  const mockManager: TurfManagerResponseDTO = {
    turfManagerId: 'TFM-201',
    userId: 'u-mgr-1',
    name: 'Michael Manager',
    email: 'michael@turf.com',
    phone: '9123456780',
    status: 'ACTIVE'
  };

  const mockFacilities: FacilityResponseDTO[] = [
    {
      facilityId: 'FAC-201',
      ownerId: 'TFO-101',
      managerId: 'MGR-201',
      name: 'Central City Arena',
      location: 'Central',
      address: '789 Central Ave',
      city: 'Bangalore',
      state: 'Karnataka',
      locality: 'Koramangala',
      capacity: 30,
      openingTime: '06:00:00',
      closingTime: '23:00:00',
      basePrice: 1800,
      rules: 'Standard arena rules',
      status: 'ACTIVE'
    }
  ];

  beforeEach(async () => {
    mockTurfManagerService = jasmine.createSpyObj('TurfManagerService', ['getManagerByUserId']);
    mockFacilityService = jasmine.createSpyObj('Facility', ['getFacilitiesByManager']);
    mockAuthService = jasmine.createSpyObj('Auth', [], {
      currentUserValue: { userId: 'u-mgr-1', name: 'Michael Manager', email: 'michael@turf.com', roles: ['ROLE_MANAGER'], token: 'jwt' }
    });

    mockTurfManagerService.getManagerByUserId.and.returnValue(of(mockManager));
    mockFacilityService.getFacilitiesByManager.and.returnValue(of(mockFacilities));

    await TestBed.configureTestingModule({
      declarations: [ManagerDashboard],
      imports: [RouterTestingModule],
      providers: [
        { provide: TurfManagerService, useValue: mockTurfManagerService },
        { provide: Facility, useValue: mockFacilityService },
        { provide: Auth, useValue: mockAuthService }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ManagerDashboard);
    component = fixture.componentInstance;
  });

  it('should create and load manager profile and assigned facilities (P5-27)', () => {
    fixture.detectChanges();
    expect(component).toBeTruthy();
    expect(mockTurfManagerService.getManagerByUserId).toHaveBeenCalledWith('u-mgr-1');
    expect(mockFacilityService.getFacilitiesByManager).toHaveBeenCalledWith('TFM-201');
    expect(component.manager).toEqual(mockManager);
    expect(component.facilities.length).toBe(1);
    expect(component.loading).toBeFalse();
  });

  it('should render operational details and assigned facility attributes (P5-27, P5-28)', () => {
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Manager ID: TFM-201');
    expect(el.textContent).toContain('Central City Arena');
    expect(el.textContent).toContain('ACTIVE');
    expect(el.textContent).toContain('Bangalore, Karnataka');
  });

  it('should provide operational entry points for slots, photos, and AI demand forecast (P5-28)', () => {
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('a[href*="/facilities/FAC-201/slots"]')).not.toBeNull();
    expect(el.querySelector('a[href*="/facilities/FAC-201/images"]')).not.toBeNull();
    expect(el.querySelector('a[routerLink="/ai/demand-forecast"]')).not.toBeNull();
  });

  it('should render honest empty state when manager has no assigned facilities (P5-28)', () => {
    mockFacilityService.getFacilitiesByManager.and.returnValue(of([]));
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('No facilities are currently assigned to your manager profile.');
  });

  it('should render honest error alert when manager profile resolution fails (P5-27)', () => {
    mockTurfManagerService.getManagerByUserId.and.returnValue(throwError(() => new Error('Not found')));
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(component.errorMessage).toBe('Failed to load turf manager profile.');
    expect(el.querySelector('.alert-danger')).not.toBeNull();
  });
});
