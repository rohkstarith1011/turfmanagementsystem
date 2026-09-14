import { Component, OnInit } from '@angular/core';
import { TurfRecommendationRequestDTO, RecommendedTurfDTO } from '../../../models/ai.model';
import { AiService } from '../../../services/ai';
import { extractErrorMessage } from '../../../models/error.model';

@Component({
  selector: 'app-ai-turf-recommendation',
  templateUrl: './ai-turf-recommendation.html',
  styleUrls: ['./ai-turf-recommendation.css'],
  standalone: false
})
export class AiTurfRecommendation implements OnInit {

  request: TurfRecommendationRequestDTO = {
    city: '',
    maxBudget: 150,
    groupSize: 10,
    preferredDate: '',
    preferredTime: 'Evening'
  };

  recommendations: RecommendedTurfDTO[] = [];
  isLoading = false;
  hasSearched = false;
  error = '';
  isFallback = false;
  fallbackReason = '';

  constructor(private aiService: AiService) { }

  ngOnInit(): void {
    const today = new Date();
    this.request.preferredDate = today.toISOString().split('T')[0];
  }

  getRecommendations(): void {
    if (!this.request.city || !this.request.city.trim()) {
      this.error = 'City is required for turf recommendations.';
      return;
    }

    this.isLoading = true;
    this.hasSearched = true;
    this.error = '';
    this.isFallback = false;
    this.fallbackReason = '';
    
    this.aiService.recommendTurfs(this.request).subscribe({
      next: (res) => {
        this.recommendations = res.recommendations || [];
        this.isFallback = !!res.isFallback;
        this.fallbackReason = res.fallbackReason || '';
        this.isLoading = false;
      },
      error: (err) => {
        this.error = 'Failed to get AI recommendations: ' + extractErrorMessage(err);
        this.isLoading = false;
      }
    });
  }
}
