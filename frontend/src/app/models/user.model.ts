export type UserStatus = 'ACTIVE' | 'INACTIVE' | 'BLOCKED';

export interface UserResponseDTO {
  userId: string;
  name: string;
  email: string;
  phone: string;
  status: UserStatus | string;
}

export interface UserRequestDTO {
  name: string;
  email: string;
  phone: string;
  password: string;
}
