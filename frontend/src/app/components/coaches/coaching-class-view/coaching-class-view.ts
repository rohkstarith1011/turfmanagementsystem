import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Coach } from '../../../services/coach/coach';
import { PlayerService } from '../../../services/player';
import { Auth } from '../../../services/auth';
import {
  CoachingClassResponseDTO,
  CoachResponseDTO,
  CoachingClassRegistrationResponseDTO
} from '../../../models/coach.model';
import { PlayerResponseDTO } from '../../../models/player.model';
import { extractErrorMessage } from '../../../models/error.model';

@Component({
  selector: 'app-coaching-class-view',
  standalone: false,
  templateUrl: './coaching-class-view.html',
  styleUrl: './coaching-class-view.css',
})
export class CoachingClassView implements OnInit {
  classId: string = '';
  coachingClass: CoachingClassResponseDTO | null = null;
  coach: CoachResponseDTO | null = null;
  registrations: CoachingClassRegistrationResponseDTO[] = [];
  currentPlayer: PlayerResponseDTO | null = null;

  loading = true;
  registering = false;
  errorMessage = '';
  successMessage = '';
  registrationResult: CoachingClassRegistrationResponseDTO | null = null;

  constructor(
    private route: ActivatedRoute,
    private coachService: Coach,
    private playerService: PlayerService,
    private authService: Auth
  ) {}

  ngOnInit(): void {
    this.classId = this.route.snapshot.paramMap.get('id') || '';
    if (this.classId) {
      this.loadClassAndPlayer();
    } else {
      this.errorMessage = 'Invalid coaching class identifier.';
      this.loading = false;
    }
  }

  loadClassAndPlayer(): void {
    const user = this.authService.currentUserValue;
    if (user && user.userId) {
      this.playerService.getPlayerByUserId(user.userId).subscribe({
        next: (p) => {
          this.currentPlayer = p;
        }
      });
    }

    this.loading = true;
    this.errorMessage = '';

    this.coachService.getCoachingClassById(this.classId).subscribe({
      next: (cls) => {
        this.coachingClass = cls;
        if (cls.coachId) {
          this.coachService.getCoachById(cls.coachId).subscribe({
            next: (coachData) => {
              this.coach = coachData;
            }
          });
        }
        this.loadRegistrations();
      },
      error: (err) => {
        this.errorMessage = extractErrorMessage(err);
        this.loading = false;
      }
    });
  }

  loadRegistrations(): void {
    this.coachService.getRegistrationsByCoachingClass(this.classId).subscribe({
      next: (regs) => {
        this.registrations = (regs || []).filter(r => r.status === 'ACTIVE');
        this.loading = false;
      },
      error: () => {
        this.registrations = [];
        this.loading = false;
      }
    });
  }

  get enrolledCount(): number {
    return this.registrations.length;
  }

  get isFull(): boolean {
    if (!this.coachingClass) return false;
    return this.enrolledCount >= this.coachingClass.registrationLimit;
  }

  get isAlreadyRegistered(): boolean {
    if (!this.currentPlayer) return false;
    return this.registrations.some(r => r.playerId === this.currentPlayer?.playerId);
  }

  // P6-37 & P6-38: Coaching registration action & capacity failure handling
  register(): void {
    if (!this.coachingClass || !this.currentPlayer || !this.currentPlayer.playerId) {
      this.errorMessage = 'You must be logged in as an active Player to register for this class.';
      return;
    }

    if (this.isFull) {
      this.errorMessage = 'Coaching class registration limit is full.';
      return;
    }

    this.registering = true;
    this.errorMessage = '';
    this.successMessage = '';
    this.registrationResult = null;

    const payload = {
      coachingClassId: this.coachingClass.coachingClassId,
      playerId: this.currentPlayer.playerId
    };

    this.coachService.createRegistration(payload).subscribe({
      next: (res) => {
        this.registrationResult = res;
        this.registering = false;
        this.successMessage = 'Successfully registered for ' + this.coachingClass?.name + '!';
        this.loadRegistrations();
      },
      error: (err) => {
        this.registering = false;
        this.errorMessage = extractErrorMessage(err);
        this.loadRegistrations();
      }
    });
  }
}
