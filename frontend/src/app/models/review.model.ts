export interface ReviewRequestDTO {
  playerId: string;
  facilityId: string;
  bookingId: string;
  rating: number; // 1 to 5
  comment?: string;
}

export interface ReviewResponseDTO {
  reviewId: string;
  playerId: string;
  facilityId: string;
  bookingId: string;
  rating: number;
  comment?: string;
  createdAt?: string;
  updatedAt?: string;
}
