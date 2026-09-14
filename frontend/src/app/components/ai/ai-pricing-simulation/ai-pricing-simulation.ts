import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { PricingSimulationRequestDTO, AiPricingSimulationResponseDTO, PricingApprovalRequestDTO } from '../../../models/ai.model';
import { AiService } from '../../../services/ai';
import { Facility } from '../../../services/facility';
import { FacilityResponseDTO } from '../../../models/facility.model';
import { extractErrorMessage } from '../../../models/error.model';

@Component({
  selector: 'app-ai-pricing-simulation',
  templateUrl: './ai-pricing-simulation.html',
  styleUrls: ['./ai-pricing-simulation.css'],
  standalone: false
})
export class AiPricingSimulation implements OnInit {

  facilityId: string = '';
  facility: FacilityResponseDTO | null = null;
  
  request: PricingSimulationRequestDTO = {
    facilityId: '',
    minimumPrice: 500,
    maximumPrice: 2000,
    targetDate: ''
  };

  simulationResult: AiPricingSimulationResponseDTO | null = null;
  approvalStatus: 'PENDING' | 'APPROVED' | 'REJECTED' = 'PENDING';
  isLoading = false;
  hasSearched = false;
  error = '';
  
  isApproving = false;
  approvalSuccess = '';
  approvalError = '';

  constructor(
    private route: ActivatedRoute,
    private aiService: AiService,
    private facilityService: Facility
  ) { }

  ngOnInit(): void {
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    this.request.targetDate = tomorrow.toISOString().split('T')[0];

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
        if (res.basePrice) {
          this.request.minimumPrice = Math.max(0, Math.floor(res.basePrice * 0.7));
          this.request.maximumPrice = Math.ceil(res.basePrice * 1.5);
        }
      },
      error: (err) => {
        this.error = 'Failed to load facility details: ' + extractErrorMessage(err);
      }
    });
  }

  simulatePricing(): void {
    if (!this.request.facilityId) return;

    this.isLoading = true;
    this.hasSearched = true;
    this.error = '';
    this.approvalSuccess = '';
    this.approvalError = '';
    this.simulationResult = null;
    this.approvalStatus = 'PENDING';

    const submitReq: PricingSimulationRequestDTO = {
      facilityId: this.request.facilityId,
      minimumPrice: Number(this.request.minimumPrice),
      maximumPrice: Number(this.request.maximumPrice),
      targetDate: this.request.targetDate || undefined,
      targetTime: this.request.targetTime ? (this.request.targetTime.length === 5 ? `${this.request.targetTime}:00` : this.request.targetTime) : undefined
    };
    
    this.aiService.simulatePricing(submitReq).subscribe({
      next: (res) => {
        this.simulationResult = res;
        this.isLoading = false;
      },
      error: (err) => {
        this.error = 'Failed to run AI pricing simulation: ' + extractErrorMessage(err);
        this.isLoading = false;
      }
    });
  }

  approvePrice() {
    if (!this.simulationResult || !this.simulationResult.recommendedPrice) return;

    this.isApproving = true;
    this.approvalError = '';
    this.approvalSuccess = '';

    const approvalReq: PricingApprovalRequestDTO = {
      facilityId: this.facilityId,
      approvedPrice: Number(this.simulationResult.recommendedPrice),
      minimumPrice: Number(this.request.minimumPrice),
      maximumPrice: Number(this.request.maximumPrice)
    };

    this.aiService.approvePricing(approvalReq).subscribe({
      next: (res) => {
        this.approvalSuccess = res || 'Pricing approved and updated successfully!';
        this.isApproving = false;
        this.approvalStatus = 'APPROVED';
        this.loadFacility(); // reload to get new base price
      },
      error: (err) => {
        this.approvalError = 'Failed to approve pricing: ' + extractErrorMessage(err);
        this.isApproving = false;
      }
    });
  }

  rejectPrice() {
    this.approvalStatus = 'REJECTED';
  }
}
