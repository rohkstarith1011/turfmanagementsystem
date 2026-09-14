import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Team } from '../../../services/team/team';
import { MasterDataService } from '../../../services/master-data';
import { PlayerService } from '../../../services/player';
import { Auth } from '../../../services/auth';
import { TeamResponseDTO, TeamPlayerResponseDTO } from '../../../models/team.model';
import { SportResponseDTO } from '../../../models/master-data.model';
import { PlayerResponseDTO } from '../../../models/player.model';
import { extractErrorMessage } from '../../../models/error.model';

@Component({
  selector: 'app-team-list',
  standalone: false,
  templateUrl: './team-list.html',
  styleUrl: './team-list.css',
})
export class TeamList implements OnInit {
  activeTab: 'my-teams' | 'browse' = 'my-teams';

  myTeams: TeamResponseDTO[] = [];
  browseTeams: TeamResponseDTO[] = [];
  sports: SportResponseDTO[] = [];
  sportMap = new Map<string, string>();

  currentPlayer: PlayerResponseDTO | null = null;
  loading = false;
  loadingRoster = false;
  errorMessage = '';
  successMessage = '';

  // Search & Filter
  searchQuery = '';
  selectedSportFilter = 'ALL';

  // Team Roster Modal State
  selectedTeam: TeamResponseDTO | null = null;
  teamMembers: TeamPlayerResponseDTO[] = [];
  newMemberPlayerId = '';
  addingMember = false;
  memberActionError = '';
  memberActionSuccess = '';

  constructor(
    private teamService: Team,
    private masterDataService: MasterDataService,
    private playerService: PlayerService,
    private authService: Auth,
    private route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    this.route.queryParams.subscribe(params => {
      if (params['created']) {
        this.successMessage = 'Team created successfully! You are registered as Team Captain.';
      }
    });

    this.initData();
  }

  initData(): void {
    const user = this.authService.currentUserValue;
    if (!user || !user.userId) {
      this.errorMessage = 'You must be logged in as a Player to manage teams.';
      return;
    }

    this.loading = true;
    this.playerService.getPlayerByUserId(user.userId).subscribe({
      next: (player) => {
        this.currentPlayer = player;
        this.loadSportsAndTeams();
      },
      error: () => {
        this.errorMessage = 'Unable to resolve player identity.';
        this.loading = false;
      }
    });
  }

  loadSportsAndTeams(): void {
    this.masterDataService.getAllSports().subscribe({
      next: (sports) => {
        this.sports = sports || [];
        this.sportMap.clear();
        for (const s of this.sports) {
          this.sportMap.set(s.sportId, s.name);
        }
        this.loadMyTeams();
      },
      error: () => {
        this.loadMyTeams();
      }
    });
  }

  loadMyTeams(): void {
    if (!this.currentPlayer || !this.currentPlayer.playerId) return;

    this.loading = true;
    this.errorMessage = '';

    // Fetch teams created by player
    this.teamService.getTeamsByPlayer(this.currentPlayer.playerId).subscribe({
      next: (createdTeams) => {
        this.myTeams = createdTeams || [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Failed to load created teams', err);
        this.myTeams = [];
        this.loading = false;
      }
    });
  }

  switchTab(tab: 'my-teams' | 'browse'): void {
    this.activeTab = tab;
    if (tab === 'browse' && this.browseTeams.length === 0) {
      this.searchBrowseTeams();
    }
  }

  searchBrowseTeams(): void {
    this.loading = true;
    this.errorMessage = '';

    if (this.searchQuery.trim()) {
      this.teamService.getTeamsByName(this.searchQuery.trim()).subscribe({
        next: (teams) => {
          this.browseTeams = teams || [];
          this.loading = false;
        },
        error: (err) => {
          this.errorMessage = extractErrorMessage(err);
          this.loading = false;
        }
      });
    } else if (this.selectedSportFilter !== 'ALL') {
      this.teamService.getTeamsBySport(this.selectedSportFilter).subscribe({
        next: (teams) => {
          this.browseTeams = teams || [];
          this.loading = false;
        },
        error: (err) => {
          this.errorMessage = extractErrorMessage(err);
          this.loading = false;
        }
      });
    } else {
      // Default: browse by first sport if sports available
      if (this.sports.length > 0) {
        this.teamService.getTeamsBySport(this.sports[0].sportId).subscribe({
          next: (teams) => {
            this.browseTeams = teams || [];
            this.loading = false;
          },
          error: () => {
            this.browseTeams = [];
            this.loading = false;
          }
        });
      } else {
        this.browseTeams = [];
        this.loading = false;
      }
    }
  }

  getSportName(sportId: string): string {
    return this.sportMap.get(sportId) || sportId;
  }

  isCaptain(team: TeamResponseDTO): boolean {
    return !!this.currentPlayer && team.createdBy === this.currentPlayer.playerId;
  }

  // --- Team Roster Modal & Membership Integrity (P6-35) ---

  openRoster(team: TeamResponseDTO): void {
    this.selectedTeam = team;
    this.teamMembers = [];
    this.memberActionError = '';
    this.memberActionSuccess = '';
    this.newMemberPlayerId = '';
    this.loadingRoster = true;

    this.teamService.getTeamPlayers(team.teamId).subscribe({
      next: (members) => {
        this.teamMembers = members || [];
        this.loadingRoster = false;
      },
      error: (err) => {
        this.memberActionError = 'Failed to load team roster.';
        this.loadingRoster = false;
      }
    });
  }

  closeRoster(): void {
    this.selectedTeam = null;
    this.teamMembers = [];
    this.memberActionError = '';
    this.memberActionSuccess = '';
  }

  // P6-34 / P6-35: Captain adds member
  addMember(): void {
    if (!this.selectedTeam || !this.newMemberPlayerId.trim()) return;

    this.addingMember = true;
    this.memberActionError = '';
    this.memberActionSuccess = '';

    const payload = {
      teamId: this.selectedTeam.teamId,
      playerId: this.newMemberPlayerId.trim()
    };

    this.teamService.addPlayerToTeam(payload).subscribe({
      next: (response) => {
        this.addingMember = false;
        this.memberActionSuccess = `Player ${response.playerId} added to the team roster successfully!`;
        this.newMemberPlayerId = '';
        this.openRoster(this.selectedTeam!);
      },
      error: (err) => {
        this.addingMember = false;
        this.memberActionError = extractErrorMessage(err);
      }
    });
  }

  // P6-35: Remove member or leave team
  removeMember(teamPlayerId: string): void {
    if (!confirm('Are you sure you want to remove this member from the team?')) return;

    this.memberActionError = '';
    this.memberActionSuccess = '';

    this.teamService.removePlayerFromTeam(teamPlayerId).subscribe({
      next: () => {
        this.memberActionSuccess = 'Member removed successfully.';
        if (this.selectedTeam) {
          this.openRoster(this.selectedTeam);
        }
      },
      error: (err) => {
        this.memberActionError = extractErrorMessage(err);
      }
    });
  }
}
