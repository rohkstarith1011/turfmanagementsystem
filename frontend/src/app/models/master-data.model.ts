export interface SportRequestDTO {
  name: string;
  description: string;
}

export interface SportResponseDTO {
  sportId: string;
  name: string;
  description: string;
  status: string;
}

export interface TurfSportRequestDTO {
  facilityId: string;
  sportId: string;
}

export interface TurfSportResponseDTO {
  turfSportId: string;
  facilityId: string;
  sportId: string;
  status: string;
}

export interface AmenityRequestDTO {
  name: string;
  description: string;
}

export interface AmenityResponseDTO {
  amenityId: string;
  name: string;
  description: string;
  status: string;
}

export interface TurfAmenityRequestDTO {
  facilityId: string;
  amenityId: string;
}

export interface TurfAmenityResponseDTO {
  turfAmenityId: string;
  facilityId: string;
  amenityId: string;
  status: string;
}

export interface UserRoleRequestDTO {
  userId: string;
  roleId: string;
}

export interface UserRoleResponseDTO {
  userRoleId: string;
  userId: string;
  roleId: string;
  roleName: string;
  status: string;
}
