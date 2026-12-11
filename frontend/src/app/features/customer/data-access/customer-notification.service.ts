import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { ApiResponse } from '../../../core/models';
import { CustomerNotification } from '../models/customer.models';
import { environment } from '../../../../environments/environment';

interface NotificationDto {
  id: string;
  type: string;
  title: string;
  content: string;
  refType: string | null;
  refId: string | null;
  read: boolean;
  createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class CustomerNotificationService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/notifications`;
  readonly notifications = signal<CustomerNotification[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');
  readonly unreadCount = computed(() => this.notifications().filter(item => item.unread).length);

  loadNotifications(): void {
    this.loading.set(true);
    this.error.set('');
    this.http.get<ApiResponse<NotificationDto[]>>(this.apiUrl).subscribe({
      next: response => {
        this.notifications.set((response.result ?? []).map(item => this.mapDto(item)));
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Không tải được danh sách thông báo.');
        this.loading.set(false);
      },
    });
  }

  markRead(id: string): void {
    const target = this.notifications().find(item => item.id === id);
    if (!target || !target.unread) return;
    this.http.patch<ApiResponse<NotificationDto>>(`${this.apiUrl}/${id}/read`, {}).subscribe({
      next: () => {
        this.notifications.update(items => items.map(item => (item.id === id ? { ...item, unread: false } : item)));
      },
    });
  }

  markAllRead(): void {
    this.http.patch<ApiResponse<number>>(`${this.apiUrl}/read-all`, {}).subscribe({
      next: () => {
        this.notifications.update(items => items.map(item => ({ ...item, unread: false })));
      },
    });
  }

  private mapDto(item: NotificationDto): CustomerNotification {
    const created = new Date(item.createdAt);
    const visual = this.visualForType(item.type);
    return {
      id: item.id,
      type: visual.type,
      icon: visual.icon,
      title: item.title,
      text: item.content,
      time: this.relativeTime(created),
      date: new Intl.DateTimeFormat('vi-VN', { dateStyle: 'medium', timeStyle: 'short' }).format(created),
      unread: !item.read,
      link: this.linkForRef(item.refType, item.refId),
    };
  }

  private visualForType(type: string): { type: string; icon: string } {
    if (type.includes('REJECT') || type.includes('EXPIRED')) return { type: 'failed', icon: '×' };
    if (type.includes('CANCEL')) return { type: 'cancelled', icon: '!' };
    if (type === 'REFUND_COMPLETED') return { type: 'refund-done', icon: '✓' };
    if (type.includes('REFUND')) return { type: 'refund', icon: '↻' };
    return { type: 'success', icon: '✓' };
  }

  private linkForRef(refType: string | null, refId: string | null): string {
    if (!refId) return '/notifications';
    if (refType === 'BOOKING') return `/bookings/${refId}`;
    if (refType === 'EVENT') return `/events/${refId}`;
    return '/notifications';
  }

  private relativeTime(date: Date): string {
    const diffMinutes = Math.max(0, Math.floor((Date.now() - date.getTime()) / 60000));
    if (diffMinutes < 1) return 'Vừa xong';
    if (diffMinutes < 60) return `${diffMinutes} phút trước`;
    const diffHours = Math.floor(diffMinutes / 60);
    if (diffHours < 24) return `${diffHours} giờ trước`;
    const diffDays = Math.floor(diffHours / 24);
    return `${diffDays} ngày trước`;
  }
}
