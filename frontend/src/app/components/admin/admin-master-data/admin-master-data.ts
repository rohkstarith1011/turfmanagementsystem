import { Component, OnInit } from '@angular/core';
import { MasterDataService } from '../../../services/master-data';
import { SportResponseDTO, AmenityResponseDTO } from '../../../models/master-data.model';

@Component({
  selector: 'app-admin-master-data',
  standalone: false,
  templateUrl: './admin-master-data.html',
  styleUrl: './admin-master-data.css',
})
export class AdminMasterData implements OnInit {
  sports: SportResponseDTO[] = [];
  amenities: AmenityResponseDTO[] = [];
  loadingSports = true;
  loadingAmenities = true;
  sportsError = '';
  amenitiesError = '';

  constructor(private masterDataService: MasterDataService) {}

  ngOnInit(): void {
    this.loadSports();
    this.loadAmenities();
  }

  loadSports(): void {
    this.loadingSports = true;
    this.sportsError = '';
    this.masterDataService.getAllSports().subscribe({
      next: (data) => {
        this.sports = data || [];
        this.loadingSports = false;
      },
      error: (err) => {
        this.sportsError = 'Failed to load sports master data.';
        this.loadingSports = false;
      }
    });
  }

  loadAmenities(): void {
    this.loadingAmenities = true;
    this.amenitiesError = '';
    this.masterDataService.getAllAmenities().subscribe({
      next: (data) => {
        this.amenities = data || [];
        this.loadingAmenities = false;
      },
      error: (err) => {
        this.amenitiesError = 'Failed to load amenities master data.';
        this.loadingAmenities = false;
      }
    });
  }
}
