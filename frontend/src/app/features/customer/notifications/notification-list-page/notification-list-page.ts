import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CustomerNotificationService } from '../../data-access/customer-notification.service';
import { CustomerProfileService } from '../../data-access/customer-profile.service';
import { CustomerAccountNavigation } from '../../shared/customer-account-navigation';

@Component({
  selector: 'app-notification-list-page',
  imports: [CommonModule, RouterLink, CustomerAccountNavigation],
  templateUrl: './notification-list-page.html',
})
export class NotificationListPage implements OnInit {
  private readonly notificationService = inject(CustomerNotificationService);
  readonly notifications = this.notificationService.notifications;
  readonly unreadNotifications = this.notificationService.unreadCount;
  readonly loading = this.notificationService.loading;
  readonly error = this.notificationService.error;
  readonly profile = inject(CustomerProfileService).profile;
  readonly filterMode = signal<'all' | 'unread'>('all');
  readonly visibleNotifications = computed(() =>
    this.filterMode() === 'unread'
      ? this.notifications().filter(item => item.unread)
      : this.notifications(),
  );

  ngOnInit(): void {
    this.notificationService.loadNotifications();
  }

  markRead(id: string): void { this.notificationService.markRead(id); }
  markNotificationsRead(): void { this.notificationService.markAllRead(); }
}
