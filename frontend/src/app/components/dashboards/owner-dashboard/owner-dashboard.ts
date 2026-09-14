import { Component, OnInit } from '@angular/core';
import { TurfOwnerService } from '../../../services/turf-owner';
import { Facility } from '../../../services/facility';
import { Auth } from '../../../services/auth';
import { TurfOwnerDashboardResponseDTO, TurfOwnerResponseDTO } from '../../../models/owner.model';
import { FacilityResponseDTO } from '../../../models/facility.model';

@Component({
  selector: 'app-owner-dashboard',
  standalone: false,
  templateUrl: './owner-dashboard.html',
  styleUrl: './owner-dashboard.css',
})
export class OwnerDashboard implements OnInit {
  owner: TurfOwnerResponseDTO | null = null;
  dashboardData: TurfOwnerDashboardResponseDTO | null = null;
  facilities: FacilityResponseDTO[] = [];
  loading = true;
  errorMessage = '';

  constructor(
    private turfOwnerService: TurfOwnerService,
    private facilityService: Facility,
    private authService: Auth
  ) {}

  ngOnInit(): void {
    this.loadOwnerData();
  }

  loadOwnerData(): void {
    const user = this.authService.currentUserValue;
    if (!user || !user.userId) {
      this.errorMessage = 'You must be logged in as an owner.';
      this.loading = false;
      return;
    }

    this.turfOwnerService.getOwnerByUserId(user.userId).subscribe({
      next: (owner) => {
        this.owner = owner;
        this.loadOwnerDashboard(owner.turfOwnerId);
        this.loadOwnerFacilities(owner.turfOwnerId);
      },
      error: (err) => {
        console.error('Failed to resolve turf owner profile', err);
        this.errorMessage = 'Failed to load turf owner profile.';
        this.loading = false;
      }
    });
  }

  loadOwnerDashboard(ownerId: string): void {
    this.turfOwnerService.getDashboard(ownerId).subscribe({
      next: (data) => {
        this.dashboardData = data;
        this.loading = false;
      },
      error: (err) => {
        console.error('Failed to load owner dashboard metrics', err);
        this.loading = false;
      }
    });
  }

  loadOwnerFacilities(ownerId: string): void {
    this.facilityService.getFacilitiesByOwner(ownerId).subscribe({
      next: (data) => {
        this.facilities = data;
      },
      error: (err) => {
        console.error('Failed to load owner facilities', err);
      }
    });
  }
}
