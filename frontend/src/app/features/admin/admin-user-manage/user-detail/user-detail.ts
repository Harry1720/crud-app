import { ChangeDetectorRef, Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { User } from '../../../../core/models';
import { UserApiService } from '../../../../core/services/user.service';

/*
 * ActivatedRoute: Cho phép truy cập thông tin của route hiện tại, chẳng hạn như URL parameters. ActivatedRoute được sử dụng để lấy ID user từ URL.
 * RouterLink: Directive dùng để điều hướng giữa các trang Angular mà không cần tải lại toàn bộ trang.
 * UserService: Đây là service chịu trách nhiệm giao tiếp với backend thông qua HTTP.
 */

@Component({
  imports: [RouterLink],
  selector: 'app-user-detail',
  styleUrl: './user-detail.scss',
  templateUrl: './user-detail.html',
})
export class UserDetail implements OnInit {
  // implements OnInit => Việc này giúp TypeScript kiểm tra class có triển khai đúng phương thức ngOnInit() hay không.

  private route = inject(ActivatedRoute);

  private userService = inject(UserApiService);
  //Yêu cầu Angular cung cấp instance của UserService. Sau đó bạn có thể sử dụng: this.userService.getUser(id); Thay vì phải tự khởi tạo: new UserService()
  // Vì sao? Angular sử dụng cơ chế Dependency Injection (DI) để quản lý và cung cấp các dependency.

  private cdr = inject(ChangeDetectorRef); //Change Detector Reference.

  user?: User; //Dấu ? có nghĩa là thuộc tính này có thể chưa được khởi tạo hoặc không có giá trị.
  loading = true;
  error = '';

  ngOnInit(): void {
    /*
     * ngOnInit() là một lifecycle hook của Angular. Angular tự động gọi phương thức này một lần sau khi component được khởi tạo và các input bindings ban đầu đã được thiết lập.
     * Tại sao đặt logic gọi API ở đây? Vì khi component bắt đầu hoạt động, bạn cần lấy dữ liệu user từ backend để hiển thị lên giao diện.
    */
    const id = this.route.snapshot.paramMap.get('id');

    //1. this.route: Đối tượng ActivatedRoute mà bạn đã inject ở phía trên.
    //2. .snapshot: Lấy ảnh chụp trạng thái route tại thời điểm hiện tại. Hiểu đơn giản: Lấy thông tin URL hiện tại tại thời điểm component được khởi tạo.
    //3. .paramMap: Truy cập tập hợp các route parameters. Ví dụ: /users/123. Thì paramMap chứa parameter: id = 123
    // 4. .get('id'): Lấy giá trị của parameter có tên là id.

    if (!id) {
      this.error = 'ID user không hợp lệ.';
      this.loading = false;
      return;
    }

    this.userService.getUser(id).subscribe({
      next: (user) => {
        this.user = user;
        this.loading = false;
        this.cdr.detectChanges(); //Yêu cầu Angular thực hiện một lượt kiểm tra thay đổi (change detection) ngay lập tức để cập nhật giao diện.
      },
      error: (err) => {
        this.error = err.error?.message || 'Không tải được thông tin user.';
        this.loading = false;
      },
    });
  }
}
