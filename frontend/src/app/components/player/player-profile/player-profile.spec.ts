import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RouterTestingModule } from '@angular/router/testing';
import { of, throwError, NEVER } from 'rxjs';
import { PlayerProfile } from './player-profile';
import { PlayerService } from '../../../services/player';
import { Auth } from '../../../services/auth';
import { PlayerResponseDTO } from '../../../models/player.model';

describe('PlayerProfile Component (5D Objective P5-32)', () => {
  let component: PlayerProfile;
  let fixture: ComponentFixture<PlayerProfile>;
  let mockPlayerService: jasmine.SpyObj<PlayerService>;
  let mockAuthService: jasmine.SpyObj<Auth>;

  const mockPlayer: PlayerResponseDTO = {
    playerId: 'PLY-501',
    userId: 'u-player-1',
    name: 'Paul Player',
    email: 'paul@turf.com',
    phone: '9988776655',
    status: 'ACTIVE',
    locality: 'Koramangala 4th Block',
    skillLevel: 'INTERMEDIATE',
    preferredSports: 'Football, Badminton'
  };

  beforeEach(async () => {
    mockPlayerService = jasmine.createSpyObj('PlayerService', ['getPlayerByUserId']);
    mockAuthService = jasmine.createSpyObj('Auth', [], {
      currentUserValue: { userId: 'u-player-1', name: 'Paul Player', email: 'paul@turf.com', roles: ['ROLE_PLAYER'], token: 'jwt' }
    });

    mockPlayerService.getPlayerByUserId.and.returnValue(of(mockPlayer));

    await TestBed.configureTestingModule({
      declarations: [PlayerProfile],
      imports: [RouterTestingModule],
      providers: [
        { provide: PlayerService, useValue: mockPlayerService },
        { provide: Auth, useValue: mockAuthService }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(PlayerProfile);
    component = fixture.componentInstance;
  });

  it('should create and load authentic player profile data on init (P5-32)', () => {
    fixture.detectChanges();
    expect(component).toBeTruthy();
    expect(mockPlayerService.getPlayerByUserId).toHaveBeenCalledWith('u-player-1');
    expect(component.player).toEqual(mockPlayer);
    expect(component.loading).toBeFalse();
  });

  it('should render all authentic PlayerResponseDTO fields in DOM (P5-32)', () => {
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Paul Player');
    expect(el.textContent).toContain('Player ID: PLY-501');
    expect(el.textContent).toContain('paul@turf.com');
    expect(el.textContent).toContain('9988776655');
    expect(el.textContent).toContain('ACTIVE');
    expect(el.textContent).toContain('Koramangala 4th Block');
    expect(el.textContent).toContain('INTERMEDIATE');
    expect(el.textContent).toContain('Football, Badminton');
    expect(el.textContent).toContain('u-player-1');
  });

  it('should NOT render any fabricated "Account Active" badge (P5-32)', () => {
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).not.toContain('Account Active');
  });

  it('should display honest profile-unavailable notice when player profile is not found (P5-32)', () => {
    mockPlayerService.getPlayerByUserId.and.returnValue(throwError(() => new Error('Not found')));
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(component.errorMessage).toContain('Player profile is currently unavailable or has not been registered.');
    expect(el.querySelector('.alert-warning')).not.toBeNull();
    expect(component.player).toBeNull();
  });

  it('should render loading spinner during profile fetch (P5-32)', () => {
    mockPlayerService.getPlayerByUserId.and.returnValue(NEVER);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(component.loading).toBeTrue();
    expect(el.querySelector('.spinner-border')).not.toBeNull();
  });
});
