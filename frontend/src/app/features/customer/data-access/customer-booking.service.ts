import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { ApiResponse } from '../../../core/models';
import { CustomerBooking, CustomerEvent } from '../models/customer.models';
import { environment } from '../../../../environments/environment';

export interface BookingItemDto {
  id: string;
  ticketId: string;
  ticketName: string;
  quantity: number;
  unitPrice: number;
  subtotal: number;
}

export interface BookingDetailDto {
  id: string;
  bookingCode: string;
  eventId: string;
  eventTitle: string;
  eventLocation: string;
  eventBannerImageUrl: string | null;
  eventStartDatetime: string;
  eventEndDatetime: string | null;
  totalAmount: number;
  status: string;
  cancelReason: string | null;
  paymentMethod: string | null;
  paidAt: string | null;
  expiresAt: string;
  createdAt: string;
  items: BookingItemDto[];
}

export interface IssuedTicketDto {
  id: string;
  ticketCode: string;
  ticketName: string;
  unitPrice: number;
  status: string;
  createdAt: string;
}

export interface RefundRequestDto {
  id: string;
  bookingId: string;
  bookingCode: string;
  eventTitle: string;
  reason: string;
  refundAmount: number;
  status: 'PENDING_REVIEW' | 'PENDING_ACCOUNTING' | 'REFUNDED' | 'REJECTED';
  reviewedByName: string | null;
  reviewedAt: string | null;
  reviewedComment: string | null;
  accountingByName: string | null;
  accountingAt: string | null;
  accountingComment: string | null;
  rejectionReason: string | null;
  createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class CustomerBookingService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;
  readonly bookings = signal<CustomerBooking[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');

  loadMyBookings(): void {
    this.loading.set(true);
    this.error.set('');
    this.http.get<ApiResponse<BookingDetailDto[]>>(`${this.baseUrl}/bookings/my-bookings`).subscribe({
      next: response => {
        this.bookings.set((response.result ?? []).map(booking => this.mapBooking(booking)));
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Không tải được vé của bạn. Vui lòng đăng nhập lại hoặc thử lại sau.');
        this.loading.set(false);
      },
    });
  }

  getBookingDetail(bookingId: string) {
    return this.http.get<ApiResponse<BookingDetailDto>>(`${this.baseUrl}/bookings/${bookingId}`);
  }

  getBookingTickets(bookingId: string) {
    return this.http.get<ApiResponse<IssuedTicketDto[]>>(`${this.baseUrl}/bookings/${bookingId}/tickets`);
  }

  payBooking(bookingId: string, paymentMethod: string) {
    return this.http.post<ApiResponse<BookingDetailDto>>(`${this.baseUrl}/bookings/${bookingId}/pay`, {
      paymentMethod,
    });
  }

  cancelBooking(bookingId: string, reason?: string) {
    return this.http.post<ApiResponse<BookingDetailDto>>(`${this.baseUrl}/bookings/${bookingId}/cancel`, {
      reason: reason || null,
    });
  }

  requestRefund(bookingId: string, reason: string) {
    return this.http.post<ApiResponse<RefundRequestDto>>(
      `${this.baseUrl}/bookings/${bookingId}/refund-request`,
      { reason },
    );
  }

  getMyRefunds() {
    return this.http.get<ApiResponse<RefundRequestDto[]>>(`${this.baseUrl}/refunds/my`);
  }

  private mapBooking(booking: BookingDetailDto): CustomerBooking {
    const date = new Date(booking.eventStartDatetime);
    const event: CustomerEvent = {
      id: booking.eventId,
      title: booking.eventTitle,
      category: 'Sự kiện',
      date: new Intl.DateTimeFormat('vi-VN', { dateStyle: 'full', timeStyle: 'short' }).format(date),
      dateValue: booking.eventStartDatetime.slice(0, 10),
      venue: booking.eventLocation,
      city: booking.eventLocation,
      price: null,
      image: booking.eventBannerImageUrl || '/event-placeholder.svg',
      description: '',
      tickets: [],
    };
    return {
      id: booking.id,
      bookingCode: booking.bookingCode,
      rawStatus: booking.status,
      totalAmount: booking.totalAmount,
      expiresAt: booking.expiresAt,
      paidAt: booking.paidAt,
      paymentMethod: booking.paymentMethod,
      cancelReason: booking.cancelReason,
      event,
      ticket: booking.items?.map(item => item.ticketName).join(', ') || 'Vé sự kiện',
      quantity: booking.items?.reduce((sum, item) => sum + item.quantity, 0) || 0,
      status: this.statusLabel(booking.status),
      statusClass:
        booking.status === 'CANCELLED' || booking.status === 'REFUNDED'
          ? 'cancelled'
          : booking.status === 'COMPLETED'
            ? 'completed'
            : 'upcoming',
    };
  }

  statusLabel(status: string): string {
    const labels: Record<string, string> = {
      PENDING: 'Chờ thanh toán',
      CONFIRMED: 'Đã xác nhận',
      COMPLETED: 'Đã hoàn thành',
      CANCELLED: 'Đã hủy',
      REFUND_PENDING: 'Đang hoàn vé',
      REFUNDED: 'Đã hoàn tiền',
    };
    return labels[status] ?? status;
  }
}
