import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Auth } from '../../../services/auth';
import { Facility } from '../../../services/facility';
import { AuthResponseDTO } from '../../../models/auth.model';
import { FacilityResponseDTO } from '../../../models/facility.model';

@Component({
  selector: 'app-player-home',
  standalone: false,
  templateUrl: './player-home.html',
  styleUrl: './player-home.css',
})
export class PlayerHome implements OnInit {
  searchQuery: string = '';
  currentUser: AuthResponseDTO | null = null;
  featuredBangaloreFacilities: FacilityResponseDTO[] = [];
  loadingFeatured: boolean = true;

  constructor(
    private router: Router,
    private authService: Auth,
    private facilityService: Facility
  ) {}

  ngOnInit(): void {
    this.currentUser = this.authService.currentUserValue;
    this.loadFeaturedVenues();
  }

  loadFeaturedVenues(): void {
    this.loadingFeatured = true;
    this.facilityService.getAllFacilities().subscribe({
      next: (facilities) => {
        const activeBangalore = (facilities || []).filter(f =>
          f.city && f.city.trim().toLowerCase() === 'bangalore' &&
          f.status === 'ACTIVE' &&
          f.availability === true
        );
        // Sort highest rated first
        this.featuredBangaloreFacilities = activeBangalore.sort((a, b) => (b.rating || 0) - (a.rating || 0)).slice(0, 3);
        this.loadingFeatured = false;
      },
      error: (err) => {
        console.warn('Could not load featured venues', err);
        this.loadingFeatured = false;
      }
    });
  }

  getPrimaryImageUrl(facility: FacilityResponseDTO): string | null {
    if (!facility.images || facility.images.length === 0) {
      return null;
    }
    const primary = facility.images.find(img => img.isPrimary);
    return primary ? primary.imageUrl : facility.images[0].imageUrl;
  }

  onSearch(): void {
    if (this.searchQuery && this.searchQuery.trim() !== '') {
      this.router.navigate(['/player/search'], { queryParams: { q: this.searchQuery.trim() } });
    } else {
      this.router.navigate(['/player/search']);
    }
  }
}
