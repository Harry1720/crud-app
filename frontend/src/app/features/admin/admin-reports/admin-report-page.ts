import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { AdminReportService, BookingReportRow, EventReportRow } from '../../../core/services/admin-report.service';

@Component({
  selector: 'app-admin-report-page',
  imports: [CommonModule],
  templateUrl: './admin-report-page.html',
})
export class AdminReportPage implements OnInit {
  private readonly reports = inject(AdminReportService);
  readonly kind = signal<'events' | 'bookings'>('events');
  readonly status = signal('ALL');
  readonly events = signal<EventReportRow[]>([]);
  readonly bookings = signal<BookingReportRow[]>([]);
  readonly loading = signal(false);
  readonly downloading = signal(false);
  readonly error = signal('');

  ngOnInit(): void { this.load(); }

  setKind(kind: 'events' | 'bookings'): void {
    this.kind.set(kind);
    this.status.set('ALL');
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    const request = this.reports.getReport(this.kind(), this.status());
    request.subscribe({
      next: response => {
        if (this.kind() === 'events') this.events.set((response.result ?? []) as EventReportRow[]);
        else this.bookings.set((response.result ?? []) as BookingReportRow[]);
        this.loading.set(false);
      },
      error: err => { this.error.set(err.error?.message || 'Không tải được báo cáo.'); this.loading.set(false); },
    });
  }

  downloadCsv(): void {
    if (this.downloading()) return;
    this.downloading.set(true);
    this.reports.downloadCsv(this.kind(), this.status()).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `${this.kind()}-report.csv`;
        link.click();
        URL.revokeObjectURL(url);
        this.downloading.set(false);
      },
      error: () => { this.error.set('Không tải được file CSV.'); this.downloading.set(false); },
    });
  }

  formatPrice(value: number): string { return `${new Intl.NumberFormat('vi-VN').format(value)}đ`; }
}
