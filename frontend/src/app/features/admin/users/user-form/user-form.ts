import { Component, EventEmitter, Output, Input, OnChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';

@Component({
  imports: [FormsModule],
  selector: 'app-user-form',
  styleUrl: './user-form.scss',
  templateUrl: './user-form.html',
})
export class UserForm implements OnChanges {
  username = '';
  firstName = '';
  lastName = '';
  email = '';
  phoneNumber = '';
  dateOfBirth = '';
  gender = '';
  @Input() user: any = null;

  ngOnChanges() {
    //chạy khi giá trị user đầu vào thay đổi. Khi nhận được user cần sửa, hàm chép thông tin của user lên các biến để hiển thị trong form.
    if (this.user) {
      //kiểm tra @Input user có chứa user cần sửa không, hay vẫn null?
      //Đổ dữ liệu lên form
      this.username = this.user.username;
      this.firstName = this.user.firstName ?? '';
      this.lastName = this.user.lastName ?? '';
      this.email = this.user.email ?? '';
      this.phoneNumber = this.user.phoneNumber ?? '';
      this.dateOfBirth = this.user.dateOfBirth ?? '';
      this.gender = this.user.gender ?? '';
    }

  }

  @Output() userUpdated = new EventEmitter<any>();
  //@Output(): Đây là một decorator (đánh dấu) để báo cho Angular biết rằng biến userCreated này là một sự kiện đầu ra. Component cha có thể "lắng nghe" sự kiện này.
  //EventEmitter: Là một class của Angular dùng để phát ra các sự kiện.

  updateUser() {
    const updatedUser = {
      id: this.user.id,
      firstName: this.firstName,
      lastName: this.lastName,
      email: this.email,
      phoneNumber: this.phoneNumber,
      dateOfBirth: this.dateOfBirth || undefined,
      gender: this.gender,
    };
    this.userUpdated.emit(updatedUser);
    //Khi người dùng điền xong form và bấm nút "Update", hàm updateUser() chạy.
    // Sau khi gom các dữ liệu đã nhập thành 1 object user, nó gọi hàm .emit(user).
    // Hành động này giống như "phát sóng" một thông báo lên kênh userUpdate, và đính kèm theo gói hàng là object user vừa được tạo.
  }
}
