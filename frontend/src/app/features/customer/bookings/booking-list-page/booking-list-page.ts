import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CustomerBookingService } from '../../data-access/customer-booking.service';
import { CustomerProfileService } from '../../data-access/customer-profile.service';
import { CustomerAccountNavigation } from '../../shared/customer-account-navigation';

@Component({
  selector: 'app-booking-list-page',
  imports: [CommonModule, RouterLink, CustomerAccountNavigation],
  templateUrl: './booking-list-page.html',
})
export class BookingListPage implements OnInit {
  private readonly bookingService = inject(CustomerBookingService);
  readonly bookings = this.bookingService.bookings;
  readonly upcomingCount = computed(() => this.bookings().filter(item => item.statusClass === 'upcoming').length);
  readonly completedCount = computed(() => this.bookings().filter(item => item.statusClass === 'completed').length);
  readonly loading = this.bookingService.loading;
  readonly error = this.bookingService.error;
  readonly profile = inject(CustomerProfileService).profile;
  ngOnInit(): void { this.bookingService.loadMyBookings(); }
}
