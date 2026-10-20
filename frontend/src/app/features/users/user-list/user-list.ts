import { ChangeDetectorRef, Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { UserForm } from '../user-form/user-form';
import { UserService } from '../../../core/services/user.service';
import { UpdateUserRequest, User } from '../../../core/models';
import { RouterLink } from '@angular/router';

@Component({
  imports: [FormsModule, UserForm, RouterLink],
  selector: 'app-user-list',
  styleUrl: './user-list.scss',
  templateUrl: './user-list.html',
})
export class UserList {
  private userService = inject(UserService);
  private cdr = inject(ChangeDetectorRef);

  users: User[] = [];
  searchTerm = '';

  editingUser: any = null;
  loadingUsers = false;
  usersLoadError = '';
  updateError = '';

  ngOnInit(): void {
    this.loadUsers();
  }

  loadUsers(): void {
    this.loadingUsers = true;
    this.usersLoadError = '';
    this.userService.getUsers().subscribe({
      next: (userList) => {
        this.users = userList;
        this.loadingUsers = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.loadingUsers = false;
        this.usersLoadError =
          err.error?.message || `Không tải được danh sách users (HTTP ${err.status}).`;
        console.error('Lỗi tải danh sách users:', err);
      },
    });
  }

  deleteUser(id: string) {
    this.users = this.users.filter((user) => user.id !== id);
    //Điều kiện user.id !== id: Điều kiện này có nghĩa là "giữ lại những user nào có ID khác với ID cần xóa".
    // Gán lại mảng (this.users = ...): Mảng mới (sau khi đã lọc bỏ user cần xóa) sẽ được gán ngược lại cho biến this.users.
  }

  editUser(user: any) {
    this.editingUser = { ...user }; //tạo bản sao của user cần sửa để đưa data lên form
  }

  updateUser(updatedUser: User): void {
    if (!updatedUser.id) {
      this.updateError = 'Không tìm thấy ID của user cần cập nhật.';
      return;
    }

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
      next: (response) => {
        alert('Cập nhật user thành công!');
        const savedUser = response.result;
        if (savedUser) {
          const index = this.users.findIndex((user) => user.id === updatedUser.id);
          if (index !== -1) {
            this.users[index] = savedUser;
          }
        }
        this.editingUser = null;
      },
      error: (err) => {
        this.updateError = err.error?.message || `Không cập nhật được user (HTTP ${err.status}).`;
        alert(this.updateError);
      },
    });
  }

  //Trả về danh sách user theo từ khóa tìm kiếm
  get filteredUsers(): User[] {
    /*Có get → filteredUsers: Đọc giá trị giống như đọc thuộc tính của object -> filteredUsers: tên thuộc tính chứa danh sách User sau khi lọc.
    Không có get → filteredUsers(): Gọi hàm bằng dấu ngoặc tròn để lấy kết quả. */

    const searchKeyword = this.searchTerm.trim().toLowerCase();

    //Nếu không nhập từ khóa =>
    if (!searchKeyword) {
      return this.users;
    }

    return this.users.filter(user => {
      const searchableString = [  //Thông tin của mỗi user được convert thành một chuỗi, để ta chỉ cần tìm từ khóa trong mỗi chuỗi.
        user.id,
        user.username,
        user.firstName,
        user.lastName,
        user.email,
        user.phoneNumber
      ] .filter(val => val) 
        .join(" ")
        .toLowerCase();
      
      return searchableString.includes(searchKeyword);
    })
    //.filter(): tạo một mảng mới gồm những phần tử thỏa mãn điều kiện.
    //user => { ... }: arrow function, được thực thi lần lượt cho từng User.
    
    //value => value: trả về chính giá trị đó; JavaScript sẽ đánh giá nó theo kiểu Boolean -> Giá trị falsy như undefined, null, "", 0, false sẽ bị loại bỏ.
    //.join(' ') nối tất cả phần tử trong mảng thành một chuỗi, sử dụng dấu cách làm ký tự phân cách.

    //includes(keyword): kiểm tra chuỗi searchableText có chứa keyword hay không.
  }
}
