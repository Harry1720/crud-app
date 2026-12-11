import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiResponse } from '../../../../core/models';
import { CustomerBookingService } from '../../data-access/customer-booking.service';
import { CustomerEventService } from '../../data-access/customer-event.service';
import { CustomerProfileService } from '../../data-access/customer-profile.service';
import { CustomerEvent } from '../../models/customer.models';
import { formatCustomerPrice } from '../../shared/customer-format';
import { environment } from '../../../../../environments/environment';

interface CreatedBookingDto {
  id: string;
  bookingCode: string;
  status: string;
  expiresAt: string;
}

const emptyEvent: CustomerEvent = {
  id: '', title: '', category: '', date: '', dateValue: '', venue: '', city: '', price: null, image: '', description: '', tickets: [],
};

@Component({ selector: 'app-checkout-page', imports: [CommonModule, FormsModule, RouterLink], templateUrl: './checkout-page.html' })
export class CheckoutPage {
  private readonly route = inject(ActivatedRoute);
  private readonly eventService = inject(CustomerEventService);
  private readonly bookingService = inject(CustomerBookingService);
  private readonly profileService = inject(CustomerProfileService);
  private readonly http = inject(HttpClient);
  readonly profile = this.profileService.profile;
  readonly currentEvent = signal<CustomerEvent>(emptyEvent);
  readonly selectedTicket = signal('');
  readonly selectedTicketId = signal('');
  readonly ticketCount = signal(1);
  readonly paymentMethod = signal<'BANK_TRANSFER' | 'CREDIT_CARD' | 'E_WALLET' | 'MOCK'>('BANK_TRANSFER');
  readonly payNow = signal(true);
  readonly submitting = signal(false);
  readonly bookingComplete = signal(false);
  readonly createdBooking = signal<CreatedBookingDto | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly formatPrice = formatCustomerPrice;
  readonly currentTicket = computed(
    () =>
      this.currentEvent().tickets.find(ticket => ticket.name === this.selectedTicket())
      ?? this.currentEvent().tickets[0]
      ?? { id: '', name: '', description: '', price: 0, remaining: 0, maxPerBooking: 1 },
  );
  readonly totalPrice = computed(() => this.currentTicket().price * this.ticketCount());

  constructor() {
    this.route.paramMap.subscribe(params => {
      const id = params.get('id');
      if (!id) return;
      this.loading.set(true);
      this.error.set('');
      this.bookingComplete.set(false);
      this.createdBooking.set(null);
      this.ticketCount.set(1);
      this.http
        .get<{
          ticketID: string;
          ticketName: string;
          price: number;
          quantityTotal: number;
          quantitySold: number;
          quantityHeld: number;
          maxPerBooking: number;
          status: string;
        }[]>(`${environment.apiUrl}/ticket/${id}/ticket`)
        .subscribe({
          next: ticketResponse => {
            this.eventService.getEvent(id).subscribe({
              next: eventResponse => {
                if (!eventResponse.result) {
                  this.error.set('Không tìm thấy sự kiện.');
                  this.loading.set(false);
                  return;
                }
                const activeTickets = ticketResponse.filter(
                  ticket =>
                    ticket.status === 'ACTIVE'
                    && ticket.quantityTotal - ticket.quantitySold - ticket.quantityHeld > 0,
                );
                this.currentEvent.set(this.eventService.mapEvent(eventResponse.result, activeTickets));
                const requested = this.route.snapshot.queryParamMap.get('ticket') ?? '';
                const selected = activeTickets.find(ticket => ticket.ticketName === requested) ?? activeTickets[0];
                this.selectedTicket.set(selected?.ticketName ?? '');
                this.selectedTicketId.set(selected?.ticketID ?? '');
                this.loading.set(false);
              },
              error: () => {
                this.error.set('Không tải được sự kiện.');
                this.loading.set(false);
              },
            });
          },
          error: () => {
            this.error.set('Không tải được hạng vé.');
            this.loading.set(false);
          },
        });
    });
  }

  selectTicketType(ticketName: string): void {
    const found = this.currentEvent().tickets.find(t => t.name === ticketName);
    if (!found) return;
    this.selectedTicket.set(found.name);
    this.selectedTicketId.set(found.id ?? '');
    const maxAllowed = Math.min(found.maxPerBooking || 10, found.remaining);
    if (this.ticketCount() > maxAllowed) {
      this.ticketCount.set(Math.max(1, maxAllowed));
    }
  }

  adjustCount(delta: number): void {
    const ticket = this.currentTicket();
    const maxAllowed = Math.min(ticket.maxPerBooking || 10, ticket.remaining);
    this.ticketCount.update(count => Math.min(maxAllowed, Math.max(1, count + delta)));
  }

  completeBooking(): void {
    const ticketId = this.selectedTicketId() || this.currentTicket().id;
    if (!ticketId) {
      this.error.set('Sự kiện hiện chưa có vé đang mở bán.');
      return;
    }
    if (this.submitting()) return;
    this.error.set('');
    this.submitting.set(true);

    this.http
      .post<ApiResponse<CreatedBookingDto>>(`${environment.apiUrl}/bookings`, {
        eventId: this.currentEvent().id,
        items: [{ ticketId, quantity: this.ticketCount() }],
      })
      .subscribe({
        next: response => {
          const booking = response.result;
          if (!booking) {
            this.error.set('Không nhận được thông tin đơn đặt vé.');
            this.submitting.set(false);
            return;
          }
          if (!this.payNow()) {
            this.createdBooking.set(booking);
            this.bookingComplete.set(true);
            this.submitting.set(false);
            return;
          }

          this.bookingService.payBooking(booking.id, this.paymentMethod()).subscribe({
            next: paidResponse => {
              this.createdBooking.set(paidResponse.result ?? booking);
              this.bookingComplete.set(true);
              this.submitting.set(false);
            },
            error: payErr => {
              // Đơn đã tạo và giữ chỗ 15 phút, đưa người dùng sang trang chi tiết để thanh toán lại.
              this.createdBooking.set(booking);
              this.bookingComplete.set(true);
              this.error.set(payErr.error?.message || 'Đã giữ chỗ nhưng thanh toán chưa hoàn tất. Bạn có thể thanh toán lại trong Chi tiết vé.');
              this.submitting.set(false);
            },
          });
        },
        error: err => {
          this.error.set(err.error?.message || 'Không thể tạo đơn đặt vé. Hãy kiểm tra số vé còn lại rồi thử lại.');
          this.submitting.set(false);
        },
      });
  }
}
