import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Review } from '../../../services/review/review';
import { Booking } from '../../../services/booking';
import { Slot } from '../../../services/slot';
import { PlayingAreaService } from '../../../services/playing-area';
import { PlayerService } from '../../../services/player';
import { Auth } from '../../../services/auth';
import { BookingResponseDTO } from '../../../models/booking.model';
import { PlayerResponseDTO } from '../../../models/player.model';
import { ReviewResponseDTO } from '../../../models/review.model';
import { extractErrorMessage } from '../../../models/error.model';

@Component({
  selector: 'app-review-submit',
  standalone: false,
  templateUrl: './review-submit.html',
  styleUrl: './review-submit.css',
})
export class ReviewSubmit implements OnInit {
  bookingId = '';
  booking: BookingResponseDTO | null = null;
  facilityId = '';
  facilityName = '';
  currentPlayer: PlayerResponseDTO | null = null;

  rating = 5;
  comment = '';

  loading = true;
  submitting = false;
  errorMessage = '';
  successMessage = '';
  submittedReview: ReviewResponseDTO | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private reviewService: Review,
    private bookingService: Booking,
    private slotService: Slot,
    private playingAreaService: PlayingAreaService,
    private playerService: PlayerService,
    private authService: Auth
  ) {}

  ngOnInit(): void {
    this.bookingId = this.route.snapshot.paramMap.get('bookingId') || '';
    if (this.bookingId) {
      this.initData();
    } else {
      this.errorMessage = 'No booking identifier provided.';
      this.loading = false;
    }
  }

  initData(): void {
    const user = this.authService.currentUserValue;
    if (!user || !user.userId) {
      this.errorMessage = 'You must be logged in to review a booking.';
      this.loading = false;
      return;
    }

    this.loading = true;
    this.playerService.getPlayerByUserId(user.userId).subscribe({
      next: (player) => {
        this.currentPlayer = player;
        this.loadBookingContext();
      },
      error: () => {
        this.errorMessage = 'Failed to verify player identity.';
        this.loading = false;
      }
    });
  }

  loadBookingContext(): void {
    this.bookingService.getBookingById(this.bookingId).subscribe({
      next: (b) => {
        this.booking = b;
        // Resolve facility through slot -> playing area
        this.slotService.getSlotById(b.slotId).subscribe({
          next: (slot) => {
            this.playingAreaService.getPlayingAreaById(slot.playingAreaId).subscribe({
              next: (pa) => {
                this.facilityId = pa.facilityId;
                this.facilityName = pa.name;
                this.loading = false;
              },
              error: () => {
                this.loading = false;
              }
            });
          },
          error: () => {
            this.loading = false;
          }
        });
      },
      error: (err) => {
        this.errorMessage = extractErrorMessage(err);
        this.loading = false;
      }
    });
  }

  get isCompleted(): boolean {
    return !!this.booking && this.booking.status === 'COMPLETED';
  }

  setRating(r: number): void {
    if (!this.submitting && !this.submittedReview) {
      this.rating = r;
    }
  }

  // P6-39: Submit review through real API with validation
  onSubmit(): void {
    if (!this.booking || !this.currentPlayer) return;

    if (!this.isCompleted) {
      this.errorMessage = 'Review can only be submitted for a completed booking.';
      return;
    }

    if (!this.facilityId) {
      this.errorMessage = 'Unable to resolve associated facility.';
      return;
    }

    if (!this.rating || this.rating < 1 || this.rating > 5) {
      this.errorMessage = 'Rating must be between 1 and 5 stars.';
      return;
    }

    this.submitting = true;
    this.errorMessage = '';
    this.successMessage = '';

    const payload = {
      playerId: this.currentPlayer.playerId,
      facilityId: this.facilityId,
      bookingId: this.booking.bookingId,
      rating: this.rating,
      comment: this.comment.trim()
    };

    this.reviewService.createReview(payload).subscribe({
      next: (res) => {
        this.submitting = false;
        this.submittedReview = res;
        this.successMessage = 'Thank you! Your review and rating have been recorded authoritatively.';
      },
      error: (err) => {
        this.submitting = false;
        this.errorMessage = extractErrorMessage(err);
      }
    });
  }
}
