import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
  BookingDetailDto,
  CustomerBookingService,
  IssuedTicketDto,
  RefundRequestDto,
} from '../../data-access/customer-booking.service';
import { formatCustomerPrice } from '../../shared/customer-format';
import { UiFeedbackService } from '../../../../core/services/ui-feedback.service';

@Component({
  selector: 'app-booking-detail-page',
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './booking-detail-page.html',
})
export class BookingDetailPage {
  private readonly route = inject(ActivatedRoute);
  private readonly bookingService = inject(CustomerBookingService);
  private readonly feedback = inject(UiFeedbackService);
  readonly booking = signal<BookingDetailDto | null>(null);
  readonly issuedTickets = signal<IssuedTicketDto[]>([]);
  readonly refund = signal<RefundRequestDto | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly actionMessage = signal('');
  readonly actionError = signal('');
  readonly processing = signal(false);
  readonly selectedPaymentMethod = signal<'BANK_TRANSFER' | 'CREDIT_CARD' | 'E_WALLET' | 'MOCK'>('BANK_TRANSFER');
  readonly showRefundForm = signal(false);
  readonly refundReason = signal('');
  readonly formatPrice = formatCustomerPrice;
  readonly statusLabel = computed(() => {
    const b = this.booking();
    return b ? this.bookingService.statusLabel(b.status) : '';
  });
  readonly statusClass = computed(() => {
    const status = this.booking()?.status;
    if (status === 'CANCELLED' || status === 'REFUNDED') return 'cancelled';
    if (status === 'COMPLETED') return 'completed';
    return 'upcoming';
  });
  readonly totalQuantity = computed(() =>
    (this.booking()?.items ?? []).reduce((sum, item) => sum + item.quantity, 0),
  );

  constructor() {
    this.route.paramMap.subscribe(params => {
      const id = params.get('id');
      if (id) this.loadAll(id);
    });
  }

  private loadAll(bookingId: string): void {
    this.loading.set(true);
    this.error.set('');
    this.bookingService.getBookingDetail(bookingId).subscribe({
      next: res => {
        this.booking.set(res.result ?? null);
        this.loading.set(false);
        this.loadTickets(bookingId);
        this.loadRefund(bookingId);
      },
      error: err => {
        this.error.set(err.error?.message || 'Không tìm thấy đơn đặt vé trong tài khoản của bạn.');
        this.loading.set(false);
      },
    });
  }

  private loadTickets(bookingId: string): void {
    this.bookingService.getBookingTickets(bookingId).subscribe({
      next: res => this.issuedTickets.set(res.result ?? []),
      error: () => this.issuedTickets.set([]),
    });
  }

  private loadRefund(bookingId: string): void {
    this.bookingService.getMyRefunds().subscribe({
      next: res => {
        const match = (res.result ?? []).find(r => r.bookingId === bookingId) ?? null;
        this.refund.set(match);
      },
      error: () => this.refund.set(null),
    });
  }

  payNow(): void {
    const b = this.booking();
    if (!b || this.processing()) return;
    this.processing.set(true);
    this.actionError.set('');
    this.actionMessage.set('');
    this.bookingService.payBooking(b.id, this.selectedPaymentMethod()).subscribe({
      next: res => {
        if (res.result) this.booking.set(res.result);
        this.loadTickets(b.id);
        this.actionMessage.set('Thanh toán thành công! Vé điện tử đã được phát hành.');
        this.processing.set(false);
      },
      error: err => {
        this.actionError.set(err.error?.message || 'Không thể thanh toán đơn đặt vé.');
        this.loadAll(b.id);
        this.processing.set(false);
      },
    });
  }

  async cancelPending(): Promise<void> {
    const b = this.booking();
    if (!b || this.processing()) return;
    const input = await this.feedback.openDialog({
      title: 'Hủy đơn đặt vé', message: 'Bạn có thể ghi lý do hủy để chúng tôi cải thiện dịch vụ.', confirmLabel: 'Hủy đơn', danger: true,
      fields: [{ name: 'reason', label: 'Lý do hủy (không bắt buộc)', type: 'textarea', maxLength: 1000 }],
    });
    if (!input?.confirmed) return;
    const reason = input.values['reason'] ?? '';
    this.processing.set(true);
    this.actionError.set('');
    this.actionMessage.set('');
    this.bookingService.cancelBooking(b.id, reason).subscribe({
      next: res => {
        if (res.result) this.booking.set(res.result);
        this.actionMessage.set('Đã hủy đơn đặt vé và giải phóng vé đang giữ.');
        this.feedback.notify('Đã hủy đơn đặt vé.');
        this.processing.set(false);
      },
      error: err => {
        this.actionError.set(err.error?.message || 'Không thể hủy đơn đặt vé.');
        this.feedback.notify(this.actionError(), 'error');
        this.processing.set(false);
      },
    });
  }

  submitRefundRequest(): void {
    const b = this.booking();
    const reason = this.refundReason().trim();
    if (!b || this.processing()) return;
    if (!reason) {
      this.actionError.set('Vui lòng nhập lý do yêu cầu hoàn vé.');
      return;
    }
    this.processing.set(true);
    this.actionError.set('');
    this.actionMessage.set('');
    this.bookingService.requestRefund(b.id, reason).subscribe({
      next: res => {
        if (res.result) this.refund.set(res.result);
        this.showRefundForm.set(false);
        this.refundReason.set('');
        this.loadAll(b.id);
        this.actionMessage.set('Đã gửi yêu cầu hoàn vé vào quy trình xét duyệt (Checker → Admin).');
        this.processing.set(false);
      },
      error: err => {
        this.actionError.set(err.error?.message || 'Không gửi được yêu cầu hoàn vé.');
        this.processing.set(false);
      },
    });
  }

  refundStatusLabel(status: RefundRequestDto['status']): string {
    return ({
      PENDING_REVIEW: 'Chờ Checker kiểm tra (Bước 1)',
      PENDING_ACCOUNTING: 'Chờ Admin kế toán duyệt (Bước 2)',
      REFUNDED: 'Đã hoàn tiền',
      REJECTED: 'Đã từ chối hoàn vé',
    })[status];
  }

  printTicket(): void { window.print(); }
}
