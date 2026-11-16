import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CustomerEventService } from '../../data-access/customer-event.service';
import { CustomerProfileService } from '../../data-access/customer-profile.service';
import { formatCustomerPrice } from '../../shared/customer-format';

@Component({
  selector: 'app-checkout-page',
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './checkout-page.html',
})
export class CheckoutPage {
  private readonly route = inject(ActivatedRoute);
  private readonly eventService = inject(CustomerEventService);
  private readonly profileService = inject(CustomerProfileService);
  readonly events = this.eventService.events;
  readonly profile = this.profileService.profile;
  readonly routeId = signal('1');
  readonly selectedTicket = signal('');
  readonly ticketCount = signal(1);
  readonly bookingComplete = signal(false);
  readonly formatPrice = formatCustomerPrice;
  readonly currentEvent = computed(() => this.events.find(event => event.id === Number(this.routeId())) ?? this.events[0]);
  readonly currentTicket = computed(() => this.currentEvent().tickets.find(ticket => ticket.name === this.selectedTicket()) ?? this.currentEvent().tickets[0]);
  readonly totalPrice = computed(() => this.currentTicket().price * this.ticketCount());

  constructor() {
    this.route.paramMap.subscribe(params => {
      this.routeId.set(params.get('id') ?? '1');
      this.bookingComplete.set(false);
      this.ticketCount.set(1);
    });
    this.route.queryParamMap.subscribe(params => this.selectedTicket.set(params.get('ticket') ?? ''));
  }

  adjustCount(delta: number): void { this.ticketCount.update(count => Math.min(6, Math.max(1, count + delta))); }
  completeBooking(): void { this.bookingComplete.set(true); }
}
