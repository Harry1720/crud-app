import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Category, CategoryRequest } from '../../../core/models';
import { CategoryApiService } from '../../../core/services/category-api.service';
import { UiFeedbackService } from '../../../core/services/ui-feedback.service';

/**
 * Các phương thức:
 * Hiển thị danh sách danh mục	loadCategories()
 * Tìm kiếm danh mục	categorySearch, visibleCategories
 * Đếm danh mục đang hoạt động	activeCategories
 * Mở form thêm/sửa	openCategory()
 * Chọn hình ảnh	selectCategoryImage()
 * Thêm/sửa danh mục	saveCategory()
 * Kích hoạt/ẩn danh mục	toggleCategory()
 * Xóa mềm	softDeleteCategory()
 * Khôi phục	restoreCategory()
 */

@Component({
  selector: 'app-category-management',
  imports: [ReactiveFormsModule],
  templateUrl: './category-management.html',
})

export class CategoryManagement implements OnInit {
  //readonly: Không được gán lại biến sau khi khởi tạo.
  
  private readonly categoryApiService = inject(CategoryApiService);
  private readonly feedback = inject(UiFeedbackService);
  
  //===========================================================
  //Signal là một cơ chế quản lý trạng thái (state management) trong Angular. Khi giá trị Signal thay đổi, Angular có thể nhận biết sự thay đổi đó và cập nhật giao diện ở những nơi đang sử dụng Signal.

  readonly categorySearch = signal(''); //Khởi tạo '', thay đổi giá trị => this.categorySearch.set('Technology');
  readonly categoryModal = signal(false);
  readonly editingCategoryId = signal<number | null>(null);
  //Có nghĩa là biến có thể nhận: •	number: ID danh mục; •	null: Không có danh mục nào đang được chỉnh sửa.

  readonly categoryForm = new FormGroup({
    name: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    description: new FormControl('', { nonNullable: true }),
  });
  
  readonly categoryImageFile = signal<File | null>(null);
  //Tại sao không lưu trực tiếp URL ảnh? Vì file ảnh và URL ảnh là hai thứ khác nhau: •	File: Dữ liệu ảnh được chọn từ máy tính, dùng để upload ; •	URL: Địa chỉ để trình duyệt hiển thị ảnh.
  readonly categoryImagePreview = signal<string | null>(null); //Khi người dùng chọn ảnh, bạn có thể hiển thị ảnh ngay trên form trước khi upload lên server.
  readonly categoryError = signal('');
  readonly categories = signal<Category[]>([]);
  readonly loadingCategories = signal(false);
  readonly categoriesLoadError = signal('');
  
  readonly toast = signal('');
  readonly importing = signal(false);
  readonly importErrors = signal<string[]>([]);

  //1. Tính số lượng Category còn hoạt động
  //Khi categories thay đổi, Angular tự tính lại activeCategories
  readonly activeCategories = computed(
    () => this.categories().filter((category) => category.status === 'ACTIVE').length,
  );

  //2.lọc danh sách danh mục theo từ khóa tìm kiếm - tìm theo tên và mô tả
  readonly visibleCategories = computed(() => {
    const keyword = this.categorySearch().trim().toLocaleLowerCase('vi');
    return this.categories().filter(
      (category) =>
        !keyword || `${category.name} ${category.description ?? ''}`.toLocaleLowerCase('vi').includes(keyword)
    );
  });
  
  // Gọi sau khi Angular khởi tạo component.
  ngOnInit(): void {
    this.loadCategories();
  }

  importCategories(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    if (!file.name.toLowerCase().endsWith('.xlsx') || file.size > 5 * 1024 * 1024) {
      this.importErrors.set(['Chọn file .xlsx có kích thước tối đa 5 MB.']);
      return;
    }
    this.importErrors.set([]);
    this.importing.set(true);
    this.categoryApiService.importCategories(file).subscribe({
      next: response => {
        const result = response.result;
        if (result?.errors?.length) {
          this.importErrors.set(result.errors);
        } else {
          this.toast.set(`Đã nhập ${result?.importedCount ?? 0} danh mục.`);
          this.loadCategories();
        }
        this.importing.set(false);
      },
      error: error => {
        const errors = error.error?.result?.errors as string[] | undefined;
        this.importErrors.set(errors?.length ? errors : [error.error?.message || 'Không nhập được file Excel.']);
        this.importing.set(false);
      },
    });
  }
  
