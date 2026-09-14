export type PeakOffPeakClassification = 'PEAK' | 'OFF_PEAK';

export interface SlotRequestDTO {
  playingAreaId: string;
  slotDate: string; // YYYY-MM-DD
  startTime: string; // HH:mm:ss
  endTime: string; // HH:mm:ss
}

export interface SlotResponseDTO {
  slotId: string;
  playingAreaId: string;
  slotDate: string; // YYYY-MM-DD
  startTime: string; // HH:mm:ss
  endTime: string; // HH:mm:ss
  status: string;
}

/**
 * UI-only composite model for slot display in views requiring enriched facility/pricing context.
 */
export interface SlotUiModel extends SlotResponseDTO {
  facilityId?: string;
  price?: number;
  isBooked?: boolean;
}
