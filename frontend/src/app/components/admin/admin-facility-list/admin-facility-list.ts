import { Component, OnInit } from '@angular/core';
import { Facility } from '../../../services/facility';
import { FacilityResponseDTO } from '../../../models/facility.model';

@Component({
  selector: 'app-admin-facility-list',
  standalone: false,
  templateUrl: './admin-facility-list.html',
  styleUrl: './admin-facility-list.css',
})
export class AdminFacilityList implements OnInit {
  facilities: FacilityResponseDTO[] = [];
  loading = true;
  errorMessage = '';
  successMessage = '';

  constructor(private facilityService: Facility) {}

  ngOnInit(): void {
    this.loadFacilities();
  }

  loadFacilities(): void {
    this.loading = true;
    this.facilityService.getAllFacilities().subscribe({
      next: (data) => {
        this.facilities = data;
        this.loading = false;
      },
      error: (err) => {
        this.errorMessage = 'Failed to load facilities.';
        this.loading = false;
      }
    });
  }

  approveFacility(id: string): void {
    this.facilityService.approveFacility(id).subscribe({
      next: () => {
        this.successMessage = 'Facility approved successfully.';
        this.loadFacilities();
      },
      error: (err) => {
        this.errorMessage = 'Failed to approve facility.';
      }
    });
  }

  rejectFacility(id: string): void {
    this.facilityService.rejectFacility(id).subscribe({
      next: () => {
        this.successMessage = 'Facility rejected successfully.';
        this.loadFacilities();
      },
      error: (err) => {
        this.errorMessage = 'Failed to reject facility.';
      }
    });
  }
}
