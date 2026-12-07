import { Component, HostListener, OnDestroy, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Auth } from '../../services/auth';
import { AuthResponseDTO } from '../../models/auth.model';
import { NotificationService } from '../../services/notification';
import { NotificationResponseDTO } from '../../models/notification.model';

@Component({
  selector: 'app-header',
  templateUrl: './header.html',
  styleUrls: ['./header.css'],
  standalone: false
})
export class Header implements OnInit, OnDestroy {
  currentUser: AuthResponseDTO | null = null;
  isMenuCollapsed = true;

  notifications: NotificationResponseDTO[] = [];
  unreadCount = 0;
  notificationsLoading = false;
  showNotificationMenu = false;

  private notificationPoll: ReturnType<typeof setInterval> | null = null;
  private loadedUserId = '';

  constructor(
    private authService: Auth,
    private router: Router,
    private notificationService: NotificationService
  ) {}

  ngOnInit(): void {
    this.authService.currentUser$.subscribe(user => {
      this.currentUser = user;

      if (user?.userId) {
        if (this.loadedUserId !== user.userId) {
          this.loadedUserId = user.userId;
          this.loadNotifications();
          this.startPolling();
        }
      } else {
        this.loadedUserId = '';
        this.stopPolling();
        this.notifications = [];
        this.unreadCount = 0;
        this.showNotificationMenu = false;
      }
    });
  }

  ngOnDestroy(): void {
    this.stopPolling();
  }

  toggleMenu(): void {
    this.isMenuCollapsed = !this.isMenuCollapsed;
  }

  closeMenu(): void {
    this.isMenuCollapsed = true;
    this.showNotificationMenu = false;
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement | null;
    if (this.showNotificationMenu && !target?.closest('.notification-bell-container')) {
      this.showNotificationMenu = false;
    }
  }

  hasRole(role: string): boolean {
    return this.authService.hasRole(role);
  }

  getPrimaryRoleLabel(): string {
    if (!this.currentUser || !this.currentUser.roles || this.currentUser.roles.length === 0) {
      return '';
    }
    const roles = this.currentUser.roles;
    if (roles.includes('ROLE_ADMIN') || roles.includes('ADMIN')) return 'Admin';
    if (roles.includes('ROLE_OWNER') || roles.includes('OWNER')) return 'Turf Owner';
    if (roles.includes('ROLE_MANAGER') || roles.includes('MANAGER')) return 'Turf Manager';
    if (roles.includes('ROLE_COACH') || roles.includes('COACH')) return 'Coach';
    return 'Player';
  }

  get recentNotifications(): NotificationResponseDTO[] {
    return this.notifications.slice(0, 6);
  }

  toggleNotificationMenu(): void {
    this.showNotificationMenu = !this.showNotificationMenu;
    if (this.showNotificationMenu) {
      this.loadNotifications();
    }
  }

  loadNotifications(): void {
    const userId = this.currentUser?.userId;
    if (!userId) {
      return;
    }

    this.notificationsLoading = true;
    this.notificationService.getNotificationsByUser(userId).subscribe({
      next: (notifications) => {
        this.notifications = (notifications || []).sort((a, b) =>
          (b.createdAt || '').localeCompare(a.createdAt || '')
        );
        this.unreadCount = this.notifications.filter(notification => !notification.isRead).length;
        this.notificationsLoading = false;
      },
      error: () => {
        this.notificationsLoading = false;
      }
    });
  }

  openNotification(notification: NotificationResponseDTO): void {
    this.markNotificationRead(notification);
    this.showNotificationMenu = false;
    this.router.navigate(['/notifications']);
  }

  markNotificationRead(notification: NotificationResponseDTO): void {
    if (notification.isRead) {
      return;
    }
    this.notificationService.markNotificationAsRead(notification.notificationId).subscribe({
      next: () => {
        notification.isRead = true;
        this.unreadCount = Math.max(0, this.unreadCount - 1);
      },
      error: () => {}
    });
  }

  markAllNotificationsRead(): void {
    const userId = this.currentUser?.userId;
    if (!userId || this.unreadCount === 0) {
      return;
    }
    this.notificationService.markAllNotificationsAsRead(userId).subscribe({
      next: () => {
        this.notifications.forEach(notification => (notification.isRead = true));
        this.unreadCount = 0;
      },
      error: () => {}
    });
  }

  openNotificationCenter(): void {
    this.showNotificationMenu = false;
    this.closeMenu();
    this.router.navigate(['/notifications']);
  }

  getNotificationIcon(type: string): string {
    switch ((type || '').toUpperCase()) {
      case 'BOOKING_CONFIRMED':
      case 'BOOKING_COMPLETED':
        return 'bi-check-circle text-success';
      case 'BOOKING_HOLD_EXPIRED':
      case 'BOOKING_CANCELLED':
        return 'bi-clock-history text-danger';
      case 'BOOKING_NOSHOW':
        return 'bi-person-x text-warning';
      case 'PAYMENT_SUCCESS':
        return 'bi-credit-card text-success';
      case 'PAYMENT_FAILED':
        return 'bi-credit-card text-danger';
      case 'REFUND_PROCESSED':
        return 'bi-arrow-counterclockwise text-info';
      default:
        return 'bi-bell text-primary';
    }
  }

  logout(): void {
    this.closeMenu();
    this.stopPolling();
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  private startPolling(): void {
    this.stopPolling();
    this.notificationPoll = setInterval(() => this.loadNotifications(), 30000);
  }

  private stopPolling(): void {
    if (this.notificationPoll) {
      clearInterval(this.notificationPoll);
      this.notificationPoll = null;
    }
  }
}
