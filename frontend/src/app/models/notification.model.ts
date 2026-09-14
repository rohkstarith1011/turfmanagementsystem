export interface NotificationRequestDTO {
  userId: string;
  title: string;
  message: string;
  type: string;
}

export interface NotificationResponseDTO {
  notificationId: string;
  userId: string;
  title: string;
  message: string;
  type: string;
  isRead: boolean;
  createdAt?: string;
}

export interface NotificationRequestRequestDTO {
  senderUserId: string;
  receiverUserId: string;
  requestType: string;
  teamId?: string;
  bookingId?: string;
  message: string;
}

export interface NotificationRequestResponseDTO {
  notificationRequestId: string;
  senderUserId: string;
  receiverUserId: string;
  teamId?: string;
  bookingId?: string;
  requestType: string;
  message: string;
  status: string;
  createdAt?: string;
}
