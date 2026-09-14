export interface TurfManagerRequestDTO {
  userId: string;
  name: string;
  email: string;
  phone: string;
}

export interface TurfManagerResponseDTO {
  turfManagerId: string;
  userId: string;
  name: string;
  email: string;
  phone: string;
  status: string;
}
