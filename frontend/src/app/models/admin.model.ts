export interface AdminRequestDTO {
  userId: string;
  name: string;
  email: string;
  phone: string;
}

export interface AdminResponseDTO {
  adminId: string;
  userId: string;
  name: string;
  email: string;
  phone: string;
  status: string;
}

export interface OwnerPerformanceDTO {
  ownerName: string;
  facilityName: string;
  totalBookings: number;
  revenue: number;
}

export interface FacilityPerformanceDTO {
  facilityName: string;
  location: string;
  totalBookings: number;
  revenue: number;
  rating: number;
}

export interface AdminDashboardResponseDTO {
  totalUsers: number;
  totalTurfs: number;
  activeTurfs: number;
  totalBookings: number;
  revenue: number;
  cancellations: number;
  popularLocations: string[];
  popularSports: string[];
  peakBookingHours: string[];
  occupancyRate: number;
  ownerPerformance: OwnerPerformanceDTO[];
  facilityPerformance: FacilityPerformanceDTO[];
}
