import { computed, Injectable, signal } from '@angular/core';
import { CustomerNotification } from '../models/customer.models';

@Injectable({ providedIn: 'root' })
export class CustomerNotificationService {
  readonly notifications = signal<CustomerNotification[]>([{ id: 1, type: 'success', icon: '✓', title: 'Đặt vé thành công', text: 'Bạn đã đặt 2 vé ưu tiên cho Saigon Rooftop Sessions.', time: '5 phút trước', date: 'Hôm nay · 14:32', unread: true, link: '/bookings/EV-2026-10482' },
    { id: 2, type: 'refund', icon: '↻', title: 'Hoàn vé đang được xử lý', text: 'Yêu cầu hoàn vé của bạn đã được tiếp nhận. Chúng tôi sẽ cập nhật khi hoàn tất.', time: 'Hôm qua', date: 'Hôm qua · 09:10', unread: true, link: '/bookings/EV-2026-08726' },
    { id: 3, type: 'cancelled', icon: '!', title: 'Sự kiện đã bị hủy', text: 'Design Futures Vietnam đã thông báo hủy. Bạn có thể theo dõi trạng thái hoàn tiền tại đây.', time: '2 ngày trước', date: '21 tháng 10 · 16:45', unread: false, link: '/bookings/EV-2026-08726' },
    { id: 4, type: 'failed', icon: '×', title: 'Thanh toán chưa thành công', text: 'Giao dịch đặt vé Taste of Saigon chưa hoàn tất. Vui lòng thử lại nếu bạn vẫn muốn tham dự.', time: '4 ngày trước', date: '19 tháng 10 · 11:06', unread: false, link: '/events/3' },
    { id: 5, type: 'refund-done', icon: '✓', title: 'Đã hoàn tiền thành công', text: 'Khoản hoàn 490.000đ đã được chuyển về phương thức thanh toán ban đầu.', time: '1 tuần trước', date: '16 tháng 10 · 15:20', unread: false, link: '/bookings/EV-2026-08726' },]);
  readonly unreadCount = computed(() => this.notifications().filter(item => item.unread).length);

  markAllRead(): void {
    this.notifications.update(items => items.map(item => ({ ...item, unread: false })));
  }
}
