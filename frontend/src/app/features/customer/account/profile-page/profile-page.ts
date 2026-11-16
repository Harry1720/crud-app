import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CustomerProfileService } from '../../data-access/customer-profile.service';
import { CustomerAccountNavigation } from '../../shared/customer-account-navigation';

@Component({
  selector: 'app-profile-page',
  imports: [CommonModule, RouterLink, CustomerAccountNavigation],
  templateUrl: './profile-page.html',
})
export class ProfilePage {
  readonly profile = inject(CustomerProfileService).profile;
}
