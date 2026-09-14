import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RouterTestingModule } from '@angular/router/testing';
import { of, throwError } from 'rxjs';
import { CoachDashboard } from './coach-dashboard';
import { Coach } from '../../../services/coach/coach';
import { Auth } from '../../../services/auth';
import { CoachResponseDTO, CoachingClassResponseDTO } from '../../../models/coach.model';

describe('CoachDashboard Component (5D Objectives P5-36, P5-37)', () => {
  let component: CoachDashboard;
  let fixture: ComponentFixture<CoachDashboard>;
  let mockCoachService: jasmine.SpyObj<Coach>;
  let mockAuthService: jasmine.SpyObj<Auth>;

  const mockCoach: CoachResponseDTO = {
    coachId: 'CCH-301',
    userId: 'u-coach-1',
    name: 'Carlos Coach',
    email: 'carlos@turf.com',
    phone: '9888877777',
    status: 'ACTIVE',
    specialization: 'Football Striking & Finishing',
    turfSportId: 'TS-101'
  };

  const mockClasses: CoachingClassResponseDTO[] = [
    {
      coachingClassId: 'CLS-401',
      coachId: 'CCH-301',
      turfSportId: 'TS-101',
      name: 'Weekend Football Academy',
      description: 'Weekend Football Academy for youth',
      classType: 'GROUP',
      fee: 2500,
      registrationLimit: 20,
      startDate: '2026-10-01',
      endDate: '2026-12-31',
      status: 'ACTIVE'
    }
  ];

  beforeEach(async () => {
    mockCoachService = jasmine.createSpyObj('Coach', ['getCoachByUserId', 'getCoachingClassesByCoach', 'getAllCoachingClasses']);
    mockAuthService = jasmine.createSpyObj('Auth', [], {
      currentUserValue: { userId: 'u-coach-1', name: 'Carlos Coach', email: 'carlos@turf.com', roles: ['ROLE_COACH'], token: 'jwt' }
    });

    mockCoachService.getCoachByUserId.and.returnValue(of(mockCoach));
    mockCoachService.getCoachingClassesByCoach.and.returnValue(of(mockClasses));

    await TestBed.configureTestingModule({
      declarations: [CoachDashboard],
      imports: [RouterTestingModule],
      providers: [
        { provide: Coach, useValue: mockCoachService },
        { provide: Auth, useValue: mockAuthService }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(CoachDashboard);
    component = fixture.componentInstance;
  });

  it('should create and load coach profile and own coaching classes on init (P5-36, P5-37)', () => {
    fixture.detectChanges();
    expect(component).toBeTruthy();
    expect(mockCoachService.getCoachByUserId).toHaveBeenCalledWith('u-coach-1');
    expect(mockCoachService.getCoachingClassesByCoach).toHaveBeenCalledWith('CCH-301');
    expect(mockCoachService.getAllCoachingClasses).not.toHaveBeenCalled();
    expect(component.coach).toEqual(mockCoach);
    expect(component.coachingClasses.length).toBe(1);
    expect(component.loading).toBeFalse();
  });

  it('should render authentic coach specialization and status without fabricated fallbacks (P5-37)', () => {
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Coach ID: CCH-301');
    expect(el.textContent).toContain('Football Striking & Finishing');
    expect(el.textContent).toContain('Weekend Football Academy');
    expect(el.textContent).not.toContain('Certified Coach');
  });

  it('CRITICAL SAFEGUARD: should NEVER call getAllCoachingClasses and show honest unavailable notice when coach profile resolution fails (P5-37)', () => {
    mockCoachService.getCoachByUserId.and.returnValue(throwError(() => new Error('Coach profile not found')));
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;

    // Verify getAllCoachingClasses was NEVER invoked
    expect(mockCoachService.getAllCoachingClasses).not.toHaveBeenCalled();
    expect(component.coach).toBeNull();
    expect(component.coachingClasses.length).toBe(0);
    expect(component.errorMessage).toContain('Coach profile not found for this user account. Please contact administrator.');
    expect(el.querySelector('.alert-danger')).not.toBeNull();
    expect(el.textContent).toContain('Not specified');
    expect(el.textContent).toContain('Unavailable');
    expect(el.textContent).not.toContain('Certified Coach');
  });

  it('should render honest empty state when coach has no classes registered (P5-37)', () => {
    mockCoachService.getCoachingClassesByCoach.and.returnValue(of([]));
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('No active coaching classes registered under your profile.');
  });
});
