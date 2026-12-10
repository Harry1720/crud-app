import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CustomerBookingService } from '../../data-access/customer-booking.service';
import { CustomerBooking } from '../../models/customer.models';

@Component({
  selector: 'app-booking-detail-page',
  imports: [CommonModule, RouterLink],
  templateUrl: './booking-detail-page.html',
})
export class BookingDetailPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly bookingService = inject(CustomerBookingService);
  readonly bookings = this.bookingService.bookings;
  readonly loading = this.bookingService.loading;
  readonly error = this.bookingService.error;
  readonly routeId = signal('');
  readonly currentBooking = computed<CustomerBooking | null>(() => this.bookings().find(booking => booking.id === this.routeId()) ?? null);

  constructor() {
    this.route.paramMap.subscribe(params => this.routeId.set(params.get('id') ?? ''));
  }

  ngOnInit(): void { this.bookingService.loadMyBookings(); }

  printTicket(): void { window.print(); }
}
