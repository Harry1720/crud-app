import { Component, HostListener, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  imports: [RouterLink],
  selector: 'app-header',
  styleUrl: './header.scss',
  templateUrl: './header.html',
})
export class Header {
  readonly authService = inject(AuthService);
  menuOpen = false;
  accountMenuOpen = false;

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
