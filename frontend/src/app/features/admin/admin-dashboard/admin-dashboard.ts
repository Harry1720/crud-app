import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminEvent, AdminEventStatus } from '../../../core/models';
import { AdminEventService } from '../../../core/services/admin-event.service';
import { AdminReportService, DashboardSummary, RevenueOverview } from '../../../core/services/admin-report.service';
import { signal } from '@angular/core';

@Component({ selector: 'app-admin-dashboard', imports: [CommonModule, RouterLink], templateUrl: './admin-dashboard.html' })
export class AdminDashboard implements OnInit {
  private readonly eventService = inject(AdminEventService);
  private readonly reportService = inject(AdminReportService);
  readonly events = this.eventService.events;
  readonly loading = this.eventService.loading;
  readonly publishedCount = computed(() => this.events().filter(event => event.status === 'PUBLISHED').length);
  readonly pendingCount = computed(() => this.events().filter(event => event.status === 'PENDING_APPROVAL').length);
  readonly summary = signal<DashboardSummary | null>(null);
  readonly revenue = signal<RevenueOverview | null>(null);
  readonly reportError = signal('');
  readonly formatPrice = (value: number) => `${new Intl.NumberFormat('vi-VN').format(value)}đ`;
  ngOnInit(): void {
    this.eventService.loadEvents();
    this.reportService.getSummary().subscribe({
      next: response => this.summary.set(response.result ?? null),
      error: () => this.reportError.set('Không tải được thống kê dashboard.'),
    });
    this.reportService.getRevenue().subscribe({
      next: response => this.revenue.set(response.result ?? null),
      error: () => this.reportError.set('Không tải được thống kê doanh thu.'),
    });
  }
  statusLabel(status: AdminEventStatus): string {
    return ({ DRAFT: 'Bản nháp', PENDING_APPROVAL: 'Chờ duyệt', PUBLISHED: 'Đã xuất bản', REJECTED: 'Bị từ chối', CANCELLED: 'Đã hủy', COMPLETED: 'Đã kết thúc' })[status];
  }
}
