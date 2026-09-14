import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RouterTestingModule } from '@angular/router/testing';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { PlayerHome } from './player-home';
import { Auth } from '../../../services/auth';
import { AuthResponseDTO } from '../../../models/auth.model';

import { Facility } from '../../../services/facility';
import { of } from 'rxjs';

describe('PlayerHome Component (5D Objectives P5-31, P5-33, P5-34, P5-35)', () => {
  let component: PlayerHome;
  let fixture: ComponentFixture<PlayerHome>;
  let router: Router;
  let mockAuthService: jasmine.SpyObj<Auth>;
  let mockFacilityService: jasmine.SpyObj<Facility>;

  const mockUser: AuthResponseDTO = {
    userId: 'u-player-1',
    name: 'Paul Player',
    email: 'paul@turf.com',
    roles: ['ROLE_PLAYER'],
    token: 'jwt'
  };

  beforeEach(async () => {
    mockAuthService = jasmine.createSpyObj('Auth', [], {
      currentUserValue: mockUser
    });
    mockFacilityService = jasmine.createSpyObj('Facility', ['getAllFacilities']);
    mockFacilityService.getAllFacilities.and.returnValue(of([]));

    await TestBed.configureTestingModule({
      declarations: [PlayerHome],
      imports: [RouterTestingModule, FormsModule],
      providers: [
        { provide: Auth, useValue: mockAuthService },
        { provide: Facility, useValue: mockFacilityService }
      ]
    }).compileComponents();

    router = TestBed.inject(Router);
    spyOn(router, 'navigate');

    fixture = TestBed.createComponent(PlayerHome);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create and display welcome banner with player name (P5-31)', () => {
    expect(component).toBeTruthy();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Hello, Paul Player!');
  });

  it('should navigate to /player/search with query param when search query is entered (P5-33)', () => {
    component.searchQuery = 'Football Indiranagar';
    component.onSearch();
    expect(router.navigate).toHaveBeenCalledWith(['/player/search'], {
      queryParams: { q: 'Football Indiranagar' }
    });
  });

  it('should navigate to /player/search without params when search query is empty (P5-33)', () => {
    component.searchQuery = '   ';
    component.onSearch();
    expect(router.navigate).toHaveBeenCalledWith(['/player/search']);
  });

  it('should render all 5 core capability entry cards including Player Profile (P5-33, P5-34, P5-35)', () => {
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('a[routerLink="/player/search"]')).not.toBeNull();
    expect(el.querySelector('a[routerLink="/player/bookings"]')).not.toBeNull();
    expect(el.querySelector('a[routerLink="/teams"]')).not.toBeNull();
    expect(el.querySelector('a[routerLink="/coaches"]')).not.toBeNull();
    expect(el.querySelector('a[routerLink="/player/profile"]')).not.toBeNull();
  });

  it('should NOT render fabricated "Account Active" badge (P5-35)', () => {
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).not.toContain('Account Active');
  });
});
