import { inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { AuthConfig, OAuthErrorEvent, OAuthService } from 'angular-oauth2-oidc';
import { Subscription } from 'rxjs';
import { environment } from '../../../environments/environment';

const oidcConfig: AuthConfig = {
  issuer: environment.oidcIssuer,
  clientId: environment.oidcClientId,
  redirectUri: `${window.location.origin}/login`,
  postLogoutRedirectUri: `${window.location.origin}/`,
  responseType: 'code',
  disablePKCE: false,
  scope: 'openid profile email',
  requireHttps: 'remoteOnly',
  showDebugInformation: false,
};

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly oauthService = inject(OAuthService);
  private readonly router = inject(Router);
  private oauthEvents?: Subscription;
  private handledRefreshFailure = false;
  readonly sessionExpiredReason = signal('');

  async initialize(): Promise<void> {
    this.oauthService.configure(oidcConfig);
    this.oauthEvents ??= this.oauthService.events.subscribe((event) => {
      if (event.type === 'token_refresh_error' || event.type === 'silent_refresh_error') {
        this.handleRefreshFailure(event as OAuthErrorEvent);
      }
    });
    await this.oauthService.loadDiscoveryDocumentAndTryLogin();

    // Authorization Code + PKCE nhận refresh token từ Keycloak. Thư viện dùng
    // refresh token để gia hạn access token trước khi token hết hạn.
    if (this.isLoggedIn()) {
      this.oauthService.setupAutomaticSilentRefresh();
    }
  }

  login(): void {
    this.oauthService.initCodeFlow();
  }

  register(): void {
    // OIDC prompt=create yêu cầu Keycloak mở đúng màn hình đăng ký.
    this.oauthService.initCodeFlow(undefined, { prompt: 'create' });
  }

  resetPassword(): void {
    const authorizationUrl = this.oauthService.loginUrl;
    if (!authorizationUrl?.endsWith('/auth')) {
      console.error('Không tìm thấy OIDC authorization endpoint của Keycloak.');
      return;
    }

    // Keycloak hỗ trợ mở reset-credentials qua endpoint OIDC này. Giữ nguyên
    // query OIDC do thư viện tạo (state, PKCE và redirect URI).
    this.oauthService.loginUrl = authorizationUrl.replace(/\/auth$/, '/forgot-credentials');
    this.oauthService.initCodeFlow();
  }

  getToken(): string | null {
    return this.oauthService.getAccessToken() || null;
  }

  logout(): void {
    this.handledRefreshFailure = true;
    this.oauthService.stopAutomaticRefresh();
    this.oauthService.logOut();
  }

  async refreshAccessToken(): Promise<void> {
    if (!this.oauthService.getRefreshToken()) {
      this.sessionExpiredReason.set('Phiên đăng nhập không còn refresh token hợp lệ. Hãy đăng nhập lại để tiếp tục.');
      void this.router.navigateByUrl('/session-expired');
      throw new Error('Refresh token is unavailable');
    }
    await this.oauthService.refreshToken();
  }

  private handleRefreshFailure(event: OAuthErrorEvent): void {
    if (this.handledRefreshFailure) return;
    this.handledRefreshFailure = true;

    const reason = event.reason as { error?: string; error_description?: string; message?: string; status?: number } | undefined;
    if (reason?.error === 'invalid_grant') {
      this.sessionExpiredReason.set('Phiên Keycloak đã hết hạn hoặc refresh token đã bị thu hồi. Vui lòng đăng nhập lại.');
    } else if (reason?.status === 0) {
      this.sessionExpiredReason.set('Không thể kết nối đến Keycloak để gia hạn phiên. Kiểm tra kết nối rồi đăng nhập lại.');
    } else {
      this.sessionExpiredReason.set('Keycloak không thể gia hạn phiên đăng nhập. Vui lòng đăng nhập lại.');
    }

    this.oauthService.stopAutomaticRefresh();
    this.oauthService.logOut(true);
    void this.router.navigateByUrl('/session-expired');
  }

  isLoggedIn(): boolean {
    return this.oauthService.hasValidAccessToken();
  }

  hasAnyRole(requiredRoles: string[]): boolean {
    const token = this.getToken();
    if (!token) return false;

    try {
      const payload = token.split('.')[1];
      if (!payload) return false;
      const normalized = payload.replace(/-/g, '+').replace(/_/g, '/');
      const claims = JSON.parse(atob(normalized)) as {
        realm_access?: { roles?: unknown[] };
      };
      const roles = claims.realm_access?.roles;
      return Array.isArray(roles) && requiredRoles.some((role) => roles.includes(role));
    } catch {
      return false;
    }
  }
}
