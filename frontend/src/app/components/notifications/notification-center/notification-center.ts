import { Component, OnInit } from '@angular/core';
import { Auth } from '../../../services/auth';
import { NotificationService } from '../../../services/notification';
import { NotificationResponseDTO } from '../../../models/notification.model';

@Component({
  selector: 'app-notification-center',
  standalone: false,
  templateUrl: './notification-center.html',
  styleUrl: './notification-center.css'
})
export class NotificationCenter implements OnInit {
  notifications: NotificationResponseDTO[] = [];
  loading = true;
  errorMessage = '';
  filter: 'ALL' | 'UNREAD' = 'ALL';
  actionMessage = '';
  userId = '';

  constructor(
    private authService: Auth,
    private notificationService: NotificationService
  ) {}

  ngOnInit(): void {
    const user = this.authService.currentUserValue;
    if (!user?.userId) {
      this.errorMessage = 'Please sign in to view your notifications.';
      this.loading = false;
      return;
    }
    this.userId = user.userId;
    this.loadNotifications();
  }

  get filteredNotifications(): NotificationResponseDTO[] {
    return this.filter === 'UNREAD'
      ? this.notifications.filter(notification => !notification.isRead)
      : this.notifications;
  }

  get unreadCount(): number {
    return this.notifications.filter(notification => !notification.isRead).length;
  }

  loadNotifications(): void {
    this.loading = true;
    this.errorMessage = '';
    this.notificationService.getNotificationsByUser(this.userId).subscribe({
      next: (notifications) => {
        this.notifications = (notifications || []).sort((a, b) =>
          (b.createdAt || '').localeCompare(a.createdAt || '')
        );
        this.loading = false;
      },
      error: () => {
        this.errorMessage = 'Failed to load notifications. Please try again.';
        this.loading = false;
      }
    });
  }

  setFilter(filter: 'ALL' | 'UNREAD'): void {
    this.filter = filter;
  }

  markRead(notification: NotificationResponseDTO): void {
    if (notification.isRead) {
      return;
    }
    this.notificationService.markNotificationAsRead(notification.notificationId).subscribe({
      next: () => {
        notification.isRead = true;
      },
      error: () => {
        this.actionMessage = 'Unable to mark this notification as read.';
      }
    });
  }

  markUnread(notification: NotificationResponseDTO): void {
    if (!notification.isRead) {
      return;
    }
    this.notificationService.markNotificationAsUnread(notification.notificationId).subscribe({
      next: () => {
        notification.isRead = false;
      },
      error: () => {
        this.actionMessage = 'Unable to mark this notification as unread.';
      }
    });
  }

  markAllRead(): void {
    if (this.unreadCount === 0) {
      return;
    }
    this.notificationService.markAllNotificationsAsRead(this.userId).subscribe({
      next: () => {
        this.notifications.forEach(notification => (notification.isRead = true));
        this.actionMessage = 'All notifications marked as read.';
      },
      error: () => {
        this.actionMessage = 'Unable to mark all notifications as read.';
      }
    });
  }

  getIconClass(type: string): string {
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

  getTypeLabel(type: string): string {
    return (type || 'GENERAL').replace(/_/g, ' ');
  }
}
