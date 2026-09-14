import { Component, OnInit } from '@angular/core';
import { PlayerService } from '../../../services/player';
import { Auth } from '../../../services/auth';
import { PlayerResponseDTO } from '../../../models/player.model';

@Component({
  selector: 'app-player-profile',
  standalone: false,
  templateUrl: './player-profile.html',
  styleUrl: './player-profile.css'
})
export class PlayerProfile implements OnInit {
  player: PlayerResponseDTO | null = null;
  loading: boolean = true;
  errorMessage: string = '';

  constructor(
    private playerService: PlayerService,
    private authService: Auth
  ) {}

  ngOnInit(): void {
    this.loadProfile();
  }

  loadProfile(): void {
    this.loading = true;
    this.errorMessage = '';
    const currentUser = this.authService.currentUserValue;

    if (!currentUser || !currentUser.userId) {
      this.errorMessage = 'You must be logged in as a Player to view your profile.';
      this.loading = false;
      return;
    }

    this.playerService.getPlayerByUserId(currentUser.userId).subscribe({
      next: (profile) => {
        this.player = profile;
        this.loading = false;
      },
      error: (err) => {
        console.error('Failed to load player profile', err);
        this.errorMessage = 'Player profile is currently unavailable or has not been registered.';
        this.loading = false;
      }
    });
  }
}
