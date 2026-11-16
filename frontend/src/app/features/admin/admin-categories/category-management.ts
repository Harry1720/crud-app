import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CategoryApiService, Category as CategoryDto, CategoryRequest } from '../../../core/services/category-api.service';

interface AdminCategory {
  id: number;
  name: string;
  description: string;
  bannerImageUrl: string | null;
  status: 'ACTIVE' | 'INACTIVE';
  deletedAt: string | null;
}

@Component({
  selector: 'app-category-management',
  imports: [CommonModule, FormsModule],
  templateUrl: './category-management.html',
})
export class CategoryManagement {
  private readonly categoryApi = inject(CategoryApiService);
  readonly categorySearch = signal('');
  readonly categoryModal = signal(false);
  readonly editingCategoryId = signal<number | null>(null);
  readonly categoryDraft = signal({ name: '', description: '' });
  readonly categoryImageFile = signal<File | null>(null);
  readonly categoryImagePreview = signal<string | null>(null);
  readonly categoryError = signal('');
  readonly toast = signal('');
  readonly categories = signal<AdminCategory[]>([]);

  readonly activeCategories = computed(() => this.categories().filter(category => category.status === 'ACTIVE').length);
  readonly visibleCategories = computed(() => {
    const keyword = this.categorySearch().trim().toLocaleLowerCase('vi');
    return this.categories().filter(category => !keyword || `${category.name} ${category.description}`.toLocaleLowerCase('vi').includes(keyword));
  });

  constructor() { this.loadCategories(); }

  openCategory(category?: AdminCategory): void {
    this.editingCategoryId.set(category?.id ?? null);
    this.categoryDraft.set(category ? { name: category.name, description: category.description ?? '' } : { name: '', description: '' });
    this.categoryImageFile.set(null);
    this.categoryImagePreview.set(category?.bannerImageUrl ?? null);
    this.categoryError.set('');
    this.categoryModal.set(true);
  }
  updateCategoryDraft(field: 'name' | 'description', value: string): void {
    this.categoryDraft.update(draft => ({ ...draft, [field]: value }));
  }
  selectCategoryImage(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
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
    const previousPreview = this.categoryImagePreview();
    if (previousPreview?.startsWith('blob:')) URL.revokeObjectURL(previousPreview);
    this.categoryImageFile.set(file);
    this.categoryImagePreview.set(URL.createObjectURL(file));
  }
  isImageUrl(value: string | null): boolean { return !!value && /^(https?:|blob:|data:)/i.test(value); }

  saveCategory(): void {
    const draft = this.categoryDraft();
    if (!draft.name.trim()) { this.categoryError.set('Vui lòng nhập tên danh mục.'); return; }
    const existingId = this.editingCategoryId();
    const request: CategoryRequest = { name: draft.name.trim(), description: draft.description.trim() };
    const image = this.categoryImageFile();
    const save$ = existingId === null
      ? this.categoryApi.createCategory(request, image ?? undefined)
      : this.categoryApi.updateCategory(existingId, request);
    save$.subscribe({
      next: response => {
        if (!response.result) { this.categoryError.set(response.message ?? 'Không lưu được danh mục.'); return; }
        const saved = response.result;
        this.editingCategoryId.set(saved.id);
        this.upsertCategory(saved);
        if (existingId !== null && image) {
          this.categoryApi.updateCategoryImage(saved.id, image).subscribe({
            next: uploadResponse => {
              if (!uploadResponse.result) { this.categoryError.set(uploadResponse.message ?? 'Không cập nhật được hình minh họa.'); return; }
              this.upsertCategory(uploadResponse.result);
              this.finishCategorySave('Đã cập nhật danh mục và hình minh họa.');
            },
            error: () => this.categoryError.set('Cập nhật hình minh họa thất bại.'),
          });
          return;
        }
        this.finishCategorySave(existingId === null && image ? 'Đã tạo danh mục và tải hình minh họa.' : 'Đã lưu danh mục.');
      },
      error: () => this.categoryError.set('Lưu danh mục thất bại.'),
    });
  }
  toggleCategory(categoryId: number): void {
    const category = this.categories().find(item => item.id === categoryId);
    if (!category) return;
    const request$ = category.status === 'ACTIVE'
      ? this.categoryApi.deactivateCategory(categoryId)
      : this.categoryApi.activateCategory(categoryId);
    request$.subscribe({
      next: response => {
        if (response.result) this.upsertCategory(response.result);
        this.showToast(category.status === 'ACTIVE' ? 'Đã ẩn danh mục.' : 'Đã kích hoạt danh mục.');
      },
      error: () => this.showToast(category.status === 'ACTIVE' ? 'Không thể ẩn danh mục.' : 'Không thể kích hoạt danh mục.'),
    });
  }
  softDeleteCategory(categoryId: number): void {
    if (!window.confirm('Xóa mềm danh mục này? Danh mục sẽ được ẩn khỏi các lựa chọn mới.')) return;
    this.categoryApi.softDeleteCategory(categoryId).subscribe({
      next: response => { if (response.result) this.upsertCategory(response.result); this.showToast('Đã xóa mềm danh mục.'); },
      error: () => this.showToast('Không thể xóa mềm danh mục.'),
    });
  }
  restoreCategory(categoryId: number): void {
    this.categoryApi.restoreCategory(categoryId).subscribe({
      next: response => { if (response.result) this.upsertCategory(response.result); this.showToast('Đã khôi phục danh mục.'); },
      error: () => this.showToast('Không thể khôi phục danh mục.'),
    });
  }
  closeCategoryModal(): void {
    const preview = this.categoryImagePreview();
    if (preview?.startsWith('blob:')) URL.revokeObjectURL(preview);
    this.categoryModal.set(false);
    this.categoryImageFile.set(null);
    this.categoryImagePreview.set(null);
    this.categoryError.set('');
  }
  private loadCategories(): void {
    this.categoryApi.getCategories().subscribe({
      next: categories => this.categories.set(categories.map(category => this.toAdminCategory(category))),
      error: () => this.showToast('Không tải được danh sách danh mục.'),
    });
  }
  private toAdminCategory(category: CategoryDto): AdminCategory {
    return {
      id: category.id,
      name: category.name,
      description: category.description ?? '',
      bannerImageUrl: category.bannerImageUrl,
      status: category.status,
      deletedAt: category.deletedAt,
    };
  }
  private upsertCategory(category: CategoryDto): void {
    const mapped = this.toAdminCategory(category);
    this.categories.update(items => {
      const exists = items.some(item => item.id === mapped.id);
      return exists ? items.map(item => item.id === mapped.id ? mapped : item) : [...items, mapped].sort((left, right) => left.name.localeCompare(right.name, 'vi'));
    });
  }
  private finishCategorySave(message: string): void { this.closeCategoryModal(); this.showToast(message); }
  private showToast(message: string): void { this.toast.set(message); setTimeout(() => this.toast.set(''), 2600); }
}
