export type UserRole = 'CUSTOMER' | 'MAKER' | 'CHECKER';
export type StaffRole = Exclude<UserRole, 'CUSTOMER'>;

export interface User {
  id?: string;
  keycloakId?: string;
  username: string;
  password?: string;
  firstName?: string;
  lastName?: string;
  email?: string;
  phoneNumber?: string;
  dateOfBirth?: string;
  gender?: string;
  status?: string;
  role?: UserRole | 'ADMIN' | 'UNKNOWN';
  createdAt?: string;
  updatedAt?: string;
  avatarUrl?: string;
  avatarPublicId?: string;
}

export interface UserResponse {
  id: string;
  keycloakId?: string;
  username: string;
  status?: string;
  createdAt?: string;
  updatedAt?: string;
  firstName?: string;
  lastName?: string;
  email?: string;
  phoneNumber?: string;
  dateOfBirth?: string;
  gender?: string;
  avatarUrl?: string;
  avatarPublicId?: string;
}

export interface CreateUserRequest {
  username: string;
  password?: string;
  firstName?: string;
  lastName?: string;
  email: string;
  phoneNumber?: string;
  dateOfBirth?: string;
  gender?: string;
}

export interface CreateStaffUserRequest extends CreateUserRequest {
  password: string;
  firstName: string;
  lastName?: string;
  phoneNumber: string;
  role: StaffRole;
}

export interface UpdateUserRequest {
  password?: string;
  firstName?: string;
  lastName?: string;
  email?: string;
  phoneNumber?: string;
  dateOfBirth?: string;
  gender?: string;
}

export interface UpdateCurrentUserProfileRequest {
  firstName: string;
  lastName: string;
  phoneNumber: string | null;
  dateOfBirth: string | null;
  gender: string | null;
}
