import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { CreateStaffUserRequest, UpdateUserRequest, User, UserRole } from '../../../../core/models';
import { UserApiService } from '../../../../core/services/user.service';
import { UserForm } from '../user-form/user-form';

type UserModalMode = 'view' | 'edit' | 'createStaff' | null;
type StaffTextField = 'username' | 'password' | 'firstName' | 'lastName' | 'email' | 'phoneNumber';

const emptyStaffDraft = (): CreateStaffUserRequest => ({
  username: '',
  password: '',
  firstName: '',
  lastName: '',
  email: '',
  phoneNumber: '',
  role: 'MAKER',
});

@Component({
  imports: [FormsModule, UserForm, DatePipe],
  selector: 'app-user-list',
  styleUrl: './user-list.scss',
  templateUrl: './user-list.html',
})
export class UserList {
  private readonly userService = inject(UserApiService);
  private detailRequestId = 0;
  private toastTimeoutId: ReturnType<typeof setTimeout> | null = null;

  readonly users = signal<User[]>([]);
  readonly searchTerm = signal('');
  readonly statusFilter = signal('ALL');
  readonly roleFilter = signal('ALL');
  readonly selectedUser = signal<User | null>(null);
  readonly userModalMode = signal<UserModalMode>(null);
  readonly loadingUserDetails = signal(false);
  readonly userDetailError = signal('');
  readonly loadingUsers = signal(false);
  readonly usersLoadError = signal('');
  readonly updateError = signal('');
  readonly updatingUser = signal(false);
  readonly staffError = signal('');
  readonly toast = signal('');
  readonly creatingStaff = signal(false);
  readonly fromDate = signal('');
  readonly toDate = signal('');
  readonly staffDraft = signal<CreateStaffUserRequest>(emptyStaffDraft());

  readonly filteredUsers = computed(() => {
    const keyword = this.searchTerm().trim().toLocaleLowerCase('vi');
    const statusFilter = this.statusFilter();
    const roleFilter = this.roleFilter();
    const fromDate = this.fromDate();
    const toDate = this.toDate();

    return this.users().filter((user) => {
      const searchText = [
        user.id,
        user.username,
        user.firstName,
        user.lastName,
        user.email,
        user.phoneNumber,
      ]
        .filter(Boolean)
        .join(' ')
        .toLocaleLowerCase('vi');
      const createdDate = user.createdAt?.slice(0, 10) ?? '';

      return (
        (!keyword || searchText.includes(keyword)) &&
        (statusFilter === 'ALL' || (user.status ?? '').toUpperCase() === statusFilter) &&
        (roleFilter === 'ALL' || user.role === roleFilter) &&
        (!fromDate || (!!createdDate && createdDate >= fromDate)) &&
        (!toDate || (!!createdDate && createdDate <= toDate))
      );
    });
  });

  readonly activeCount = computed(
    () => this.users().filter((user) => (user.status ?? '').toUpperCase() === 'ACTIVE').length,
  );
  readonly staffCount = computed(
    () => this.users().filter((user) => ['MAKER', 'CHECKER'].includes(user.role ?? '')).length,
  );

  ngOnInit(): void {
    this.loadUsers();
  }

  loadUsers(): void {
    this.loadingUsers.set(true);
    this.usersLoadError.set('');
    this.userService.getUsers().subscribe({
      next: (userList) => {
        this.users.set(
          userList.map((user) => ({
            ...user,
            role: user.role ?? 'CUSTOMER',
            status: user.status ?? 'ACTIVE',
          })),
        );
        this.loadingUsers.set(false);
      },
      error: (err) => {
        this.loadingUsers.set(false);
        this.usersLoadError.set(
          err.error?.message || `Không tải được danh sách người dùng (HTTP ${err.status}).`,
        );
      },
    });
  }

  userName(user: User): string {
    return [user.firstName, user.lastName].filter(Boolean).join(' ') || user.username;
  }

