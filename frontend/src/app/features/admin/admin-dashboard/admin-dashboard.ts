import { CommonModule } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminEvent, AdminEventService } from '../../../core/services/admin-event.service';

@Component({
  selector: 'app-admin-dashboard',
  imports: [CommonModule, RouterLink],
  templateUrl: './admin-dashboard.html',
})
export class AdminDashboard {
  private readonly eventService = inject(AdminEventService);
  readonly events = this.eventService.events;
  readonly totalRevenue = computed(() => this.events()
    .filter(event => event.status !== 'CANCELLED')
    .reduce((sum, event) => sum + event.revenue, 0));

  formatPrice(value: number): string { return `${new Intl.NumberFormat('vi-VN').format(value)}đ`; }
  statusLabel(status: AdminEvent['status']): string {
    return ({ PUBLISHED: 'Đang diễn ra', CANCELLED: 'Đã hủy', COMPLETED: 'Đã kết thúc' })[status];
  }
}
