import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { ApiResponse, UpdateCurrentUserProfileRequest, UserResponse } from '../../../core/models';
import { UserApiService } from '../../../core/services/user.service';
import { CustomerProfile } from '../models/customer.models';

const emptyProfile: CustomerProfile = {
  id: '',
  firstName: '',
  lastName: '',
  fullName: '',
  email: '',
  phone: '',
  birthDate: '',
  gender: '',
  avatarUrl: '',
};

@Injectable({ providedIn: 'root' })
export class CustomerProfileService {
  private readonly userApi = inject(UserApiService);

  readonly profile = signal<CustomerProfile>(emptyProfile);
  readonly loading = signal(true);
  readonly error = signal('');

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.userApi.getCurrentUser().subscribe({
      next: (response) => {
        if (!response.result) {
          this.error.set(response.message || 'Không nhận được hồ sơ người dùng.');
        } else {
          this.profile.set(this.toProfile(response.result));
        }
        this.loading.set(false);
      },
      error: (error) => {
        this.error.set(error.error?.message || 'Không tải được thông tin tài khoản.');
        this.loading.set(false);
      },
    });
  }

  updateProfile(request: UpdateCurrentUserProfileRequest): Observable<ApiResponse<UserResponse>> {
    this.loading.set(true);
    this.error.set('');
    return this.userApi.updateCurrentUser(request).pipe(
      tap({
        next: (response) => {
          if (response.result) this.profile.set(this.toProfile(response.result));
          this.loading.set(false);
        },
        error: (error) => {
          this.error.set(error.error?.message || 'Không lưu được hồ sơ.');
          this.loading.set(false);
        },
      }),
    );
  }

  uploadAvatar(file: File): Observable<ApiResponse<UserResponse>> {
    this.error.set('');
    return this.userApi.uploadCurrentUserAvatar(file).pipe(
      tap({
        next: (response) => {
          if (response.result) this.profile.set(this.toProfile(response.result));
        },
        error: (error) => {
          this.error.set(error.error?.message || 'Không tải được ảnh đại diện.');
        },
      }),
    );
  }

  private toProfile(user: UserResponse): CustomerProfile {
    const firstName = user.firstName ?? '';
    const lastName = user.lastName ?? '';
    return {
      id: user.id,
      firstName,
      lastName,
      fullName: [lastName, firstName].filter(Boolean).join(' '),
      email: user.email ?? '',
      phone: user.phoneNumber ?? '',
      birthDate: user.dateOfBirth ?? '',
      gender: user.gender ?? '',
      avatarUrl: user.avatarUrl ?? '',
    };
  }
}
