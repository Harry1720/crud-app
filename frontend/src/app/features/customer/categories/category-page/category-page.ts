import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CategoryApiService } from '../../../../core/services/category-api.service';
import { Category } from '../../../../core/models';

@Component({
  selector: 'app-category-page',
  imports: [CommonModule, RouterLink],
  templateUrl: './category-page.html',
})
export class CategoryPage implements OnInit {
  private readonly categoryApiService = inject(CategoryApiService);
  readonly categories = signal<Category[]>([]);
  readonly loadingCategories = signal(false);
  readonly categoriesError = signal('');

  readonly activeCategories = computed(() => this.categories().length);

  ngOnInit(): void {
    this.loadCategories();
  }

  loadCategories(): void {
    this.loadingCategories.set(true);
    this.categoriesError.set('');
    this.categoryApiService.getActiveCategories().subscribe({
      next: (categories) => {
        this.categories.set(categories);
        this.loadingCategories.set(false);
      },
      error: (error) => {
        this.categoriesError.set(error.error?.message || 'Không tải được danh mục. Vui lòng thử lại.');
        this.loadingCategories.set(false);
      },
    });
  }

  categoryIcon(name: string): string {
    const normalizedName = name.toLocaleLowerCase('vi');
    if (normalizedName.includes('âm nhạc')) return '♫';
    if (normalizedName.includes('nghệ thuật')) return '✿';
    if (normalizedName.includes('ẩm thực')) return '♨';
    if (normalizedName.includes('thể thao')) return '⚽';
    if (normalizedName.includes('hội thảo') || normalizedName.includes('workshop')) return '✎';
    return '✦';
  }
}
