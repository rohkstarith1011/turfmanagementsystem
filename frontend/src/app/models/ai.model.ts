export type PeakOffPeakClassification = 'PEAK' | 'OFF_PEAK';

// ============================================================
// 1. AI Turf Recommendation
// ============================================================

export interface TurfRecommendationRequestDTO {
  city: string; // @NotBlank
  sportId?: string;
  maxBudget?: number; // @PositiveOrZero
  preferredTime?: string;
  groupSize?: number; // @Min(1)
  preferredDate?: string; // YYYY-MM-DD
}

export interface RecommendedTurfDTO {
  facilityId: string;
  facilityName: string;
  matchScore: number; // 1-100
  reasons: string[];
  basePrice?: number;
  rating?: number;
  location?: string;
  locality?: string;
  capacity?: number;
  amenities?: string[];
  supportedSports?: string[];
  availableSlotsCount?: number;
}

// Backward-compatible alias for existing components
export type TurfRecommendation = RecommendedTurfDTO;

export interface AiTurfRecommendationResponseDTO {
  recommendations: RecommendedTurfDTO[];
  isFallback?: boolean;
  fallbackReason?: string;
}

// ============================================================
// 2. AI Slot Recommendation
// ============================================================

export interface SlotRecommendationRequestDTO {
  facilityId: string; // @NotBlank
  targetDate: string; // @NotNull (YYYY-MM-DD)
  preferredTimeOfDay?: string; // "Morning", "Evening"
  durationHours?: number; // @Min(1)
}

export interface RecommendedSlotDTO {
  slotId: string;
  matchScore: number; // 1-100
  reasons: string[];
  facilityId?: string;
  facilityName?: string;
  playingAreaId?: string;
  playingAreaName?: string;
  slotDate?: string;
  startTime?: string;
  endTime?: string;
  sportName?: string;
  basePrice?: number;
}

// Backward-compatible alias for existing components
export type SlotRecommendation = RecommendedSlotDTO;

export interface AiSlotRecommendationResponseDTO {
  recommendations: RecommendedSlotDTO[];
  isFallback?: boolean;
  fallbackReason?: string;
}

// ============================================================
// 3. AI Demand Forecast
// ============================================================

export interface DemandForecastRequestDTO {
  facilityId: string; // @NotBlank
  targetDate: string; // @NotNull (YYYY-MM-DD)
  localEvents?: string;
  isHoliday?: boolean;
  sport?: string;
  sportId?: string;
  timeWindow?: string;
}

export interface AiDemandForecastResponseDTO {
  demandLevel: string; // LOW, MEDIUM, or HIGH
  expectedOccupancyPercentage: number; // 0 to 100
  explanation: string;
  isFallback?: boolean;
  fallbackReason?: string;
}

// ============================================================
// 4. AI Dynamic Pricing Simulation & Approval
// ============================================================

export interface PricingSimulationRequestDTO {
  facilityId: string; // @NotBlank
  minimumPrice: number; // @NotNull, @Min(0)
  maximumPrice: number; // @NotNull, @Min(0)
  targetDate?: string; // YYYY-MM-DD
  targetTime?: string; // HH:mm:ss
}

export interface AiPricingSimulationResponseDTO {
  basePrice: number;
  recommendedPrice: number;
  demandLevel: string;
  factors: string[];
  peakClassification?: string;
  peakHours?: string[];
}

export interface PricingApprovalRequestDTO {
  facilityId: string; // @NotBlank
  approvedPrice: number; // @NotNull, @Min(0)
  minimumPrice?: number;
  maximumPrice?: number;
}
