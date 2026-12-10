import { CommonModule } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CustomerProfileService } from '../../data-access/customer-profile.service';
import { CustomerAccountNavigation } from '../../shared/customer-account-navigation';

@Component({
  selector: 'app-profile-page',
  imports: [CommonModule, RouterLink, CustomerAccountNavigation],
  templateUrl: './profile-page.html',
})
export class ProfilePage {
  readonly profileService = inject(CustomerProfileService);
  readonly profile = this.profileService.profile;
  readonly loading = this.profileService.loading;
  readonly error = this.profileService.error;
  readonly initials = computed(() => this.profile().fullName.split(/\s+/).filter(Boolean).slice(-2).map((part) => part[0]).join('').toUpperCase());

  genderLabel(gender: string): string {
    return ({ FEMALE: 'Nữ', MALE: 'Nam', OTHER: 'Khác', PREFER_NOT_TO_SAY: 'Không muốn chia sẻ' } as Record<string, string>)[gender] ?? gender;
  }
}
