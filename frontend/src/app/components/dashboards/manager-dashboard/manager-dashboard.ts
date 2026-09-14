import { Component, OnInit } from '@angular/core';
import { TurfManagerService } from '../../../services/turf-manager';
import { Facility } from '../../../services/facility';
import { Auth } from '../../../services/auth';
import { TurfManagerResponseDTO } from '../../../models/manager.model';
import { FacilityResponseDTO } from '../../../models/facility.model';

@Component({
  selector: 'app-manager-dashboard',
  standalone: false,
  templateUrl: './manager-dashboard.html',
  styleUrl: './manager-dashboard.css'
})
export class ManagerDashboard implements OnInit {
  manager: TurfManagerResponseDTO | null = null;
  facilities: FacilityResponseDTO[] = [];
  loading = true;
  errorMessage = '';

  constructor(
    private turfManagerService: TurfManagerService,
    private facilityService: Facility,
    private authService: Auth
  ) {}

  ngOnInit(): void {
    this.loadManagerData();
  }

  loadManagerData(): void {
    const user = this.authService.currentUserValue;
    if (!user || !user.userId) {
      this.errorMessage = 'You must be logged in as a Turf Manager.';
      this.loading = false;
      return;
    }

    this.turfManagerService.getManagerByUserId(user.userId).subscribe({
      next: (manager) => {
        this.manager = manager;
        this.loadAssignedFacilities(manager.turfManagerId);
      },
      error: (err) => {
        console.error('Failed to resolve turf manager profile', err);
        this.errorMessage = 'Failed to load turf manager profile.';
        this.loading = false;
      }
    });
  }

  loadAssignedFacilities(managerId: string): void {
    this.facilityService.getFacilitiesByManager(managerId).subscribe({
      next: (data) => {
        this.facilities = data;
        this.loading = false;
      },
      error: (err) => {
        console.error('Failed to load manager assigned facilities', err);
        this.errorMessage = 'Failed to load assigned facilities.';
        this.loading = false;
      }
    });
  }
}
