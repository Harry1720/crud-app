import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CustomerNotificationService } from '../../data-access/customer-notification.service';
import { CustomerProfileService } from '../../data-access/customer-profile.service';
import { CustomerAccountNavigation } from '../../shared/customer-account-navigation';

@Component({
  selector: 'app-notification-list-page',
  imports: [CommonModule, RouterLink, CustomerAccountNavigation],
  templateUrl: './notification-list-page.html',
})
export class NotificationListPage {
  private readonly notificationService = inject(CustomerNotificationService);
  readonly notifications = this.notificationService.notifications;
  readonly unreadNotifications = this.notificationService.unreadCount;
  readonly profile = inject(CustomerProfileService).profile;

  markNotificationsRead(): void { this.notificationService.markAllRead(); }
}