  //====================================================
  loadCategories(): void {
    this.loadingCategories.set(true);
    this.categoriesLoadError.set('');
    this.categoryApiService.getCategories().subscribe({
      next: (categories) => {
        this.categories.set(categories);
        this.loadingCategories.set(false);
      },
      error: (err) => {
        this.loadingCategories.set(false);
        this.categoriesLoadError.set(
          err.error?.message || `Không tải được danh sách danh mục (HTTP ${err.status}).`,
        );
      },
    });
  }

  //===========================================
  //chuẩn bị dữ liệu form trước khi mở modal. Nếu có category thì điền dữ liệu cũ, nếu không có thì tạo form trống.
  openCategory(category?: Category): void {
    this.editingCategoryId.set(category?.id ?? null);
    this.categoryForm.reset({
      name: category?.name ?? '',
      description: category?.description ?? '',
    });
    this.categoryImageFile.set(null); //Xóa file ảnh mới được chọn trước đó. Tránh trường hợp người dùng mở form thêm/sửa mới nhưng lại vô tình sử dụng file ảnh của lần thao tác trước.
    this.categoryImagePreview.set(category?.bannerImageUrl ?? null);
    this.categoryError.set('');
    this.categoryModal.set(true);
  }
  
  //==========================================================
  // Hàm xử lý khi người dùng chọn hình ảnh từ máy tính
  // ***** Event là kiểu dữ liệu sự kiện của JavaScript.
  selectCategoryImage(event: Event): void {

    const input = event.target as HTMLInputElement;
    /* event.target: Phần tử HTML đã phát sinh sự kiện.

      *	as HTMLInputElement: Ép kiểu để TypeScript hiểu rằng phần tử đó là thẻ input.
      --> Tại sao cần ép kiểu? Vì event.target có kiểu tổng quát là EventTarget | null. TypeScript không biết chắc nó là một thẻ input. Sau khi ép kiểu, bạn có thể truy cập: input.files, input.value
    */

    const file = input.files?.[0]; //Chọn ảnh đầu tiên trong danh sách các ảnh người dùng chọn

    if (!file) return; //Người dùng không chọn file

    if (!file.type.startsWith('image/')) {
      this.categoryError.set('Chỉ chấp nhận tệp hình ảnh.');
      input.value = '';
      return;
    }
    
    if (file.size > 5 * 1024 * 1024) {
      this.categoryError.set('Hình minh họa không được lớn hơn 5 MB.');
      input.value = '';
      return;
    }

    this.categoryError.set('');

    //=============================================
    const previousPreview = this.categoryImagePreview();
    //Lấy URL xem trước của ẢNH TRƯỚC ĐÓ. ==> Vì người dùng có thể chọn ảnh nhiều lần.
    // => Mỗi lần chọn ảnh mới, component tạo một URL xem trước mới. Nếu không giải phóng URL cũ, trình duyệt có thể tiếp tục giữ tài nguyên của các URL blob không còn sử dụng.

    if (previousPreview?.startsWith('blob:')) 
      URL.revokeObjectURL(previousPreview);

    /**Vì URL ảnh có thể thuộc hai loại:
      •	URL ảnh từ server: https://...
      •	URL blob được tạo tạm thời từ file trên máy: blob:...
      Chỉ URL blob do URL.createObjectURL() tạo ra mới cần giải phóng bằng URL.revokeObjectURL().
    */
    //==============================================

    this.categoryImageFile.set(file);

    this.categoryImagePreview.set(URL.createObjectURL(file));
    //createObjectURL() không upload ảnh lên server. Nó chỉ tạo một URL tạm thời để trình duyệt đọc và hiển thị file ảnh

  }

