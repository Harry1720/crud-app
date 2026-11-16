import { Routes } from '@angular/router';
import { UserList } from './features/users/user-list/user-list';
import { UserForm } from './features/users/user-form/user-form';
import { UserDetail } from './features/users/user-detail/user-detail';
import { TicketForm } from './features/tickets/ticket-form/ticket-form';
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

export const routes: Routes = [
    {
        path: '',
        component: MainLayout,
        children: [
            { path: '', component: HomePage },
            { path: 'explore', component: ExplorePage },
            { path: 'categories', component: CategoryPage },
            { path: 'events/:id/book', component: CheckoutPage },
            { path: 'events/:id', component: EventDetailPage },
            { path: 'account', component: ProfilePage },
            { path: 'account/edit', component: ProfileEditPage },
            { path: 'bookings', component: BookingListPage },
            { path: 'bookings/:id', component: BookingDetailPage },
            { path: 'notifications', component: NotificationListPage },
            {
                path: 'admin',
                component: AdminLayout,
                children: [
                    { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
                    { path: 'dashboard', component: AdminDashboard },
                    { path: 'users', component: UserList },
                    { path: 'users/:id', component: UserDetail },
                    { path: 'events', component: AdminEventList },
                    { path: 'events/:id', component: AdminEventDetail },
                    { path: 'categories', component: CategoryManagement },
                ]
            },
            { path: 'userlist', component: UserList },
            { path: 'userdetail/:id', component: UserDetail },
            { path: 'useraddform', component: UserForm },
            { path: 'createticket', component: TicketForm },
            { path: 'signup', component: SignupForm },
            { path: 'login', component: LoginForm },
            { path: '**', redirectTo: '' }
        ]
    }
];
