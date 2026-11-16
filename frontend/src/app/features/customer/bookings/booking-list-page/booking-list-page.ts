import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CustomerBookingService } from '../../data-access/customer-booking.service';
import { CustomerProfileService } from '../../data-access/customer-profile.service';
import { CustomerAccountNavigation } from '../../shared/customer-account-navigation';

@Component({
  selector: 'app-booking-list-page',
  imports: [CommonModule, RouterLink, CustomerAccountNavigation],
  templateUrl: './booking-list-page.html',
})
export class BookingListPage {
  readonly bookings = inject(CustomerBookingService).bookings;
  readonly profile = inject(CustomerProfileService).profile;
}
