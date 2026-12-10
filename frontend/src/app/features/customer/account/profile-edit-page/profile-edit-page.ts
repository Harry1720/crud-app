import { CommonModule } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { UpdateCurrentUserProfileRequest } from '../../../../core/models';
import { CustomerAccountNavigation } from '../../shared/customer-account-navigation';
import { CustomerProfileService } from '../../data-access/customer-profile.service';

const emptyDraft: UpdateCurrentUserProfileRequest = {
  firstName: '',
  lastName: '',
  phoneNumber: null,
  dateOfBirth: null,
  gender: null,
};

@Component({
  selector: 'app-profile-edit-page',
  imports: [CommonModule, FormsModule, RouterLink, CustomerAccountNavigation],
  templateUrl: './profile-edit-page.html',
})
export class ProfileEditPage {
  readonly profileService = inject(CustomerProfileService);
  readonly profile = this.profileService.profile;
  readonly loading = this.profileService.loading;
  readonly error = this.profileService.error;
  readonly draft = signal<UpdateCurrentUserProfileRequest>({ ...emptyDraft });
  readonly saving = signal(false);
  readonly uploadingAvatar = signal(false);
  readonly savedMessage = signal(false);

  constructor() {
    effect(() => {
      const current = this.profile();
      if (current.id) {
        this.draft.set({
          firstName: current.firstName,
          lastName: current.lastName,
          phoneNumber: current.phone || null,
          dateOfBirth: current.birthDate || null,
          gender: current.gender || null,
        });
      }
    });
  }

  updateDraft(field: keyof UpdateCurrentUserProfileRequest, value: string | null): void {
    this.draft.update((current) => ({ ...current, [field]: value }));
  }

  saveProfile(): void {
    this.saving.set(true);
    this.profileService.updateProfile(this.draft()).subscribe({
      next: (response) => {
        this.saving.set(false);
        if (!response.result) return;
        this.savedMessage.set(true);
        setTimeout(() => this.savedMessage.set(false), 2600);
      },
      error: () => this.saving.set(false),
    });
  }

  onAvatarSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;

    this.uploadingAvatar.set(true);
    this.profileService.uploadAvatar(file).subscribe({
      next: () => {
        this.uploadingAvatar.set(false);
        input.value = '';
      },
      error: () => {
        this.uploadingAvatar.set(false);
        input.value = '';
      },
    });
  }

  get initials(): string {
    return this.profile().fullName.split(/\s+/).filter(Boolean).slice(-2).map((part) => part[0]).join('').toUpperCase();
  }
}
