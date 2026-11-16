import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CustomerBookingService } from '../../data-access/customer-booking.service';

@Component({
  selector: 'app-booking-detail-page',
  imports: [CommonModule, RouterLink],
  templateUrl: './booking-detail-page.html',
})
export class BookingDetailPage {
  private readonly route = inject(ActivatedRoute);
  private readonly bookingService = inject(CustomerBookingService);
  readonly bookings = this.bookingService.bookings;
  readonly routeId = signal('');
  readonly currentBooking = computed(() => this.bookings().find(booking => booking.id === this.routeId()) ?? this.bookings()[0]);

  constructor() {
    this.route.paramMap.subscribe(params => this.routeId.set(params.get('id') ?? ''));
  }

  printTicket(): void { window.print(); }
}
