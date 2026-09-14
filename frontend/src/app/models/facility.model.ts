export interface FacilityImageResponseDTO {
  imageId: string;
  facilityId: string;
  contentType?: string;
  isPrimary: boolean;
  imageUrl: string;
}

export interface FacilityRequestDTO {
  name: string;
  ownerId: string;
  managerId: string;
  location: string;
  address: string;
  locality: string;
  city: string;
  state: string;
  capacity: number;
  openingTime: string; // HH:mm:ss
  closingTime: string; // HH:mm:ss
  basePrice: number;
  rules: string;
}

export interface FacilityResponseDTO {
  facilityId: string;
  name: string;
  ownerId: string;
  managerId: string;
  location: string;
  address: string;
  locality: string;
  city: string;
  state: string;
  capacity: number;
  openingTime: string;
  closingTime: string;
  basePrice: number;
  rules: string;
  rating?: number;
  availability?: boolean;
  status: string;
  images?: FacilityImageResponseDTO[];
}

/**
 * UI-only view model for presentation components if enriched fields are needed.
 * Strictly adheres to Phase 6 Option A: NO description field.
 */
export interface FacilityUiModel extends FacilityResponseDTO {
  averageRating?: number;
  isActive?: boolean;
}

