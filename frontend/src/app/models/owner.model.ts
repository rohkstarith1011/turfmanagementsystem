export interface TurfOwnerRequestDTO {
  userId: string;
  name: string;
  email: string;
  phone: string;
}

export interface TurfOwnerResponseDTO {
  turfOwnerId: string;
  userId: string;
  name: string;
  email: string;
  phone: string;
  status: string;
}

export interface TurfOwnerDashboardResponseDTO {
  ownerId: string;
  facilityId: string;
  facilityName: string;
  todayBookings: number;
  upcomingBookings: number;
  occupancyRate: number;
  revenue: number;
  cancellationRate: number;
  noShowRate: number;
  popularSports: string[];
  peakHours: string[];
  customerRating: number;
}