  //=========================================================
  isImageUrl(value: string | null): boolean {
    return !!value && /^(https?:|blob:|data:)/i.test(value);
    // !!: Chuyển giá trị thành Boolean.
    /* - ^	Bắt đầu chuỗi 
      - https?	HTTP hoặc HTTPS
      - blob:	URL blob
      - data:	Data URL
      - i	Không phân biệt chữ hoa/thường
      
      .test(value): Kiểm tra chuỗi có khớp Regex hay không
*/
  }

  //==============================================================
  // Được gọi khi người dùng nhấn nút lưu trên modal.
  // Phân nhánh sang createCategory() hoặc updateCategory() tùy theo đang thêm mới hay chỉnh sửa.
  saveCategory(): void {
    const draft = this.categoryForm.getRawValue();

    if (this.categoryForm.invalid || !draft.name.trim()) {
      this.categoryForm.markAllAsTouched();
      this.categoryError.set('Vui lòng nhập tên danh mục.');
      return;
    }

    const request: CategoryRequest = {
      name: draft.name.trim(),
      description: draft.description.trim(),
    };

    const image = this.categoryImageFile();
    const existingId = this.editingCategoryId();

    if (existingId === null) {
      this.submitCreateCategory(request, image);
    } else {
      this.submitUpdateCategory(existingId, request, image);
    }
  }

  //--------------------------------------------------------------
  // Tạo danh mục mới. Ảnh (nếu có) được gửi kèm trong cùng một request.
  private submitCreateCategory(request: CategoryRequest, image: File | null): void {
    this.categoryApiService.createCategory(request, image ?? undefined).subscribe({
      next: (response) => { //Khi request thành công, nhận dữ liệu response từ backend.
        if (!response.result) {
          this.categoryError.set(response.message ?? 'Không lưu được danh mục.');
          return;
        }
        const saved = response.result;
        this.editingCategoryId.set(saved.id); // Cập nhật ID thực từ BE sau khi tạo mới thành công
        this.upsertCategory(saved);
        this.finishCategorySave(image ? 'Đã tạo danh mục và tải hình minh họa.' : 'Đã lưu danh mục.');
      },
      error: () => this.categoryError.set('Lưu danh mục thất bại.'),
    });
  }

  //--------------------------------------------------------------
  // Cập nhật danh mục. Nếu có ảnh mới, gọi thêm request upload ảnh riêng sau khi lưu xong.
  private submitUpdateCategory(existingId: number, request: CategoryRequest, image: File | null): void {
    this.categoryApiService.updateCategory(existingId, request).subscribe({
      next: (response) => {
        if (!response.result) {
          this.categoryError.set(response.message ?? 'Không lưu được danh mục.');
          return;
        }

        this.upsertCategory(response.result);

        if (image) {
          this.categoryApiService.updateCategoryImage(existingId, image).subscribe({
            next: (uploadResponse) => {
              if (!uploadResponse.result) {
                this.categoryError.set(uploadResponse.message ?? 'Không cập nhật được hình minh họa.');
                return;
              }

              this.upsertCategory(uploadResponse.result);
              this.finishCategorySave('Đã cập nhật danh mục và hình minh họa.');
            },
            error: () => this.categoryError.set('Cập nhật hình minh họa thất bại.'),
          });
        } else {
          this.finishCategorySave('Đã lưu danh mục, không phát hiện ảnh mới.');
        }
      },
      error: () => this.categoryError.set('Lưu danh mục thất bại.'),
    });
  }

