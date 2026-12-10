import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

export type CustomerAccountPage = 'account' | 'profile-edit' | 'bookings' | 'notifications';

@Component({
  selector: 'app-customer-account-navigation',
  imports: [RouterLink],
  templateUrl: './customer-account-navigation.html',
})
export class CustomerAccountNavigation {
  readonly activePage = input<CustomerAccountPage>('account');
  readonly fullName = input('Người dùng');
  readonly avatarUrl = input('');

  get initials(): string {
    return this.fullName().split(/\s+/).filter(Boolean).slice(-2).map((part) => part[0]).join('').toUpperCase();
  }
}
