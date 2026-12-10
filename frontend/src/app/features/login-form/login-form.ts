import { Component, inject, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-login-form',
  styleUrl: './login-form.scss',
  templateUrl: './login-form.html',
})
export class LoginForm implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  ngOnInit(): void {
    if (this.authService.isLoggedIn()) {
      void this.router.navigateByUrl(this.workspaceRoute());
      return;
    }

    // Visiting /login starts the OIDC redirect immediately. The same route is
    // used as the callback, so a valid token above returns the user to the app.
    this.authService.login();
  }

  private workspaceRoute(): string {
    if (this.authService.hasAnyRole(['ADMIN'])) return '/admin/dashboard';
    if (this.authService.hasAnyRole(['MAKER'])) return '/maker';
    if (this.authService.hasAnyRole(['CHECKER'])) return '/checker';
    return '/';
  }
}
