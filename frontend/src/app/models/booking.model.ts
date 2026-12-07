/**
 * 1. Genuine booking creation input.
 * Captures ONLY authentic user and slot context from the client.
 * Pricing is strictly omitted here because pricing is authoritatively calculated
 * and derived server-side by BookingServiceImpl.
 */
export interface CreateBookingRequest {
  playerId: string;
  slotId?: string;
  playingAreaId?: string;
  bookingDate: string; // YYYY-MM-DD
  startTime: string; // HH:mm:ss
  endTime: string; // HH:mm:ss
  numberOfPlayers: number;
  needCoach: boolean;
}

/**
 * 2. Backend-required pricing transport placeholders.
 *
 * CONTRACT MISMATCH RATIONALE:
 * The Spring Boot backend BookingRequestDTO enforces Bean Validation @NotNull and @DecimalMin(0.0)
 * on price, discount, tax, and totalAmount. However, the Phase 3 backend architecture
 * (BookingServiceImpl.java lines 150-156) authoritatively calculates pricing on the server side
 * from facility and slot state, completely overwriting any submitted client values.
 *
 * These placeholder transport values exist solely to satisfy the backend HTTP transport wire
 * validation (@NotNull) without client-side pricing calculation or false authority.
 * They are strictly non-authoritative transport placeholders.
 */
export const BACKEND_REQUIRED_PRICING_TRANSPORT_PLACEHOLDER = {
  price: 0.0,
  discount: 0.0,
  tax: 0.0,
  totalAmount: 0.0
} as const;

/**
 * Wire DTO matching com.crimsonlogic.turfmanagementsystem.dto.requestdtos.BookingRequestDTO.
 * Extends genuine client input with backend-required transport placeholders.
 */
export interface BookingRequestDTO extends CreateBookingRequest {
  /** Backend-required transport field. Overwritten authoritatively by server. */
  price: number;
  /** Backend-required transport field. Overwritten authoritatively by server. */
  discount: number;
  /** Backend-required transport field. Overwritten authoritatively by server. */
  tax: number;
  /** Backend-required transport field. Overwritten authoritatively by server. */
  totalAmount: number;
}

export type BookingStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'RESCHEDULED' | 'COMPLETED' | 'NO_SHOW';

export interface BookingResponseDTO {
  bookingId: string;
  playerId: string;
  slotId: string;
  bookingDate: string;
  startTime: string;
  endTime: string;
  numberOfPlayers: number;
  price: number;
  discount: number;
  tax: number;
  totalAmount: number;
  status: BookingStatus | string;
  createdAt: string;
  updatedAt: string;
  holdExpiresAt?: string;
  needCoach?: boolean;
  coachId?: string;
  facilityId?: string;
  facilityName?: string;
  playingAreaId?: string;
  playingAreaName?: string;
  sportId?: string;
  sportName?: string;
}

/**
 * UI-specific composite model for booking views requiring enriched display context.
 */
export interface BookingUiModel extends BookingResponseDTO {
  slotDate?: string;
  bookingTime?: string;
  playerName?: string;
  facilityName?: string;
}

export interface CancellationRequestDTO {
  bookingId: string;
  reason: string;
}

export interface CancellationResponseDTO {
  cancellationId: string;
  bookingId: string;
  reason: string;
  cancelledAt: string;
  refundAmount: number;
  status: string;
}

export interface RescheduleBookingRequestDTO {
  newSlotId?: string;
  bookingDate?: string;
  startTime?: string;
  endTime?: string;
  playingAreaId?: string;
}
