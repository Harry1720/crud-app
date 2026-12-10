import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminEvent, AdminEventService } from '../../../core/services/admin-event.service';

@Component({ selector: 'app-admin-event-list', imports: [CommonModule, RouterLink], templateUrl: './admin-event-list.html' })
export class AdminEventList implements OnInit {
  private readonly eventService = inject(AdminEventService);
  readonly events = this.eventService.events;
  readonly loading = this.eventService.loading;
  readonly error = this.eventService.error;
  readonly search = signal('');
  readonly eventStatusFilter = signal('ALL');
  readonly filteredEvents = computed(() => {
    const keyword = this.search().trim().toLocaleLowerCase('vi');
    return this.events().filter(event => {
      const matches = !keyword || `${event.title} ${event.category} ${event.venue}`.toLocaleLowerCase('vi').includes(keyword);
      return matches && (this.eventStatusFilter() === 'ALL' || event.status === this.eventStatusFilter());
    });
  });
  readonly publishedEvents = computed(() => this.events().filter(event => event.status === 'PUBLISHED').length);
  readonly completedEvents = computed(() => this.events().filter(event => event.status === 'COMPLETED').length);
  readonly cancelledEvents = computed(() => this.events().filter(event => event.status === 'CANCELLED').length);
  ngOnInit(): void { this.eventService.loadEvents(); }
  retry(): void { this.eventService.loadEvents(); }
  statusLabel(status: AdminEvent['status']): string {
    return ({ DRAFT: 'Bản nháp', PENDING_APPROVAL: 'Chờ duyệt', PUBLISHED: 'Đã xuất bản', REJECTED: 'Bị từ chối', CANCELLED: 'Đã hủy', COMPLETED: 'Đã kết thúc' })[status];
  }
}