  userInitials(user: User): string {
    return `${user.firstName?.charAt(0) ?? user.username.charAt(0)}${user.lastName?.charAt(0) ?? ''}`.toUpperCase();
  }

  openUserDetails(user: User): void {
    const requestId = ++this.detailRequestId;
    this.selectedUser.set({ ...user });
    this.userModalMode.set('view');
    this.loadingUserDetails.set(true);
    this.userDetailError.set('');

    if (!user.id) {
      this.loadingUserDetails.set(false);
      this.userDetailError.set('Không tìm thấy ID người dùng.');
      return;
    }

    this.userService.getUser(user.id).subscribe({
      next: (details) => {
        if (requestId !== this.detailRequestId) return;
        this.selectedUser.set({ ...user, ...details, role: user.role });
        this.loadingUserDetails.set(false);
      },
      error: (err) => {
        if (requestId !== this.detailRequestId) return;
        this.loadingUserDetails.set(false);
        this.userDetailError.set(
          err.error?.message || `Không tải được chi tiết (HTTP ${err.status}).`,
        );
      },
    });
  }

  editUser(user: User): void {
    this.selectedUser.set({ ...user });
    this.userModalMode.set('edit');
    this.updateError.set('');
  }

  editSelectedUser(): void {
    const user = this.selectedUser();
    if (!user) return;
    this.editUser(user);
  }

  updateUser(updatedUser: User): void {
    if (!updatedUser.id) {
      this.updateError.set('Không tìm thấy ID người dùng cần cập nhật.');
      return;
    }
    const userId = updatedUser.id;
    if (this.updatingUser()) return;

    const payload: UpdateUserRequest = {
      firstName: updatedUser.firstName,
      lastName: updatedUser.lastName,
      email: updatedUser.email,
      phoneNumber: updatedUser.phoneNumber,
      dateOfBirth: updatedUser.dateOfBirth,
      gender: updatedUser.gender,
    };
    const existingUser = this.users().find((user) => user.id === userId);
    const previousRole = existingUser?.role;
    const shouldUpdateRole =
      !!updatedUser.role &&
      !!previousRole &&
      previousRole !== 'ADMIN' &&
      previousRole !== 'UNKNOWN' &&
      updatedUser.role !== previousRole;

    this.updateError.set('');
    this.updatingUser.set(true);

    this.userService
      .updateUser(userId, payload)
      .subscribe({
        next: (response) => {
          if (!response?.result) {
            this.updatingUser.set(false);
            this.updateError.set(
              response?.message || 'Backend không trả về thông tin user đã cập nhật.',
            );
            return;
          }

          const savedProfile: User = {
            ...existingUser,
            ...updatedUser,
            ...response.result,
            role: previousRole ?? updatedUser.role,
          };

          if (!shouldUpdateRole) {
            this.updatingUser.set(false);
            this.finishUserUpdate(savedProfile, 'Đã cập nhật thông tin người dùng.');
            return;
          }

          this.userService
            .updateUserRole(userId, updatedUser.role as UserRole)
            .pipe(finalize(() => this.updatingUser.set(false)))
            .subscribe({
              next: (roleResponse) => {
                if (roleResponse?.result !== updatedUser.role) {
                  this.replaceUser(savedProfile);
                  this.updateError.set(
                    roleResponse?.message || 'Hồ sơ đã lưu nhưng Backend chưa xác nhận role mới.',
                  );
                  return;
                }
                this.finishUserUpdate(
                  { ...savedProfile, role: roleResponse.result },
                  'Đã cập nhật hồ sơ và role trên Keycloak.',
                );
              },
              error: (err) => {
                this.replaceUser(savedProfile);
                this.updateError.set(
                  `Hồ sơ đã lưu nhưng role chưa đổi: ${err.error?.message || `HTTP ${err.status}`}.`,
                );
              },
            });
        },
        error: (err) => {
          this.updatingUser.set(false);
          this.updateError.set(
            err.error?.message || `Không cập nhật được người dùng (HTTP ${err.status}).`,
          );
        },
      });
  }

