import { Component, OnInit } from '@angular/core';
import { Facility } from '../../../services/facility';
import { AdminService } from '../../../services/admin';
import { FacilityResponseDTO } from '../../../models/facility.model';
import { AdminDashboardResponseDTO } from '../../../models/admin.model';

@Component({
  selector: 'app-admin-dashboard',
  standalone: false,
  templateUrl: './admin-dashboard.html',
  styleUrl: './admin-dashboard.css',
})
export class AdminDashboard implements OnInit {
  dashboardData: AdminDashboardResponseDTO | null = null;
  pendingFacilities: FacilityResponseDTO[] = [];
  errorMessage: string = '';
  successMessage: string = '';
  metricsError: string = '';
  facilitiesError: string = '';
  loadingMetrics = true;
  loadingFacilities = true;

  constructor(
    private facilityService: Facility,
    private adminService: AdminService
  ) {}

  ngOnInit(): void {
    this.loadDashboardMetrics();
    this.loadPendingFacilities();
  }

  loadDashboardMetrics(): void {
    this.loadingMetrics = true;
    this.metricsError = '';
    this.adminService.getDashboard().subscribe({
      next: (data) => {
        this.dashboardData = data;
        this.loadingMetrics = false;
      },
      error: (err) => {
        console.error('Failed to load admin dashboard metrics', err);
        this.metricsError = 'Platform metrics are currently unavailable. Please try again later.';
        this.dashboardData = null;
        this.loadingMetrics = false;
      }
    });
  }

  loadPendingFacilities(): void {
    this.loadingFacilities = true;
    this.facilitiesError = '';
    this.facilityService.getPendingFacilities().subscribe({
      next: (data) => {
        this.pendingFacilities = data;
        this.loadingFacilities = false;
      },
      error: (err) => {
        this.facilitiesError = 'Pending facility submissions are currently unavailable.';
        this.loadingFacilities = false;
      }
    });
  }

  approveFacility(id: string): void {
    this.facilityService.approveFacility(id).subscribe({
      next: () => {
        this.successMessage = 'Facility approved successfully.';
        this.loadPendingFacilities();
        this.loadDashboardMetrics();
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
        this.loadPendingFacilities();
        this.loadDashboardMetrics();
      },
      error: (err) => {
        this.errorMessage = 'Failed to reject facility.';
      }
    });
  }
}
