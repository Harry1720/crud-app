import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiResponse } from '../../../../core/models';
import { CustomerEvent } from '../../models/customer.models';
import { CustomerEventService } from '../../data-access/customer-event.service';
import { CustomerProfileService } from '../../data-access/customer-profile.service';
import { formatCustomerPrice } from '../../shared/customer-format';

interface BookingDto { id: string; }
const emptyEvent: CustomerEvent = { id: '', title: '', category: '', date: '', dateValue: '', venue: '', city: '', price: null, image: '', description: '', tickets: [] };

@Component({ selector: 'app-checkout-page', imports: [CommonModule, FormsModule, RouterLink], templateUrl: './checkout-page.html' })
export class CheckoutPage {
  private readonly route = inject(ActivatedRoute);
  private readonly eventService = inject(CustomerEventService);
  private readonly profileService = inject(CustomerProfileService);
  private readonly http = inject(HttpClient);
  readonly profile = this.profileService.profile;
  readonly currentEvent = signal<CustomerEvent>(emptyEvent);
  readonly selectedTicket = signal('');
  readonly selectedTicketId = signal('');
  readonly ticketCount = signal(1);
  readonly bookingComplete = signal(false);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly formatPrice = formatCustomerPrice;
  readonly currentTicket = computed(() => this.currentEvent().tickets.find(ticket => ticket.name === this.selectedTicket()) ?? this.currentEvent().tickets[0] ?? { name: '', description: '', price: 0, remaining: 0 });
  readonly totalPrice = computed(() => this.currentTicket().price * this.ticketCount());

  constructor() {
    this.route.paramMap.subscribe(params => {
      const id = params.get('id'); if (!id) return;
      this.loading.set(true); this.error.set(''); this.bookingComplete.set(false); this.ticketCount.set(1);
      this.http.get<{ ticketID: string; ticketName: string; price: number; quantityTotal: number; quantitySold: number; quantityHeld: number; status: string }[]>(`http://localhost:8080/api/ticket/${id}/ticket`).subscribe({
        next: ticketResponse => {
          this.eventService.getEvent(id).subscribe({
            next: eventResponse => {
              if (!eventResponse.result) { this.error.set('Không tìm thấy sự kiện.'); this.loading.set(false); return; }
              const activeTickets = ticketResponse.filter(ticket => ticket.status === 'ACTIVE'
                && ticket.quantityTotal - ticket.quantitySold - ticket.quantityHeld > 0);
              this.currentEvent.set(this.eventService.mapEvent(eventResponse.result, activeTickets));
              const requested = this.route.snapshot.queryParamMap.get('ticket') ?? '';
              const selected = activeTickets.find(ticket => ticket.ticketName === requested) ?? activeTickets[0];
              this.selectedTicket.set(selected?.ticketName ?? ''); this.selectedTicketId.set(selected?.ticketID ?? '');
              this.loading.set(false);
            }, error: () => { this.error.set('Không tải được sự kiện.'); this.loading.set(false); },
          });
        }, error: () => { this.error.set('Không tải được hạng vé.'); this.loading.set(false); },
      });
    });
  }
  adjustCount(delta: number): void {
    const ticket = this.currentTicket();
    this.ticketCount.update(count => Math.min(Math.min(6, ticket.remaining), Math.max(1, count + delta)));
  }
  completeBooking(): void {
    if (!this.selectedTicketId()) { this.error.set('Sự kiện hiện chưa có vé đang mở bán.'); return; }
    this.error.set('');
    this.http.post<ApiResponse<BookingDto>>('http://localhost:8080/api/bookings', {
      eventId: this.currentEvent().id,
      items: [{ ticketId: this.selectedTicketId(), quantity: this.ticketCount() }],
    }).subscribe({
      next: () => this.bookingComplete.set(true),
      error: err => this.error.set(err.error?.message || 'Không thể tạo đơn đặt vé. Hãy kiểm tra số vé còn lại rồi thử lại.'),
    });
  }
}
