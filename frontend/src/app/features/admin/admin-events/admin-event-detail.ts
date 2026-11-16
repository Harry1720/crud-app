import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AdminEvent, AdminEventService } from '../../../core/services/admin-event.service';

@Component({
  selector: 'app-admin-event-detail',
  imports: [CommonModule, RouterLink],
  templateUrl: './admin-event-detail.html',
})
export class AdminEventDetail {
  private readonly route = inject(ActivatedRoute);
  private readonly eventService = inject(AdminEventService);
  readonly events = this.eventService.events;
  readonly routeId = signal('1');
  readonly cancelTarget = signal<AdminEvent | null>(null);
  readonly cancelReason = signal('');
  readonly cancelError = signal('');
  readonly toast = signal('');
  readonly currentEvent = computed(() => this.events().find(event => event.id === Number(this.routeId())) ?? this.events()[0]);

  constructor() {
    this.route.paramMap.subscribe(params => this.routeId.set(params.get('id') ?? '1'));
  }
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
