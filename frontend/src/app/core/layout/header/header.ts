import { Component, HostListener, inject, OnDestroy, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { CustomerNotificationService } from '../../../features/customer/data-access/customer-notification.service';
import { OAuthService } from 'angular-oauth2-oidc';
import { Subscription } from 'rxjs';

@Component({
  imports: [RouterLink],
  selector: 'app-header',
  styleUrl: './header.scss',
  templateUrl: './header.html',
})
export class Header implements OnInit, OnDestroy {
  readonly authService = inject(AuthService);
  private readonly notificationService = inject(CustomerNotificationService);
  private readonly oauthService = inject(OAuthService);
  readonly unreadNotificationCount = this.notificationService.unreadCount;
  private authEvents?: Subscription;
  menuOpen = false;
  accountMenuOpen = false;

  ngOnInit(): void {
    if (this.authService.isLoggedIn()) this.notificationService.loadNotifications();
    this.authEvents = this.oauthService.events.subscribe(event => {
      if (event.type === 'token_received') this.notificationService.loadNotifications();
      if (event.type === 'logout') this.notificationService.notifications.set([]);
    });
  }

  ngOnDestroy(): void { this.authEvents?.unsubscribe(); }

  closeMenu(): void {
    this.menuOpen = false;
  }

  closeAccountMenu(): void {
    this.accountMenuOpen = false;
  }

  @HostListener('document:click')
  closeAccountMenuOnOutsideClick(): void {
    this.closeAccountMenu();
  }

  @HostListener('document:keydown.escape')
  closeAccountMenuOnEscape(): void {
    this.closeAccountMenu();
  }

  logout(): void {
    this.closeAccountMenu();
    this.authService.logout();
  }
}
