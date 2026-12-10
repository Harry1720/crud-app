import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiResponse } from '../../../core/models';
import { AdminEvent, AdminEventService } from '../../../core/services/admin-event.service';

interface TicketDto { ticketID: string; ticketName: string; price: number; quantityTotal: number; quantitySold: number; quantityHeld: number; }
interface AdminEventView extends AdminEvent { tickets: TicketDto[]; }

@Component({ selector: 'app-admin-event-detail', imports: [CommonModule, RouterLink], templateUrl: './admin-event-detail.html' })
export class AdminEventDetail {
  private readonly route = inject(ActivatedRoute);
  private readonly http = inject(HttpClient);
  private readonly eventService = inject(AdminEventService);
  readonly currentEvent = signal<AdminEventView | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');

  constructor() {
    this.route.paramMap.subscribe(params => {
      const id = params.get('id');
      if (!id) return;
      this.loading.set(true); this.error.set('');
      this.eventService.loadEvent(id).subscribe({
        next: response => {
          const event = response.result;
          if (!event) { this.error.set('Không tìm thấy sự kiện.'); this.loading.set(false); return; }
          this.http.get<TicketDto[]>(`http://localhost:8080/api/ticket/manage/${id}/ticket`).subscribe({
            next: tickets => { this.currentEvent.set({ ...this.eventService.mapEvent(event), tickets }); this.loading.set(false); },
            error: () => { this.currentEvent.set({ ...this.eventService.mapEvent(event), tickets: [] }); this.loading.set(false); },
          });
        },
        error: () => { this.error.set('Không tải được thông tin sự kiện.'); this.loading.set(false); },
      });
    });
  }
  statusLabel(status: AdminEvent['status']): string {
    return ({ DRAFT: 'Bản nháp', PENDING_APPROVAL: 'Chờ duyệt', PUBLISHED: 'Đã xuất bản', REJECTED: 'Bị từ chối', CANCELLED: 'Đã hủy', COMPLETED: 'Đã kết thúc' })[status];
  }
  formatPrice(value: number): string { return `${new Intl.NumberFormat('vi-VN').format(value)}đ`; }
}
