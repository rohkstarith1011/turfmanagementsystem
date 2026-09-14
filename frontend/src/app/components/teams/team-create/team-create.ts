import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Team } from '../../../services/team/team';
import { MasterDataService } from '../../../services/master-data';
import { PlayerService } from '../../../services/player';
import { Auth } from '../../../services/auth';
import { SportResponseDTO } from '../../../models/master-data.model';
import { PlayerResponseDTO } from '../../../models/player.model';
import { extractErrorMessage } from '../../../models/error.model';

@Component({
  selector: 'app-team-create',
  standalone: false,
  templateUrl: './team-create.html',
  styleUrl: './team-create.css',
})
export class TeamCreate implements OnInit {
  sports: SportResponseDTO[] = [];
  currentPlayer: PlayerResponseDTO | null = null;
  loading = false;
  submitting = false;
  errorMessage = '';

  // Form fields
  teamName = '';
  selectedSportId = '';
  description = '';

  constructor(
    private teamService: Team,
    private masterDataService: MasterDataService,
    private playerService: PlayerService,
    private authService: Auth,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.loadPrerequisites();
  }

  loadPrerequisites(): void {
    const user = this.authService.currentUserValue;
    if (!user || !user.userId) {
      this.errorMessage = 'You must be logged in as a Player to create a team.';
      return;
    }

    this.loading = true;
    this.playerService.getPlayerByUserId(user.userId).subscribe({
      next: (player) => {
        this.currentPlayer = player;
        this.masterDataService.getAllSports().subscribe({
          next: (sports) => {
            this.sports = (sports || []).filter(s => s.status === 'ACTIVE');
            if (this.sports.length > 0) {
              this.selectedSportId = this.sports[0].sportId;
            }
            this.loading = false;
          },
          error: (err) => {
            this.errorMessage = 'Failed to load sports list.';
            this.loading = false;
          }
        });
      },
      error: (err) => {
        this.errorMessage = 'Unable to resolve authentic player identity.';
        this.loading = false;
      }
    });
  }

  onSubmit(): void {
    if (!this.teamName.trim() || this.teamName.trim().length < 2) {
      this.errorMessage = 'Team name must be at least 2 characters long.';
      return;
    }
    if (!this.selectedSportId) {
      this.errorMessage = 'Please select a sport for your team.';
      return;
    }
    if (!this.currentPlayer || !this.currentPlayer.playerId) {
      this.errorMessage = 'Player profile is required to create a team.';
      return;
    }

    this.submitting = true;
    this.errorMessage = '';

    const payload = {
      name: this.teamName.trim(),
      sportId: this.selectedSportId,
      description: this.description.trim(),
      createdBy: this.currentPlayer.playerId
    };

    this.teamService.createTeam(payload).subscribe({
      next: (team) => {
        this.submitting = false;
        this.router.navigate(['/teams'], {
          queryParams: { created: team.teamId }
        });
      },
      error: (err) => {
        this.errorMessage = extractErrorMessage(err);
        this.submitting = false;
      }
    });
  }
}
