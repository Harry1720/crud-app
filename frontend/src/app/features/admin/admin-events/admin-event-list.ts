import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminEvent, AdminEventService } from '../../../core/services/admin-event.service';

@Component({
  selector: 'app-admin-event-list',
  imports: [CommonModule, RouterLink],
  templateUrl: './admin-event-list.html',
})
export class AdminEventList {
  private readonly eventService = inject(AdminEventService);
  readonly events = this.eventService.events;
  readonly search = signal('');
  readonly eventStatusFilter = signal('ALL');
  readonly cancelTarget = signal<AdminEvent | null>(null);
  readonly cancelReason = signal('');
  readonly cancelError = signal('');
  readonly toast = signal('');

  readonly filteredEvents = computed(() => {
    const keyword = this.search().trim().toLocaleLowerCase('vi');
    return this.events().filter(event => {
      const matchesQuery = !keyword || `${event.title} ${event.category} ${event.venue}`.toLocaleLowerCase('vi').includes(keyword);
      return matchesQuery && (this.eventStatusFilter() === 'ALL' || event.status === this.eventStatusFilter());
    });
  });
  readonly publishedEvents = computed(() => this.events().filter(event => event.status === 'PUBLISHED').length);
  readonly completedEvents = computed(() => this.events().filter(event => event.status === 'COMPLETED').length);
  readonly cancelledEvents = computed(() => this.events().filter(event => event.status === 'CANCELLED').length);

  formatPrice(value: number): string { return `${new Intl.NumberFormat('vi-VN').format(value)}đ`; }
  statusLabel(status: AdminEvent['status']): string {
    return ({ PUBLISHED: 'Đang diễn ra', CANCELLED: 'Đã hủy', COMPLETED: 'Đã kết thúc' })[status];
  }
  requestCancel(event: AdminEvent): void { this.cancelTarget.set(event); this.cancelReason.set(''); this.cancelError.set(''); }
  cancelEvent(): void {
    if (!this.cancelReason().trim()) { this.cancelError.set('Vui lòng nhập lý do hủy sự kiện.'); return; }
    const target = this.cancelTarget();
    if (!target) return;
    this.eventService.cancelEvent(target.id, this.cancelReason().trim());
    this.cancelTarget.set(null);
    this.showToast('Đã cập nhật trạng thái hủy trong giao diện demo.');
  }
  showToast(message: string): void { this.toast.set(message); setTimeout(() => this.toast.set(''), 2600); }
}
