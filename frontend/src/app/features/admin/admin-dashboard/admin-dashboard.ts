import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminEvent, AdminEventStatus } from '../../../core/models';
import { AdminEventService } from '../../../core/services/admin-event.service';

@Component({ selector: 'app-admin-dashboard', imports: [CommonModule, RouterLink], templateUrl: './admin-dashboard.html' })
export class AdminDashboard implements OnInit {
  private readonly eventService = inject(AdminEventService);
  readonly events = this.eventService.events;
  readonly loading = this.eventService.loading;
  readonly publishedCount = computed(() => this.events().filter(event => event.status === 'PUBLISHED').length);
  readonly pendingCount = computed(() => this.events().filter(event => event.status === 'PENDING_APPROVAL').length);
  ngOnInit(): void { this.eventService.loadEvents(); }
  statusLabel(status: AdminEventStatus): string {
    return ({ DRAFT: 'Bản nháp', PENDING_APPROVAL: 'Chờ duyệt', PUBLISHED: 'Đã xuất bản', REJECTED: 'Bị từ chối', CANCELLED: 'Đã hủy', COMPLETED: 'Đã kết thúc' })[status];
  }
}
