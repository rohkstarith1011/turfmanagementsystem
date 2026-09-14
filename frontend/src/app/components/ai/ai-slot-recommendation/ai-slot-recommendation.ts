import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { SlotRecommendationRequestDTO, RecommendedSlotDTO } from '../../../models/ai.model';
import { AiService } from '../../../services/ai';
import { Facility } from '../../../services/facility';
import { FacilityResponseDTO } from '../../../models/facility.model';
import { extractErrorMessage } from '../../../models/error.model';

@Component({
  selector: 'app-ai-slot-recommendation',
  templateUrl: './ai-slot-recommendation.html',
  styleUrls: ['./ai-slot-recommendation.css'],
  standalone: false
})
export class AiSlotRecommendation implements OnInit {

  facilityId: string = '';
  facility: FacilityResponseDTO | null = null;
  
  request: SlotRecommendationRequestDTO = {
    facilityId: '',
    targetDate: '',
    preferredTimeOfDay: 'Morning',
    durationHours: 1
  };

  recommendations: RecommendedSlotDTO[] = [];
  isLoading = false;
  hasSearched = false;
  error = '';
  isFallback = false;
  fallbackReason = '';
  bookingInProgress = false;
  bookingSuccess = '';
  bookingError = '';

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private aiService: AiService,
    private facilityService: Facility
  ) { }

  ngOnInit(): void {
    const today = new Date();
    this.request.targetDate = today.toISOString().split('T')[0];

    this.route.queryParams.subscribe(params => {
      if (params['facilityId']) {
        this.facilityId = params['facilityId'];
        this.request.facilityId = this.facilityId;
        this.loadFacility();
      } else {
        this.error = 'No facility ID provided.';
      }
    });
  }

  loadFacility() {
    this.facilityService.getFacilityById(this.facilityId).subscribe({
      next: (res) => {
        this.facility = res;
      },
      error: (err) => {
        this.error = 'Failed to load facility details: ' + extractErrorMessage(err);
      }
    });
  }

  getRecommendations(): void {
    if (!this.request.facilityId) return;

    this.isLoading = true;
    this.hasSearched = true;
    this.error = '';
    this.bookingSuccess = '';
    this.bookingError = '';
    this.isFallback = false;
    this.fallbackReason = '';
    
    this.aiService.recommendSlots(this.request).subscribe({
      next: (res) => {
        this.recommendations = res.recommendations || [];
        this.isFallback = !!res.isFallback;
        this.fallbackReason = res.fallbackReason || '';
        this.isLoading = false;
      },
      error: (err) => {
        this.error = 'Failed to get AI slot recommendations: ' + extractErrorMessage(err);
        this.isLoading = false;
      }
    });
  }

  bookSlot(slotId: string) {
    if (!this.facilityId) {
      this.bookingError = 'Facility ID is missing.';
      return;
    }

    // Direct user to authoritative facility booking view with selected slot
    this.router.navigate(['/player/facilities', this.facilityId], {
      queryParams: { slotId: slotId, date: this.request.targetDate }
    });
  }
}