  private replaceUser(savedUser: User): void {
    this.users.update((users) =>
      users.map((user) => (user.id === savedUser.id ? savedUser : user)),
    );
  }

  private finishUserUpdate(savedUser: User, message: string): void {
    this.replaceUser(savedUser);
    if (this.userModalMode() === 'edit' && this.selectedUser()?.id === savedUser.id) {
      this.selectedUser.set(savedUser);
      this.userModalMode.set('view');
    }
    this.updateError.set('');
    this.showToast(message);
  }

  toggleStatus(user: User): void {
    if (!user.id) return;
    const nextStatus = (user.status ?? '').toUpperCase() === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    this.userService.updateUserStatus(user.id, nextStatus).subscribe({
      next: (response) => {
        const updatedStatus = response.result?.status ?? nextStatus;
        this.users.update((users) =>
          users.map((item) => (item.id === user.id ? { ...item, status: updatedStatus } : item)),
        );
        this.showToast(
          `Tài khoản đã chuyển sang ${updatedStatus === 'ACTIVE' ? 'đang hoạt động' : 'bị khóa'}.`,
        );
      },
      error: (err) => {
        this.showToast(err.error?.message || `Không thể cập nhật trạng thái (HTTP ${err.status}).`);
      },
    });
  }

  openStaffModal(): void {
    this.staffDraft.set(emptyStaffDraft());
    this.staffError.set('');
    this.selectedUser.set(null);
    this.userModalMode.set('createStaff');
  }

  updateStaffText(field: StaffTextField, value: string): void {
    this.staffDraft.update((draft) => {
      switch (field) {
        case 'username': return { ...draft, username: value };
        case 'password': return { ...draft, password: value };
        case 'firstName': return { ...draft, firstName: value };
        case 'lastName': return { ...draft, lastName: value };
        case 'email': return { ...draft, email: value };
        case 'phoneNumber': return { ...draft, phoneNumber: value };
        default: return draft;
      }
    });
  }

  updateStaffRole(role: CreateStaffUserRequest['role']): void {
    this.staffDraft.update((draft) => ({ ...draft, role }));
  }

  createStaff(): void {
    if (this.creatingStaff()) return;
    this.staffError.set('');
    this.creatingStaff.set(true);
    const payload: CreateStaffUserRequest = { ...this.staffDraft() };

    this.userService
      .createStaffUser(payload)
      .pipe(finalize(() => this.creatingStaff.set(false)))
      .subscribe({
        next: (response) => {
          if (!response?.result) {
            this.staffError.set(response?.message || 'Backend không trả về thông tin user đã tạo.');
            return;
          }
          const saved = response.result;
          this.users.update((users) => [
            { ...saved, role: payload.role, status: saved.status ?? 'ACTIVE' },
            ...users,
          ]);
          this.closeUserModal();
          this.showToast(`Đã tạo tài khoản ${payload.role}.`);
        },
        error: (err) => {
          this.staffError.set(err.error?.message || `Không tạo được tài khoản (HTTP ${err.status}).`);
        },
      });
  }

  clearFilters(): void {
    this.searchTerm.set('');
    this.statusFilter.set('ALL');
    this.roleFilter.set('ALL');
    this.fromDate.set('');
    this.toDate.set('');
  }

  closeUserModal(): void {
    this.detailRequestId++;
    this.userModalMode.set(null);
    this.selectedUser.set(null);
    this.loadingUserDetails.set(false);
    this.userDetailError.set('');
    this.updateError.set('');
    this.staffError.set('');
  }

  showToast(message: string): void {
    if (this.toastTimeoutId !== null) clearTimeout(this.toastTimeoutId);

    this.toast.set(message);
    this.toastTimeoutId = setTimeout(() => {
      this.toast.set('');
      this.toastTimeoutId = null;
    }, 2600);
  }
}
