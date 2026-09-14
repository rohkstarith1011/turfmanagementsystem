import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Facility } from '../../../services/facility';
import { MasterDataService } from '../../../services/master-data';
import { FacilityResponseDTO } from '../../../models/facility.model';
import { SportResponseDTO } from '../../../models/master-data.model';

@Component({
  selector: 'app-facility-search',
  templateUrl: './facility-search.html',
  styleUrls: ['./facility-search.css'],
  standalone: false
})
export class FacilitySearch implements OnInit {
  allFacilities: FacilityResponseDTO[] = [];
  facilities: FacilityResponseDTO[] = [];
  sports: SportResponseDTO[] = [];
  localities: string[] = [];

  // Active criteria
  targetCity: string = 'Bangalore';
  searchQuery: string = '';
  selectedSportId: string = '';
  selectedLocality: string = '';
  maxPrice: number | null = null;
  sortBy: string = 'rating'; // 'rating' | 'priceAsc' | 'priceDesc' | 'name'
  selectedDate: string = '';

  loading: boolean = true;
  error: string = '';

  constructor(
    private facilityService: Facility,
    private masterDataService: MasterDataService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  ngOnInit(): void {
    // Default date to today
    const today = new Date();
    this.selectedDate = today.toISOString().split('T')[0];

    this.route.queryParams.subscribe(params => {
      if (params['q']) {
        this.searchQuery = params['q'];
      }
      if (params['sportId']) {
        this.selectedSportId = params['sportId'];
      }
      if (params['date']) {
        this.selectedDate = params['date'];
      }
      this.loadDiscoveryData();
    });
  }

  loadDiscoveryData(): void {
    this.loading = true;
    this.error = '';

    // Load available sports for filter
    this.masterDataService.getAllSports().subscribe({
      next: (sportsData) => {
        this.sports = (sportsData || []).filter(s => s.status === 'ACTIVE');
      },
      error: (err) => {
        console.warn('Could not load sports filter list', err);
      }
    });

    // Authoritative dynamic discovery: load all facilities and scope to Bangalore ACTIVE + available
    this.facilityService.getAllFacilities().subscribe({
      next: (data) => {
        const rawFacilities = data || [];
        // Requirement 1 & 2: Dynamic player discovery must display every ACTIVE + available facility
        // returned by backend for Bangalore. No hardcoded turf catalogue.
        this.allFacilities = rawFacilities.filter(f => {
          const isBangalore = f.city && f.city.trim().toLowerCase() === this.targetCity.toLowerCase();
          const isActive = f.status === 'ACTIVE';
          const isAvailable = f.availability === true;
          return isBangalore && isActive && isAvailable;
        });

        // Derive unique localities from authoritative Bangalore facilities
        const localitySet = new Set<string>();
        this.allFacilities.forEach(f => {
          if (f.locality && f.locality.trim() !== '') {
            localitySet.add(f.locality.trim());
          }
        });
        this.localities = Array.from(localitySet).sort();

        this.applyFiltersAndSort();
        this.loading = false;
      },
      error: (err) => {
        console.error('Failed to load facilities', err);
        this.error = 'Unable to connect to the venue catalogue. Please check your connection and try again.';
        this.allFacilities = [];
        this.facilities = [];
        this.loading = false;
      }
    });
  }

  onFilterChange(): void {
    this.applyFiltersAndSort();
  }

  applyFiltersAndSort(): void {
    let result = [...this.allFacilities];

    // Core Criteria Search: Name, Locality, or Address
    if (this.searchQuery && this.searchQuery.trim() !== '') {
      const q = this.searchQuery.trim().toLowerCase();
      result = result.filter(f =>
        (f.name && f.name.toLowerCase().includes(q)) ||
        (f.locality && f.locality.toLowerCase().includes(q)) ||
        (f.address && f.address.toLowerCase().includes(q)) ||
        (f.location && f.location.toLowerCase().includes(q))
      );
    }

    // Locality Filter
    if (this.selectedLocality && this.selectedLocality.trim() !== '') {
      result = result.filter(f => f.locality && f.locality.toLowerCase() === this.selectedLocality.toLowerCase());
    }

    // Price Filter
    if (this.maxPrice !== null && this.maxPrice > 0) {
      result = result.filter(f => f.basePrice != null && f.basePrice <= this.maxPrice!);
    }

    // Truthful Sorting
    result.sort((a, b) => {
      switch (this.sortBy) {
        case 'priceAsc':
          return (a.basePrice || 0) - (b.basePrice || 0);
        case 'priceDesc':
          return (b.basePrice || 0) - (a.basePrice || 0);
        case 'name':
          return (a.name || '').localeCompare(b.name || '');
        case 'rating':
        default:
          return (b.rating || 0) - (a.rating || 0);
      }
    });

    this.facilities = result;
  }

  resetFilters(): void {
    this.searchQuery = '';
    this.selectedSportId = '';
    this.selectedLocality = '';
    this.maxPrice = null;
    this.sortBy = 'rating';
    this.applyFiltersAndSort();
  }

  getPrimaryImageUrl(facility: FacilityResponseDTO): string | null {
    if (!facility.images || facility.images.length === 0) {
      return null;
    }
    const primary = facility.images.find(img => img.isPrimary);
    return primary ? primary.imageUrl : facility.images[0].imageUrl;
  }

  getDetailQueryParams(): { [key: string]: string } {
    const params: { [key: string]: string } = {};
    if (this.selectedDate) {
      params['date'] = this.selectedDate;
    }
    return params;
  }

  retry(): void {
    this.loadDiscoveryData();
  }
}
