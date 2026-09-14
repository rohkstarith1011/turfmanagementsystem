export interface PlayingAreaRequestDTO {
  facilityId: string;
  turfSportId: string;
  name: string;
  description: string;
}

export interface PlayingAreaResponseDTO {
  playingAreaId: string;
  facilityId: string;
  turfSportId: string;
  name: string;
  description: string;
  status: string;
}
