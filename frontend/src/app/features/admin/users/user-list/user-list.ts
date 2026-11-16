import { ChangeDetectorRef, Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { UserService } from '../../../core/services/user.service';
import { CreateStaffUserRequest, UpdateUserRequest, User } from '../../../core/models';
import { UserForm } from '../user-form/user-form';

@Component({
  imports: [FormsModule, UserForm, RouterLink, DatePipe],
  selector: 'app-user-list',
  styleUrl: './user-list.scss',
  templateUrl: './user-list.html',
})
export class UserList {
  private readonly userService = inject(UserService);
  private readonly cdr = inject(ChangeDetectorRef);

  users: User[] = [];
  searchTerm = '';
  statusFilter = 'ALL';
  roleFilter = 'ALL';
  editingUser: User | null = null;
  loadingUsers = false;
  usersLoadError = '';
  updateError = '';
  staffError = '';
  toast = '';
  staffModalOpen = false;
  creatingStaff = false;
  fromDate = '';
  toDate = '';
  staffDraft = { username: '', password: '', firstName: '', lastName: '', email: '', phoneNumber: '', role: 'MAKER' as 'MAKER' | 'CHECKER' };

  ngOnInit(): void { this.loadUsers(); }

  loadUsers(): void {
    this.loadingUsers = true;
    this.usersLoadError = '';
    this.userService.getUsers().subscribe({
      next: userList => {
        this.users = userList.map(user => ({
          ...user,
          role: user.role ?? 'CUSTOMER',
          status: user.status ?? 'ACTIVE',
        }));
        this.loadingUsers = false;
        this.cdr.detectChanges();
      },
      error: err => {
        this.loadingUsers = false;
        this.usersLoadError = err.error?.message || `Không tải được danh sách người dùng (HTTP ${err.status}).`;
        this.cdr.detectChanges();
      },
    });
  }

  get filteredUsers(): User[] {
    const keyword = this.searchTerm.trim().toLocaleLowerCase('vi');
    return this.users.filter(user => {
      const searchText = [user.id, user.username, user.firstName, user.lastName, user.email, user.phoneNumber].filter(Boolean).join(' ').toLocaleLowerCase('vi');
      const createdDate = user.createdAt?.slice(0, 10) ?? '';
      return (!keyword || searchText.includes(keyword))
        && (this.statusFilter === 'ALL' || (user.status ?? '').toUpperCase() === this.statusFilter)
        && (this.roleFilter === 'ALL' || user.role === this.roleFilter)
        && (!this.fromDate || (!!createdDate && createdDate >= this.fromDate))
        && (!this.toDate || (!!createdDate && createdDate <= this.toDate));
    });
  }

  get activeCount(): number { return this.users.filter(user => (user.status ?? '').toUpperCase() === 'ACTIVE').length; }
  get staffCount(): number { return this.users.filter(user => ['MAKER', 'CHECKER'].includes(user.role ?? '')).length; }
  userName(user: User): string { return [user.firstName, user.lastName].filter(Boolean).join(' ') || user.username; }
  userInitials(user: User): string { return `${user.firstName?.charAt(0) ?? user.username.charAt(0)}${user.lastName?.charAt(0) ?? ''}`.toUpperCase(); }

  editUser(user: User): void { this.editingUser = { ...user }; this.updateError = ''; }

  updateUser(updatedUser: User): void {
    if (!updatedUser.id) { this.updateError = 'Không tìm thấy ID người dùng cần cập nhật.'; return; }
    const payload: UpdateUserRequest = {
      firstName: updatedUser.firstName,
      lastName: updatedUser.lastName,
      email: updatedUser.email,
      phoneNumber: updatedUser.phoneNumber,
      dateOfBirth: updatedUser.dateOfBirth,
      gender: updatedUser.gender,
    };
    this.updateError = '';
    this.userService.updateUser(updatedUser.id, payload).subscribe({
      next: response => {
        const savedUser = response.result;
        const index = this.users.findIndex(user => user.id === updatedUser.id);
        if (index !== -1) this.users[index] = { ...this.users[index], ...(savedUser ?? updatedUser) };
        this.editingUser = null;
        this.showToast('Đã cập nhật thông tin hồ sơ.');
      },
      error: err => { this.updateError = err.error?.message || `Không cập nhật được người dùng (HTTP ${err.status}).`; },
    });
  }

  changeRole(user: User, role: string): void {
    this.users = this.users.map(item => item.id === user.id ? { ...item, role } : item);
    this.showToast('Vai trò vừa đổi trên giao diện; API lưu role chưa được cấu hình.');
  }

  toggleStatus(user: User): void {
    const nextStatus = (user.status ?? '').toUpperCase() === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    this.users = this.users.map(item => item.id === user.id ? { ...item, status: nextStatus } : item);
    this.showToast(`Tài khoản đã chuyển sang ${nextStatus === 'ACTIVE' ? 'đang hoạt động' : 'bị khóa'} trên giao diện demo.`);
  }

  openStaffModal(): void {
    this.staffDraft = { username: '', password: '', firstName: '', lastName: '', email: '', phoneNumber: '', role: 'MAKER' };
    this.staffError = '';
    this.staffModalOpen = true;
  }

  createStaff(): void {
    this.staffError = '';
    this.creatingStaff = true;
    const payload: CreateStaffUserRequest = { ...this.staffDraft };
    this.userService.createStaffUser(payload).subscribe({
      next: response => {
        const saved = response.result ?? { ...payload, status: 'ACTIVE' };
        this.users = [{ ...saved, role: payload.role, status: saved.status ?? 'ACTIVE' }, ...this.users];
        this.creatingStaff = false;
        this.staffModalOpen = false;
        this.showToast(`Đã tạo tài khoản ${payload.role}.`);
      },
      error: err => {
        this.creatingStaff = false;
        this.staffError = err.error?.message || `Không tạo được tài khoản (HTTP ${err.status}).`;
      },
    });
  }

  clearFilters(): void { this.searchTerm = ''; this.statusFilter = 'ALL'; this.roleFilter = 'ALL'; this.fromDate = ''; this.toDate = ''; }
  closeEdit(): void { this.editingUser = null; this.updateError = ''; }
  showToast(message: string): void { this.toast = message; setTimeout(() => this.toast = '', 3000); }
}
