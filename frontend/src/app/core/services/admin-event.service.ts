import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { ApiResponse } from '../models';
import { AdminEvent, AdminEventStatus } from '../models';

export type { AdminEvent, AdminEventStatus } from '../models';
interface EventDto {
  id: string; title: string; description: string; categoryName: string; location: string;
  capacity: number; bannerImageUrl: string | null; startDatetime: string; status: AdminEventStatus; cancelReason?: string;
}

@Injectable({ providedIn: 'root' })
export class AdminEventService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = 'http://localhost:8080/api/admin/events';
  readonly events = signal<AdminEvent[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');

  loadEvents(): void {
    this.loading.set(true); this.error.set('');
    this.http.get<ApiResponse<EventDto[]>>(this.apiUrl).subscribe({
      next: response => { this.events.set((response.result ?? []).map(event => this.mapEvent(event))); this.loading.set(false); },
      error: () => { this.error.set('Không tải được danh sách sự kiện.'); this.loading.set(false); },
    });
  }
  loadEvent(id: string) {
    return this.http.get<ApiResponse<EventDto>>(`${this.apiUrl}/${id}`);
  }
  mapEvent(event: EventDto): AdminEvent {
    return {
      id: event.id, title: event.title, category: event.categoryName || 'Chưa phân loại',
      date: new Intl.DateTimeFormat('vi-VN', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(event.startDatetime)),
      venue: event.location, status: event.status, capacity: event.capacity,
      image: event.bannerImageUrl || '/event-placeholder.svg', description: event.description || '', reason: event.cancelReason,
    };
  }
}