  //====================================================================
  switchCategoryStatus(categoryId: number): void {
    const category = this.categories().find((item) => item.id === categoryId);
    
    if (!category) return;
    
    const isCurrentlyActive = category.status === 'ACTIVE';

    const request$ = isCurrentlyActive
      ? this.categoryApiService.deactivateCategory(categoryId)
      : this.categoryApiService.activateCategory(categoryId);

    request$.subscribe({
      next: (response) => {
        if (!response.result) {
          this.categoryError.set(response.message ?? 'Không cập nhật được trạng thái của danh mục');
          return;
        }
        this.upsertCategory(response.result);
        // Đọc trạng thái thực tế từ BE thay vì giả định
        this.showToast(response.result.status === 'INACTIVE' ? 'Đã ẩn danh mục.' : 'Đã kích hoạt danh mục.');
      },
      // Khi lỗi, BE không trả trạng thái mới → dùng status cũ để suy ra hành động vừa thất bại
      error: () =>
        this.showToast(isCurrentlyActive ? 'Không thể ẩn danh mục.' : 'Không thể kích hoạt danh mục.'),
    });
  }

  //=========================================================
  async softDeleteCategory(categoryId: number): Promise<void> {
    if (!await this.feedback.confirm('Xóa danh mục này? Danh mục sẽ được ẩn khỏi các lựa chọn mới.')) return;
    this.categoryApiService.softDeleteCategory(categoryId).subscribe({
      next: (response) => {
        if (!response.result){
          this.categoryError.set(response.message ?? "Không thể xóa danh mục.")
          return;
        }
          this.upsertCategory(response.result);
        this.showToast('Đã xóa danh mục.');
      },
      error: () => this.showToast('Không thể xóa danh mục.'),
    });
  }

  //===========================================================
  restoreCategory(categoryId: number): void {
    this.categoryApiService.restoreCategory(categoryId).subscribe({
      next: (response) => {
        if (!response.result){
          this.categoryError.set(response.message ?? "Không khôi phục được danh mục")
          return;
        }
        
        this.upsertCategory(response.result);
        this.showToast('Đã khôi phục danh mục.');
      },
      error: () => this.showToast('Không thể khôi phục danh mục.'),
    });
  }

  //============================================
  closeCategoryModal(): void {
    const preview = this.categoryImagePreview();
    if (preview?.startsWith('blob:')) 
      URL.revokeObjectURL(preview);
    this.categoryModal.set(false);
    this.categoryImageFile.set(null);
    this.categoryImagePreview.set(null);
    this.categoryError.set('');
  }


  //========================================================
  private upsertCategory(category: Category): void { //Upsert = Update + Insert
    this.categories.update((items) => {
      //update() để cập nhật Signal categories.
      const exists = items.some((item) => item.id === category.id);
      //some() kiểm tra xem có ít nhất một phần tử thỏa mãn điều kiện hay không --> Trả về true/false.

      return exists
        ? items.map((item) => (item.id === category.id ? category : item))
        : [...items, category].sort((left, right) => left.name.localeCompare(right.name, 'vi'));
    });
     
      //exists = true => Trong danh sách, Nếu một phần tử có ID trùng với danh mục cần cập nhật -> Thay thế phần tử cũ bằng dữ liệu mới. Các phần tử còn lại giữ nguyên
      // exists = false => // Thêm mới vào danh sách rồi sắp xếp lại theo tên (A→Z, tiếng Việt)
      //localeCompare() so sánh hai chuỗi theo quy tắc ngôn ngữ, trả về:
      /*    •	Số âm: left đứng trước right.
            •	Số dương: left đứng sau right.
            •	Số 0: Hai phần tử được xem là ngang thứ tự.
      */
  }
  //==================================================
  //Dùng hàm này sau khi CREATE hoặc UPDATE thành công: Đóng modal và dọn dẹp dữ liệu tạm + Hiển thị thông báo kết quả.

  private finishCategorySave(message: string): void {
    this.closeCategoryModal();
    this.showToast(message);
  }

  //==================================================
  private toastTimeoutId: ReturnType<typeof setTimeout> | null = null;

  private showToast(message: string): void {
    if (this.toastTimeoutId !== null) {
      clearTimeout(this.toastTimeoutId); // Hủy timer cũ nếu đang chạy
    }
    this.toast.set(message);
    this.toastTimeoutId = setTimeout(() => {
      this.toast.set('');
      this.toastTimeoutId = null;
    }, 2600);
  }
}
