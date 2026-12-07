import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  NotificationRequestDTO,
  NotificationResponseDTO,
  NotificationRequestRequestDTO,
  NotificationRequestResponseDTO
} from '../models/notification.model';

@Injectable({
  providedIn: 'root'
})
export class NotificationService {
  private notificationsUrl = 'http://localhost:8080/api/notifications';
  private notificationRequestsUrl = 'http://localhost:8080/api/notification-requests';

  constructor(private http: HttpClient) {}

  // ============================================================
  // Direct Notifications
  // ============================================================

  createNotification(requestDTO: NotificationRequestDTO): Observable<NotificationResponseDTO> {
    return this.http.post<NotificationResponseDTO>(this.notificationsUrl, requestDTO);
  }

  getAllNotifications(): Observable<NotificationResponseDTO[]> {
    return this.http.get<NotificationResponseDTO[]>(this.notificationsUrl);
  }

  getNotificationsByUser(userId: string): Observable<NotificationResponseDTO[]> {
    return this.http.get<NotificationResponseDTO[]>(`${this.notificationsUrl}/user/${userId}`);
  }

  getUnreadNotificationsByUser(userId: string): Observable<NotificationResponseDTO[]> {
    return this.http.get<NotificationResponseDTO[]>(`${this.notificationsUrl}/user/${userId}/unread`);
  }

  getUnreadNotificationCount(userId: string): Observable<number> {
    return this.http.get<number>(`${this.notificationsUrl}/user/${userId}/unread/count`);
  }

  markAllNotificationsAsRead(userId: string): Observable<number> {
    return this.http.patch<number>(`${this.notificationsUrl}/user/${userId}/read-all`, {});
  }

  getNotificationById(notificationId: string): Observable<NotificationResponseDTO> {
    return this.http.get<NotificationResponseDTO>(`${this.notificationsUrl}/${notificationId}`);
  }

  markNotificationAsRead(notificationId: string): Observable<NotificationResponseDTO> {
    return this.http.patch<NotificationResponseDTO>(`${this.notificationsUrl}/${notificationId}/read`, {});
  }

  markNotificationAsUnread(notificationId: string): Observable<NotificationResponseDTO> {
    return this.http.patch<NotificationResponseDTO>(`${this.notificationsUrl}/${notificationId}/unread`, {});
  }

  // ============================================================
  // Notification Requests (Invitations / Coach Requests)
  // ============================================================

  createPlayerInvitation(requestDTO: NotificationRequestRequestDTO): Observable<NotificationRequestResponseDTO> {
    return this.http.post<NotificationRequestResponseDTO>(`${this.notificationRequestsUrl}/player-invitation`, requestDTO);
  }

  getAllRequests(): Observable<NotificationRequestResponseDTO[]> {
    return this.http.get<NotificationRequestResponseDTO[]>(this.notificationRequestsUrl);
  }

  getRequestById(notificationRequestId: string): Observable<NotificationRequestResponseDTO> {
    return this.http.get<NotificationRequestResponseDTO>(`${this.notificationRequestsUrl}/${notificationRequestId}`);
  }

  getRequestsByUser(userId: string): Observable<NotificationRequestResponseDTO[]> {
    return this.http.get<NotificationRequestResponseDTO[]>(`${this.notificationRequestsUrl}/user/${userId}`);
  }

  getPendingRequestsByUser(userId: string): Observable<NotificationRequestResponseDTO[]> {
    return this.http.get<NotificationRequestResponseDTO[]>(`${this.notificationRequestsUrl}/user/${userId}/pending`);
  }

  acceptPlayerInvitation(notificationRequestId: string, userId: string): Observable<NotificationRequestResponseDTO> {
    return this.http.patch<NotificationRequestResponseDTO>(
      `${this.notificationRequestsUrl}/${notificationRequestId}/accept-player`,
      {},
      { params: { userId } }
    );
  }

  rejectPlayerInvitation(notificationRequestId: string, userId: string): Observable<NotificationRequestResponseDTO> {
    return this.http.patch<NotificationRequestResponseDTO>(
      `${this.notificationRequestsUrl}/${notificationRequestId}/reject-player`,
      {},
      { params: { userId } }
    );
  }

  createCoachRequestsForBooking(bookingId: string): Observable<NotificationRequestResponseDTO[]> {
    return this.http.post<NotificationRequestResponseDTO[]>(
      `${this.notificationRequestsUrl}/coach/${bookingId}`,
      {}
    );
  }

  acceptCoachRequest(notificationRequestId: string, coachUserId: string): Observable<NotificationRequestResponseDTO> {
    return this.http.patch<NotificationRequestResponseDTO>(
      `${this.notificationRequestsUrl}/${notificationRequestId}/accept-coach`,
      {},
      { params: { coachUserId } }
    );
  }

  rejectCoachRequest(notificationRequestId: string, coachUserId: string): Observable<NotificationRequestResponseDTO> {
    return this.http.patch<NotificationRequestResponseDTO>(
      `${this.notificationRequestsUrl}/${notificationRequestId}/reject-coach`,
      {},
      { params: { coachUserId } }
    );
  }
}
