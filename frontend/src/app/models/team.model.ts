export interface TeamRequestDTO {
  name: string;
  description: string;
  sportId: string;
  createdBy: string;
}

export interface TeamResponseDTO {
  teamId: string;
  name: string;
  description: string;
  sportId: string;
  createdBy: string;
  status: string;
  createdAt?: string;
}

export interface TeamPlayerRequestDTO {
  teamId: string;
  playerId: string;
}

export interface TeamPlayerResponseDTO {
  teamPlayerId: string;
  teamId: string;
  playerId: string;
  joinedAt?: string;
  status: string;
}
