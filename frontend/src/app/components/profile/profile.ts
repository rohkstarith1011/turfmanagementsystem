import { Component, OnInit } from '@angular/core';
import { Auth } from '../../services/auth';
import { TurfOwnerService } from '../../services/turf-owner';
import { TurfManagerService } from '../../services/turf-manager';
import { PlayerService } from '../../services/player';
import { Coach } from '../../services/coach/coach';
import { AdminService } from '../../services/admin';
import { TurfOwnerResponseDTO } from '../../models/owner.model';
import { TurfManagerResponseDTO } from '../../models/manager.model';
import { PlayerResponseDTO } from '../../models/player.model';
import { CoachResponseDTO } from '../../models/coach.model';
import { AdminResponseDTO } from '../../models/admin.model';

export type UserRoleType = 'OWNER' | 'MANAGER' | 'PLAYER' | 'COACH' | 'ADMIN';

@Component({
  selector: 'app-profile',
  standalone: false,
  templateUrl: './profile.html',
  styleUrl: './profile.css'
})
export class Profile implements OnInit {
  loading: boolean = true;
  errorMessage: string = '';
  role: UserRoleType = 'PLAYER';
  roleTitle: string = 'Profile';
  idLabel: string = 'ID';
  profileId: string = '';
  userName: string = '';
  userEmail: string = '';
  userPhone: string = '';
  status: string = 'ACTIVE';
  userId: string = '';

  // Role-specific payloads
  ownerData: TurfOwnerResponseDTO | null = null;
  managerData: TurfManagerResponseDTO | null = null;
  playerData: PlayerResponseDTO | null = null;
  coachData: CoachResponseDTO | null = null;
  adminData: AdminResponseDTO | null = null;

  constructor(
    private authService: Auth,
    private turfOwnerService: TurfOwnerService,
    private turfManagerService: TurfManagerService,
    private playerService: PlayerService,
    private coachService: Coach,
    private adminService: AdminService
  ) {}

  ngOnInit(): void {
    this.loadRoleProfile();
  }

  getPrimaryRole(): UserRoleType {
    const user = this.authService.currentUserValue;
    const roles = user?.roles || [];
    if (roles.includes('ROLE_ADMIN') || roles.includes('ADMIN')) return 'ADMIN';
    if (roles.includes('ROLE_OWNER') || roles.includes('OWNER')) return 'OWNER';
    if (roles.includes('ROLE_MANAGER') || roles.includes('MANAGER')) return 'MANAGER';
    if (roles.includes('ROLE_COACH') || roles.includes('COACH')) return 'COACH';
    return 'PLAYER';
  }

  loadRoleProfile(): void {
    this.loading = true;
    this.errorMessage = '';
    const currentUser = this.authService.currentUserValue;

    if (!currentUser || !currentUser.userId) {
      this.errorMessage = 'You must be logged in to view your profile.';
      this.loading = false;
      return;
    }

    this.userId = currentUser.userId;
    this.userName = currentUser.name || '';
    this.userEmail = currentUser.email || '';
    this.role = this.getPrimaryRole();

    switch (this.role) {
      case 'OWNER':
        this.roleTitle = 'Turf Owner Profile';
        this.idLabel = 'Turf Owner ID';
        this.turfOwnerService.getOwnerByUserId(this.userId).subscribe({
          next: (data) => {
            this.ownerData = data;
            this.profileId = data.turfOwnerId;
            this.userName = data.name || this.userName;
            this.userEmail = data.email || this.userEmail;
            this.userPhone = data.phone || '';
            this.status = data.status || 'ACTIVE';
            this.loading = false;
          },
          error: (err) => {
            console.error('Failed to load turf owner profile', err);
            this.errorMessage = 'Turf Owner profile details could not be loaded.';
            this.loading = false;
          }
        });
        break;

      case 'MANAGER':
        this.roleTitle = 'Turf Manager Profile';
        this.idLabel = 'Turf Manager ID';
        this.turfManagerService.getManagerByUserId(this.userId).subscribe({
          next: (data) => {
            this.managerData = data;
            this.profileId = data.turfManagerId;
            this.userName = data.name || this.userName;
            this.userEmail = data.email || this.userEmail;
            this.userPhone = data.phone || '';
            this.status = data.status || 'ACTIVE';
            this.loading = false;
          },
          error: (err) => {
            console.error('Failed to load turf manager profile', err);
            this.errorMessage = 'Turf Manager profile details could not be loaded.';
            this.loading = false;
          }
        });
        break;

      case 'ADMIN':
        this.roleTitle = 'Administrator Profile';
        this.idLabel = 'Admin ID';
        this.adminService.getAdminByUserId(this.userId).subscribe({
          next: (data) => {
            this.adminData = data;
            this.profileId = data.adminId;
            this.userName = data.name || this.userName;
            this.userEmail = data.email || this.userEmail;
            this.userPhone = data.phone || '';
            this.status = data.status || 'ACTIVE';
            this.loading = false;
          },
          error: (err) => {
            console.error('Failed to load admin profile', err);
            this.errorMessage = 'Administrator profile details could not be loaded.';
            this.loading = false;
          }
        });
        break;

      case 'COACH':
        this.roleTitle = 'Coach Profile';
        this.idLabel = 'Coach ID';
        this.coachService.getCoachByUserId(this.userId).subscribe({
          next: (data) => {
            this.coachData = data;
            this.profileId = data.coachId;
            this.userName = data.name || this.userName;
            this.userEmail = data.email || this.userEmail;
            this.userPhone = data.phone || '';
            this.status = data.status || 'ACTIVE';
            this.loading = false;
          },
          error: (err) => {
            console.error('Failed to load coach profile', err);
            this.errorMessage = 'Coach profile details could not be loaded.';
            this.loading = false;
          }
        });
        break;

      case 'PLAYER':
      default:
        this.roleTitle = 'Player Profile';
        this.idLabel = 'Player ID';
        this.playerService.getPlayerByUserId(this.userId).subscribe({
          next: (data) => {
            this.playerData = data;
            this.profileId = data.playerId;
            this.userName = data.name || this.userName;
            this.userEmail = data.email || this.userEmail;
            this.userPhone = data.phone || '';
            this.status = data.status || 'ACTIVE';
            this.loading = false;
          },
          error: (err) => {
            console.error('Failed to load player profile', err);
            this.errorMessage = 'Player profile details could not be loaded.';
            this.loading = false;
          }
        });
        break;
    }
  }
}
