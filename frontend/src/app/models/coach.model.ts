export interface CoachRequestDTO {
  userId: string;
  name: string;
  email: string;
  phone: string;
  turfSportId: string;
  specialization: string;
}

export interface CoachResponseDTO {
  coachId: string;
  userId: string;
  turfSportId: string;
  name: string;
  email: string;
  phone: string;
  status: string;
  specialization: string;
}

export interface CoachingClassRequestDTO {
  coachId: string;
  turfSportId: string;
  name: string;
  description: string;
  classType: string;
  registrationLimit: number;
  fee: number;
  startDate: string;
  endDate: string;
}

export interface CoachingClassResponseDTO {
  coachingClassId: string;
  coachId: string;
  turfSportId: string;
  name: string;
  description: string;
  classType: string;
  registrationLimit: number;
  fee: number;
  startDate: string;
  endDate: string;
  status: string;
}

export interface CoachingClassRegistrationRequestDTO {
  coachingClassId: string;
  playerId: string;
}

export interface CoachingClassRegistrationResponseDTO {
  coachingClassRegistrationId: string;
  coachingClassId: string;
  playerId: string;
  registrationDate?: string;
  status: string;
}
