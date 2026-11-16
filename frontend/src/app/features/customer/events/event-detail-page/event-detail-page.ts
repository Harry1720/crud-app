import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CustomerEventService } from '../../data-access/customer-event.service';
import { formatCustomerPrice } from '../../shared/customer-format';

@Component({
  selector: 'app-event-detail-page',
  imports: [CommonModule, RouterLink],
  templateUrl: './event-detail-page.html',
})
export class EventDetailPage {
  private readonly route = inject(ActivatedRoute);
  private readonly eventService = inject(CustomerEventService);
  readonly events = this.eventService.events;
  readonly routeId = signal('1');
  readonly selectedTicket = signal('');
  readonly formatPrice = formatCustomerPrice;
  readonly currentEvent = computed(() => this.events.find(event => event.id === Number(this.routeId())) ?? this.events[0]);
  readonly currentTicket = computed(() => this.currentEvent().tickets.find(ticket => ticket.name === this.selectedTicket()) ?? this.currentEvent().tickets[0]);

  constructor() {
    this.route.paramMap.subscribe(params => {
      this.routeId.set(params.get('id') ?? '1');
      this.selectedTicket.set('');
    });
  }

  selectTicket(name: string): void { this.selectedTicket.set(name); }
}
