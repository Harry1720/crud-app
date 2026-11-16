import { Component, Input } from '@angular/core';
import { RouterLink } from '@angular/router';

export type CustomerAccountPage = 'account' | 'profile-edit' | 'bookings' | 'notifications';

@Component({
  selector: 'app-customer-account-navigation',
  imports: [RouterLink],
  templateUrl: './customer-account-navigation.html',
})
export class CustomerAccountNavigation {
  @Input() activePage: CustomerAccountPage = 'account';
  @Input() fullName = 'Người dùng';
}
