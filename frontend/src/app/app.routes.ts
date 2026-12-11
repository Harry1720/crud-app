import { Routes } from '@angular/router';
import { UserList } from './features/admin/admin-user-manage/user-list/user-list';
import { SignupForm } from './features/signup-form/signup-form';
import { LoginForm } from './features/login-form/login-form';
import { MainLayout } from './core/layout/main-layout/main-layout';
import { HomePage } from './features/customer/home/home-page/home-page';
import { ExplorePage } from './features/customer/events/explore-page/explore-page';
import { EventDetailPage } from './features/customer/events/event-detail-page/event-detail-page';
import { CategoryPage } from './features/customer/categories/category-page/category-page';
import { CheckoutPage } from './features/customer/bookings/checkout-page/checkout-page';
import { BookingListPage } from './features/customer/bookings/booking-list-page/booking-list-page';
import { BookingDetailPage } from './features/customer/bookings/booking-detail-page/booking-detail-page';
import { ProfilePage } from './features/customer/account/profile-page/profile-page';
import { ProfileEditPage } from './features/customer/account/profile-edit-page/profile-edit-page';
import { NotificationListPage } from './features/customer/notifications/notification-list-page/notification-list-page';
import { AdminLayout } from './features/admin/admin-layout/admin-layout';
import { AdminDashboard } from './features/admin/admin-dashboard/admin-dashboard';
import { AdminEventDetail } from './features/admin/admin-events/admin-event-detail';
import { AdminEventList } from './features/admin/admin-events/admin-event-list';
import { CategoryManagement } from './features/admin/admin-categories/category-management';
import { authGuard, roleGuard } from './core/guards/auth.guard';
import { Component, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from './core/services/auth.service';
import { StaffWorkspace } from './features/staff/staff-workspace';
import { RefundQueuePage } from './features/staff/refund-queue-page';
import { AdminReportPage } from './features/admin/admin-reports/admin-report-page';
import { StaffEventDetailPage } from './features/staff/staff-event-detail-page';

@Component({
    standalone: true,
    template: '<main class="access-denied"><h1>Đang mở trang khôi phục mật khẩu</h1><p>Vui lòng chờ Keycloak…</p></main>',
})
class ForgotPasswordPage implements OnInit {
    private readonly auth = inject(AuthService);
    ngOnInit(): void { this.auth.resetPassword(); }
}

@Component({
    standalone: true,
    template: '<main class="access-denied"><h1>Không có quyền truy cập</h1><p>Tài khoản của bạn không được phép mở trang này.</p><a href="/">Về trang chủ</a></main>',
})
class ForbiddenPage {}

@Component({
    standalone: true,
    imports: [RouterLink],
    template: '<main class="access-denied"><h1>Phiên đăng nhập đã hết hạn</h1><p>{{ auth.sessionExpiredReason() || "Không thể gia hạn token bằng refresh token. Hãy đăng nhập lại." }}</p><a routerLink="/login">Đăng nhập lại</a></main>',
})
class SessionExpiredPage {
    readonly auth = inject(AuthService);
}

export const routes: Routes = [
    {
        path: '',
        component: MainLayout,
        children: [
            { path: '', component: HomePage },
            { path: 'explore', component: ExplorePage },
            { path: 'categories', component: CategoryPage },
            { path: 'events/:id/book', component: CheckoutPage, canActivate: [roleGuard], data: { roles: ['CUSTOMER'] } },
            { path: 'events/:id', component: EventDetailPage },
            { path: 'account', component: ProfilePage, canActivate: [authGuard] },
            { path: 'account/edit', component: ProfileEditPage, canActivate: [authGuard] },
            { path: 'bookings', component: BookingListPage, canActivate: [roleGuard], data: { roles: ['CUSTOMER'] } },
            { path: 'bookings/:id', component: BookingDetailPage, canActivate: [roleGuard], data: { roles: ['CUSTOMER'] } },
            { path: 'notifications', component: NotificationListPage, canActivate: [authGuard] },
            { path: 'signup', component: SignupForm },
            { path: 'login', component: LoginForm },
            { path: 'forgot-password', component: ForgotPasswordPage },
            { path: 'forbidden', component: ForbiddenPage },
            { path: 'session-expired', component: SessionExpiredPage },
        ]
    },
    {
        path: 'maker', component: StaffWorkspace, canActivate: [roleGuard], data: { roles: ['MAKER'] },
    },
    { path: 'maker/events/:id', component: StaffEventDetailPage, canActivate: [roleGuard], data: { roles: ['MAKER'] } },
    {
        path: 'checker', component: StaffWorkspace, canActivate: [roleGuard], data: { roles: ['CHECKER'] },
    },
    { path: 'checker/events/:id', component: StaffEventDetailPage, canActivate: [roleGuard], data: { roles: ['CHECKER'] } },
    { path: 'checker/refunds', component: RefundQueuePage, canActivate: [roleGuard], data: { roles: ['CHECKER'] } },
    {
        // Staff/admin portal không nằm trong MainLayout nên không kế thừa header/footer customer.
        path: 'admin',
        component: AdminLayout,
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        children: [
            { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
            { path: 'dashboard', component: AdminDashboard },
            { path: 'users', component: UserList },
            { path: 'users/:id', redirectTo: 'users' },
            { path: 'events', component: AdminEventList },
            { path: 'events/:id', component: AdminEventDetail },
            { path: 'categories', component: CategoryManagement },
            { path: 'refunds', component: RefundQueuePage },
            { path: 'reports', component: AdminReportPage },
        ],
    },
    { path: '**', redirectTo: '' },
];
