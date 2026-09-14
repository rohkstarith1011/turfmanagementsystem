export interface PlayerRequestDTO {
  userId: string;
  name: string;
  email: string;
  phone: string;
  locality: string;
  skillLevel: string;
  preferredSports: string;
}

export interface PlayerResponseDTO {
  playerId: string;
  userId: string;
  name: string;
  email: string;
  phone: string;
  status: string;
  locality: string;
  skillLevel: string;
  preferredSports: string;
}

export interface BookingPlayerRequestDTO {
  bookingId: string;
  playerId: string;
  playerName: string;
}

export interface BookingPlayerResponseDTO {
  bookingPlayerId: string;
  bookingId: string;
  playerId: string;
  playerName: string;
  status: string;
}
