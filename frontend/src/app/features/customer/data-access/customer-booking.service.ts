import { computed, inject, Injectable } from '@angular/core';
import { CustomerBooking } from '../models/customer.models';
import { CustomerEventService } from './customer-event.service';

@Injectable({ providedIn: 'root' })
export class CustomerBookingService {
  private readonly eventService = inject(CustomerEventService);

  readonly bookings = computed<CustomerBooking[]>(() => {
    const events = this.eventService.events;
    return [
      { id: 'EV-2026-10482', event: events[0], ticket: 'Vé ưu tiên', quantity: 2, status: 'Sắp diễn ra', statusClass: 'upcoming' },
      { id: 'EV-2026-09811', event: events[2], ticket: 'Vé vào cửa', quantity: 1, status: 'Đã hoàn thành', statusClass: 'completed' },
      { id: 'EV-2026-08726', event: events[3], ticket: 'Vé thường', quantity: 1, status: 'Đã hủy', statusClass: 'cancelled' },
    ];
  });
}
