import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { ApiResponse } from '../../../core/models';
import { CustomerEvent } from '../models/customer.models';

interface EventDto {
  id: string; title: string; description: string; categoryName: string; location: string;
  bannerImageUrl: string | null; startDatetime: string; endDatetime: string; status: string;
}
interface TicketDto {
  ticketID: string; ticketName: string; price: number; quantityTotal: number;
  quantitySold: number; quantityHeld: number; status: string;
}

@Injectable({ providedIn: 'root' })
export class CustomerEventService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = 'http://localhost:8080/api';
  readonly events = signal<CustomerEvent[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');

  loadEvents(): void {
    if (this.loading()) return;
    this.loading.set(true);
    this.error.set('');
    this.http.get<ApiResponse<EventDto[]>>(`${this.baseUrl}/public/events`).subscribe({
      next: response => { this.events.set((response.result ?? []).map(event => this.mapEvent(event))); this.loading.set(false); },
      error: () => { this.error.set('Không tải được sự kiện. Vui lòng thử lại.'); this.loading.set(false); },
    });
  }

  getEvent(id: string) { return this.http.get<ApiResponse<EventDto>>(`${this.baseUrl}/public/events/${id}`); }
  getTickets(id: string) { return this.http.get<TicketDto[]>(`${this.baseUrl}/ticket/${id}/ticket`); }

  mapEvent(event: EventDto, tickets: TicketDto[] = []): CustomerEvent {
    const date = new Date(event.startDatetime);
    const formatter = new Intl.DateTimeFormat('vi-VN', { weekday: 'long', day: 'numeric', month: 'long', hour: '2-digit', minute: '2-digit' });
    const ticketItems = tickets.filter(ticket => ticket.status === 'ACTIVE').map(ticket => ({
      name: ticket.ticketName, description: '', price: ticket.price,
      remaining: Math.max(0, ticket.quantityTotal - ticket.quantitySold - ticket.quantityHeld),
    }));
    return {
      id: event.id, title: event.title, category: event.categoryName || 'Sự kiện',
      date: formatter.format(date), dateValue: event.startDatetime.slice(0, 10),
      venue: event.location, city: event.location,
      price: ticketItems.length ? Math.min(...ticketItems.map(ticket => ticket.price)) : null,
      image: event.bannerImageUrl || '/event-placeholder.svg',
      description: event.description || '', tickets: ticketItems,
    };
  }
}
