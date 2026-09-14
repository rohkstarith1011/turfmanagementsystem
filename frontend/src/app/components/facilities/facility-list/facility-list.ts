import { Component, OnInit } from '@angular/core';
import { Facility } from '../../../services/facility';
import { TurfOwnerService } from '../../../services/turf-owner';
import { TurfManagerService } from '../../../services/turf-manager';
import { Auth } from '../../../services/auth';
import { FacilityResponseDTO } from '../../../models/facility.model';

@Component({
  selector: 'app-facility-list',
  templateUrl: './facility-list.html',
  styleUrls: ['./facility-list.css'],
  standalone: false
})
export class FacilityList implements OnInit {
  facilities: FacilityResponseDTO[] = [];
  loading = true;
  error = '';
  selectedFacility: FacilityResponseDTO | null = null;
  actionMessage = '';
  actionError = '';
  deactivatingId = '';

  constructor(
    private facilityService: Facility,
    private turfOwnerService: TurfOwnerService,
    private turfManagerService: TurfManagerService,
    public authService: Auth
  ) {}

  ngOnInit(): void {
    this.loadFacilities();
  }

  openDetail(facility: FacilityResponseDTO): void {
    this.selectedFacility = facility;
  }

  closeDetail(): void {
    this.selectedFacility = null;
  }

  deactivateFacility(facility: FacilityResponseDTO): void {
    if (!confirm(`Are you sure you want to deactivate "${facility.name}"?`)) {
      return;
    }
    this.deactivatingId = facility.facilityId;
    this.actionMessage = '';
    this.actionError = '';
    this.facilityService.deactivateFacility(facility.facilityId).subscribe({
      next: () => {
        this.actionMessage = `Facility "${facility.name}" has been deactivated.`;
        facility.status = 'INACTIVE';
        facility.availability = false;
        this.deactivatingId = '';
      },
      error: (err) => {
        this.actionError = 'Failed to deactivate facility. ' + (err?.error?.message || '');
        this.deactivatingId = '';
      }
    });
  }

  loadFacilities(): void {
    const user = this.authService.currentUserValue;
    if (!user || !user.userId) {
      this.error = 'User not authenticated.';
      this.loading = false;
      return;
    }

    if (this.authService.hasRole('OWNER')) {
      this.turfOwnerService.getOwnerByUserId(user.userId).subscribe({
        next: (owner) => {
          this.facilityService.getFacilitiesByOwner(owner.turfOwnerId).subscribe({
            next: (data) => {
              this.facilities = data;
              this.loading = false;
            },
            error: (err) => {
              this.error = 'Failed to load facilities. Please try again later.';
              this.loading = false;
              console.error(err);
            }
          });
        },
        error: (err) => {
          this.error = 'Failed to resolve turf owner profile.';
          this.loading = false;
          console.error(err);
        }
      });
    } else if (this.authService.hasRole('MANAGER')) {
      this.turfManagerService.getManagerByUserId(user.userId).subscribe({
        next: (manager) => {
          this.facilityService.getFacilitiesByManager(manager.turfManagerId).subscribe({
            next: (data) => {
              this.facilities = data;
              this.loading = false;
            },
            error: (err) => {
              this.error = 'Failed to load assigned facilities.';
              this.loading = false;
              console.error(err);
            }
          });
        },
        error: (err) => {
          this.error = 'Failed to resolve turf manager profile.';
          this.loading = false;
          console.error(err);
        }
      });
    } else {
      this.facilityService.getAllFacilities().subscribe({
        next: (data) => {
          this.facilities = data;
          this.loading = false;
        },
        error: (err) => {
          this.error = 'Failed to load facilities. Please try again later.';
          this.loading = false;
          console.error(err);
        }
      });
    }
  }
}
