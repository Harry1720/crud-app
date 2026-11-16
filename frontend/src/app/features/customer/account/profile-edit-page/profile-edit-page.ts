import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CustomerProfile } from '../../models/customer.models';
import { CustomerProfileService } from '../../data-access/customer-profile.service';
import { CustomerAccountNavigation } from '../../shared/customer-account-navigation';

@Component({
  selector: 'app-profile-edit-page',
  imports: [CommonModule, FormsModule, RouterLink, CustomerAccountNavigation],
  templateUrl: './profile-edit-page.html',
})
export class ProfileEditPage {
  private readonly profileService = inject(CustomerProfileService);
  readonly profile = this.profileService.profile;
  readonly savedMessage = signal(false);

  updateProfile(field: keyof CustomerProfile, value: string): void { this.profileService.update(field, value); }
  saveProfile(): void {
    this.savedMessage.set(true);
    setTimeout(() => this.savedMessage.set(false), 2600);
  }
}
