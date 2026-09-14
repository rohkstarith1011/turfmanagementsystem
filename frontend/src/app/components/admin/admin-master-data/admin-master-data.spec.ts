import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RouterTestingModule } from '@angular/router/testing';
import { HttpClientTestingModule } from '@angular/common/http/testing';
import { of, throwError } from 'rxjs';
import { AdminMasterData } from './admin-master-data';
import { MasterDataService } from '../../../services/master-data';
import { SportResponseDTO, AmenityResponseDTO } from '../../../models/master-data.model';

describe('AdminMasterData Component (P5-15 & P5-17)', () => {
  let component: AdminMasterData;
  let fixture: ComponentFixture<AdminMasterData>;
  let masterDataServiceSpy: jasmine.SpyObj<MasterDataService>;

  const mockSports: SportResponseDTO[] = [
    { sportId: 'sp-1', name: 'Football', description: 'Outdoor field sport', status: 'ACTIVE' },
    { sportId: 'sp-2', name: 'Cricket', description: 'Bat and ball pitch sport', status: 'ACTIVE' }
  ];

  const mockAmenities: AmenityResponseDTO[] = [
    { amenityId: 'am-1', name: 'Floodlights', description: 'Night lighting system', status: 'ACTIVE' },
    { amenityId: 'am-2', name: 'Changing Rooms', description: 'Player locker rooms', status: 'ACTIVE' }
  ];

  beforeEach(async () => {
    masterDataServiceSpy = jasmine.createSpyObj('MasterDataService', ['getAllSports', 'getAllAmenities']);
    masterDataServiceSpy.getAllSports.and.returnValue(of(mockSports));
    masterDataServiceSpy.getAllAmenities.and.returnValue(of(mockAmenities));

    await TestBed.configureTestingModule({
      declarations: [AdminMasterData],
      imports: [RouterTestingModule, HttpClientTestingModule],
      providers: [
        { provide: MasterDataService, useValue: masterDataServiceSpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(AdminMasterData);
    component = fixture.componentInstance;
  });

  it('should create and load sports and amenities on init', () => {
    fixture.detectChanges();
    expect(component).toBeTruthy();
    expect(masterDataServiceSpy.getAllSports).toHaveBeenCalled();
    expect(masterDataServiceSpy.getAllAmenities).toHaveBeenCalled();
    expect(component.sports.length).toBe(2);
    expect(component.amenities.length).toBe(2);
    expect(component.loadingSports).toBeFalse();
    expect(component.loadingAmenities).toBeFalse();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Football');
    expect(compiled.textContent).toContain('Cricket');
    expect(compiled.textContent).toContain('Floodlights');
    expect(compiled.textContent).toContain('Changing Rooms');
  });

  it('should display honest empty state when no sports or amenities exist', () => {
    masterDataServiceSpy.getAllSports.and.returnValue(of([]));
    masterDataServiceSpy.getAllAmenities.and.returnValue(of([]));
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('No active sports found in the system.');
    expect(compiled.textContent).toContain('No active amenities found in the system.');
  });

  it('should display honest error state when sports API fails', () => {
    masterDataServiceSpy.getAllSports.and.returnValue(throwError(() => new Error('Sports 500 error')));
    fixture.detectChanges();

    expect(component.loadingSports).toBeFalse();
    expect(component.sportsError).toBe('Failed to load sports master data.');
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Failed to load sports master data.');
  });

  it('should display honest error state when amenities API fails', () => {
    masterDataServiceSpy.getAllAmenities.and.returnValue(throwError(() => new Error('Amenities 500 error')));
    fixture.detectChanges();

    expect(component.loadingAmenities).toBeFalse();
    expect(component.amenitiesError).toBe('Failed to load amenities master data.');
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Failed to load amenities master data.');
  });

  it('should render N/A and not fabricate ACTIVE when status is null or empty (P5-44)', () => {
    const sportsWithEmptyStatus: SportResponseDTO[] = [
      { sportId: 'sp-3', name: 'Tennis', description: 'Racket sport', status: '' }
    ];
    const amenitiesWithEmptyStatus: AmenityResponseDTO[] = [
      { amenityId: 'am-3', name: 'WiFi', description: 'Internet access', status: '' }
    ];
    masterDataServiceSpy.getAllSports.and.returnValue(of(sportsWithEmptyStatus));
    masterDataServiceSpy.getAllAmenities.and.returnValue(of(amenitiesWithEmptyStatus));
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const badges = compiled.querySelectorAll('span.badge');
    const badgeTexts = Array.from(badges).map(b => b.textContent?.trim());
    expect(badgeTexts).toContain('N/A');
    expect(badgeTexts).not.toContain('ACTIVE');
  });
});
