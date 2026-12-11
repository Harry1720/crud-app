import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CustomerBookingService } from '../../data-access/customer-booking.service';
import { CustomerProfileService } from '../../data-access/customer-profile.service';
import { CustomerAccountNavigation } from '../../shared/customer-account-navigation';

type BookingTab = 'ALL' | 'PENDING' | 'UPCOMING' | 'REFUND' | 'COMPLETED';

@Component({
  selector: 'app-booking-list-page',
  imports: [CommonModule, RouterLink, CustomerAccountNavigation],
  templateUrl: './booking-list-page.html',
})
export class BookingListPage implements OnInit {
  private readonly bookingService = inject(CustomerBookingService);
  readonly bookings = this.bookingService.bookings;
  readonly activeTab = signal<BookingTab>('ALL');
  readonly pendingCount = computed(() => this.bookings().filter(item => item.rawStatus === 'PENDING').length);
  readonly upcomingCount = computed(() => this.bookings().filter(item => item.rawStatus === 'CONFIRMED').length);
  readonly refundCount = computed(() =>
    this.bookings().filter(item => item.rawStatus === 'REFUND_PENDING' || item.rawStatus === 'REFUNDED').length,
  );
  readonly completedCount = computed(() =>
    this.bookings().filter(item => item.rawStatus === 'COMPLETED' || item.rawStatus === 'CANCELLED').length,
  );
  readonly filteredBookings = computed(() => {
    const tab = this.activeTab();
    return this.bookings().filter(item => {
      if (tab === 'ALL') return true;
      if (tab === 'PENDING') return item.rawStatus === 'PENDING';
      if (tab === 'UPCOMING') return item.rawStatus === 'CONFIRMED';
      if (tab === 'REFUND') return item.rawStatus === 'REFUND_PENDING' || item.rawStatus === 'REFUNDED';
      return item.rawStatus === 'COMPLETED' || item.rawStatus === 'CANCELLED';
    });
  });
  readonly loading = this.bookingService.loading;
  readonly error = this.bookingService.error;
  readonly profile = inject(CustomerProfileService).profile;
  ngOnInit(): void { this.bookingService.loadMyBookings(); }
}
