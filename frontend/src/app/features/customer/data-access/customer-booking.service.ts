import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { ApiResponse } from '../../../core/models';
import { CustomerBooking, CustomerEvent } from '../models/customer.models';

interface BookingDto {
  id: string; bookingCode: string; eventId: string; eventTitle: string; eventLocation: string;
  eventBannerImageUrl: string | null; eventStartDatetime: string; status: string;
  items: { ticketName: string; quantity: number }[];
}

@Injectable({ providedIn: 'root' })
export class CustomerBookingService {
  private readonly http = inject(HttpClient);
  readonly bookings = signal<CustomerBooking[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');
  loadMyBookings(): void {
    this.loading.set(true); this.error.set('');
    this.http.get<ApiResponse<BookingDto[]>>('http://localhost:8080/api/bookings/my-bookings').subscribe({
      next: response => {
        this.bookings.set((response.result ?? []).map(booking => {
          const date = new Date(booking.eventStartDatetime);
          const event: CustomerEvent = {
            id: booking.eventId, title: booking.eventTitle, category: 'Sự kiện',
            date: new Intl.DateTimeFormat('vi-VN', { dateStyle: 'full', timeStyle: 'short' }).format(date),
            dateValue: booking.eventStartDatetime.slice(0, 10), venue: booking.eventLocation,
            city: booking.eventLocation, price: null,
            image: booking.eventBannerImageUrl || '/event-placeholder.svg',
            description: '', tickets: [],
          };
          const status = this.statusLabel(booking.status);
          return { id: booking.id, event, ticket: booking.items?.map(item => item.ticketName).join(', ') || 'Vé sự kiện',
            quantity: booking.items?.reduce((sum, item) => sum + item.quantity, 0) || 0,
            status, statusClass: booking.status === 'CANCELLED' || booking.status === 'REFUNDED' ? 'cancelled' : booking.status === 'COMPLETED' ? 'completed' : 'upcoming' };
        }));
        this.loading.set(false);
      },
      error: () => { this.error.set('Không tải được vé của bạn. Vui lòng đăng nhập lại hoặc thử lại sau.'); this.loading.set(false); },
    });
  }
  private statusLabel(status: string): string {
    const labels: Record<string, string> = { PENDING: 'Chờ thanh toán', CONFIRMED: 'Đã xác nhận', COMPLETED: 'Đã hoàn thành', CANCELLED: 'Đã hủy', REFUND_PENDING: 'Đang hoàn tiền', REFUNDED: 'Đã hoàn tiền' };
    return labels[status] ?? status;
  }
}
