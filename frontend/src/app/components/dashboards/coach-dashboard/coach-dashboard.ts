import { Component, OnInit } from '@angular/core';
import { Coach } from '../../../services/coach/coach';
import { Auth } from '../../../services/auth';
import { CoachResponseDTO, CoachingClassResponseDTO } from '../../../models/coach.model';

@Component({
  selector: 'app-coach-dashboard',
  standalone: false,
  templateUrl: './coach-dashboard.html',
  styleUrl: './coach-dashboard.css'
})
export class CoachDashboard implements OnInit {
  coach: CoachResponseDTO | null = null;
  coachingClasses: CoachingClassResponseDTO[] = [];
  loading = true;
  errorMessage = '';

  constructor(
    private coachService: Coach,
    private authService: Auth
  ) {}

  ngOnInit(): void {
    this.loadCoachData();
  }

  loadCoachData(): void {
    const user = this.authService.currentUserValue;
    if (!user || !user.userId) {
      this.errorMessage = 'You must be logged in as a Coach.';
      this.loading = false;
      return;
    }

    this.coachService.getCoachByUserId(user.userId).subscribe({
      next: (foundCoach) => {
        this.coach = foundCoach;
        if (foundCoach && foundCoach.coachId) {
          this.loadCoachClasses(foundCoach.coachId);
        } else {
          this.loading = false;
        }
      },
      error: (err) => {
        console.error('Failed to load coach profile', err);
        this.coach = null;
        this.coachingClasses = [];
        this.errorMessage = 'Coach profile not found for this user account. Please contact administrator.';
        this.loading = false;
      }
    });
  }

  loadCoachClasses(coachId: string): void {
    this.coachService.getCoachingClassesByCoach(coachId).subscribe({
      next: (classes) => {
        this.coachingClasses = classes;
        this.loading = false;
      },
      error: (err) => {
        console.error('Failed to load coach classes', err);
        this.errorMessage = 'Failed to load coaching classes.';
        this.loading = false;
      }
    });
  }
}
