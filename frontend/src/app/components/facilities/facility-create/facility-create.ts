import { Component, OnInit } from '@angular/core';
import { Router, ActivatedRoute } from '@angular/router';
import { Facility } from '../../../services/facility';
import { TurfOwnerService } from '../../../services/turf-owner';
import { Auth } from '../../../services/auth';
import { FacilityRequestDTO } from '../../../models/facility.model';
import { extractErrorMessage } from '../../../models/error.model';

@Component({
  selector: 'app-facility-create',
  templateUrl: './facility-create.html',
  styleUrls: ['./facility-create.css'],
  standalone: false
})
export class FacilityCreate implements OnInit {
  model: FacilityRequestDTO = {
    ownerId: '',
    managerId: '',
    name: '',
    location: '',
    address: '',
    locality: '',
    city: '',
    state: '',
    capacity: null as any,
    basePrice: null as any,
    rules: '',
    openingTime: '',
    closingTime: ''
  };
  
  isEditMode = false;
  facilityId = '';
  loading = false;
  error = '';

  constructor(
    private facilityService: Facility,
    private turfOwnerService: TurfOwnerService,
    private authService: Auth,
    private router: Router,
    private route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.isEditMode = true;
      this.facilityId = id;
      this.loading = true;
      this.facilityService.getFacilityById(id).subscribe({
        next: (facility) => {
          this.model = {
            ownerId: facility.ownerId || '',
            managerId: facility.managerId || '',
            name: facility.name || '',
            location: facility.location || '',
            address: facility.address || '',
            locality: facility.locality || '',
            city: facility.city || '',
            state: facility.state || '',
            capacity: facility.capacity,
            basePrice: facility.basePrice,
            rules: facility.rules || '',
            openingTime: facility.openingTime ? facility.openingTime.substring(0, 5) : '',
            closingTime: facility.closingTime ? facility.closingTime.substring(0, 5) : ''
          };
          this.loading = false;
        },
        error: (err) => {
          this.error = extractErrorMessage(err);
          this.loading = false;
        }
      });
    } else {
      const user = this.authService.currentUserValue;
      if (user && user.userId) {
        this.turfOwnerService.getOwnerByUserId(user.userId).subscribe({
          next: (owner) => {
            this.model.ownerId = owner.turfOwnerId;
          },
          error: (err) => {
            console.error('Failed to resolve turf owner ID', err);
          }
        });
      }
    }
  }

  onSubmit(): void {
    this.loading = true;
    this.error = '';

    // Append seconds to time strings as backend expects HH:mm:ss for LocalTime
    const submitModel = { ...this.model };
    if (submitModel.openingTime && submitModel.openingTime.length === 5) submitModel.openingTime += ':00';
    if (submitModel.closingTime && submitModel.closingTime.length === 5) submitModel.closingTime += ':00';

    if (this.isEditMode) {
      this.facilityService.updateFacility(this.facilityId, submitModel).subscribe({
        next: () => {
          this.router.navigate(['/facilities']);
        },
        error: (err) => {
          this.error = extractErrorMessage(err);
          this.loading = false;
        }
      });
    } else {
      this.facilityService.createFacility(submitModel).subscribe({
        next: (response) => {
          // Redirect to image upload page for this new facility
          this.router.navigate(['/facilities', response.facilityId, 'images']);
        },
        error: (err) => {
          this.error = extractErrorMessage(err);
          this.loading = false;
        }
      });
    }
  }
}
