import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FacilitySearch } from './facility-search';
import { Facility } from '../../../services/facility';
import { MasterDataService } from '../../../services/master-data';
import { ActivatedRoute, Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { FormsModule } from '@angular/forms';
import { RouterTestingModule } from '@angular/router/testing';
import { FacilityResponseDTO } from '../../../models/facility.model';
import { SportResponseDTO } from '../../../models/master-data.model';

describe('FacilitySearch', () => {
  let component: FacilitySearch;
  let fixture: ComponentFixture<FacilitySearch>;
  let facilityServiceMock: jasmine.SpyObj<Facility>;
  let masterDataServiceMock: jasmine.SpyObj<MasterDataService>;

  const mockFacilities: FacilityResponseDTO[] = [
    {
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
      rules: 'Non-marking shoes required',
      rating: 4.8,
      availability: true,
      status: 'ACTIVE',
      images: [
        { imageId: 'img-1', facilityId: 'fac-1', isPrimary: true, imageUrl: '/api/facilities/images/img-1' }
      ]
    },
    {
      facilityId: 'fac-2',
      name: 'Indiranagar Cricket Turf',
      ownerId: 'own-2',
      managerId: 'man-2',
      location: 'Indiranagar 100ft',
      address: '12th Main',
      locality: 'Indiranagar',
      city: 'Bangalore',
      state: 'Karnataka',
      capacity: 20,
      openingTime: '07:00:00',
      closingTime: '22:00:00',
      basePrice: 1500,
      rules: 'Bring your own kit',
      rating: 4.5,
      availability: true,
      status: 'ACTIVE',
      images: []
    },
    {
      facilityId: 'fac-3',
      name: 'Mumbai Turf (Not in Bangalore)',
      ownerId: 'own-3',
      managerId: 'man-3',
      location: 'Bandra',
      address: 'Sea Face',
      locality: 'Bandra',
      city: 'Mumbai',
      state: 'Maharashtra',
      capacity: 10,
      openingTime: '06:00:00',
      closingTime: '22:00:00',
      basePrice: 2000,
      rules: 'No smoking',
      rating: 4.9,
      availability: true,
      status: 'ACTIVE',
      images: []
    },
    {
      facilityId: 'fac-4',
      name: 'Inactive Bangalore Turf',
      ownerId: 'own-4',
      managerId: 'man-4',
      location: 'Whitefield',
      address: 'ITPL Road',
      locality: 'Whitefield',
      city: 'Bangalore',
      state: 'Karnataka',
      capacity: 12,
      openingTime: '06:00:00',
      closingTime: '22:00:00',
      basePrice: 800,
      rules: 'No spikes',
      rating: 4.0,
      availability: false,
      status: 'PENDING_APPROVAL',
      images: []
    }
  ];

  const mockSports: SportResponseDTO[] = [
    { sportId: 'sp-1', name: 'Football', description: 'Soccer', status: 'ACTIVE' },
    { sportId: 'sp-2', name: 'Cricket', description: 'Box cricket', status: 'ACTIVE' }
  ];

  beforeEach(async () => {
    facilityServiceMock = jasmine.createSpyObj('Facility', ['getAllFacilities']);
    masterDataServiceMock = jasmine.createSpyObj('MasterDataService', ['getAllSports']);

    facilityServiceMock.getAllFacilities.and.returnValue(of(mockFacilities));
    masterDataServiceMock.getAllSports.and.returnValue(of(mockSports));

    await TestBed.configureTestingModule({
      declarations: [FacilitySearch],
      imports: [FormsModule, RouterTestingModule],
      providers: [
        { provide: Facility, useValue: facilityServiceMock },
        { provide: MasterDataService, useValue: masterDataServiceMock },
        {
          provide: ActivatedRoute,
          useValue: {
            queryParams: of({})
          }
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(FacilitySearch);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create and load dynamic Bangalore facilities (P6-01, P6-02)', () => {
    expect(component).toBeTruthy();
    expect(facilityServiceMock.getAllFacilities).toHaveBeenCalled();
    // Only ACTIVE + available facilities in Bangalore should be included
    expect(component.allFacilities.length).toBe(2);
    expect(component.allFacilities.map(f => f.facilityId)).toEqual(['fac-1', 'fac-2']);
  });

  it('should correctly derive localities from active Bangalore facilities', () => {
    expect(component.localities).toEqual(['Indiranagar', 'Koramangala']);
  });

  it('should filter facilities by search query matching name or locality (P6-03)', () => {
    component.searchQuery = 'Indiranagar';
    component.applyFiltersAndSort();
    expect(component.facilities.length).toBe(1);
    expect(component.facilities[0].facilityId).toBe('fac-2');
  });

  it('should filter facilities by locality dropdown (P6-05)', () => {
    component.selectedLocality = 'Koramangala';
    component.applyFiltersAndSort();
    expect(component.facilities.length).toBe(1);
    expect(component.facilities[0].facilityId).toBe('fac-1');
  });

  it('should filter facilities by maxPrice (P6-05)', () => {
    component.maxPrice = 1300;
    component.applyFiltersAndSort();
    expect(component.facilities.length).toBe(1);
    expect(component.facilities[0].facilityId).toBe('fac-1');
  });

  it('should truthfully sort facilities by price ascending and descending (P6-06)', () => {
    component.sortBy = 'priceAsc';
    component.applyFiltersAndSort();
    expect(component.facilities[0].basePrice).toBe(1200);
    expect(component.facilities[1].basePrice).toBe(1500);

    component.sortBy = 'priceDesc';
    component.applyFiltersAndSort();
    expect(component.facilities[0].basePrice).toBe(1500);
    expect(component.facilities[1].basePrice).toBe(1200);
  });

  it('should truthfully sort facilities by rating (P6-06)', () => {
    component.sortBy = 'rating';
    component.applyFiltersAndSort();
    expect(component.facilities[0].rating).toBe(4.8);
    expect(component.facilities[1].rating).toBe(4.5);
  });

  it('should return primary image URL when present, or null when absent (P6-04)', () => {
    const primaryImg = component.getPrimaryImageUrl(mockFacilities[0]);
    expect(primaryImg).toBe('/api/facilities/images/img-1');

    const noImg = component.getPrimaryImageUrl(mockFacilities[1]);
    expect(noImg).toBeNull();
  });

  it('should handle API failure gracefully with honest error state (P6-09)', () => {
    facilityServiceMock.getAllFacilities.and.returnValue(throwError(() => new Error('Server error')));
    component.loadDiscoveryData();
    expect(component.loading).toBeFalse();
    expect(component.error).toContain('Unable to connect');
    expect(component.facilities.length).toBe(0);
  });
});
