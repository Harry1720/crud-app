import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CustomerEventService } from '../../data-access/customer-event.service';
import { formatCustomerPrice } from '../../shared/customer-format';
import { CategoryApiService } from '../../../../core/services/category-api.service';
import { Category } from '../../../../core/models';

@Component({
  selector: 'app-explore-page',
  imports: [CommonModule, RouterLink],
  templateUrl: './explore-page.html',
})
export class ExplorePage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly eventService = inject(CustomerEventService);
  private readonly categoryApi = inject(CategoryApiService);
  readonly categories = signal<Category[]>([]);
  readonly categoriesLoading = signal(false);
  readonly categoriesError = signal('');
  readonly events = this.eventService.events;
  readonly eventsLoading = this.eventService.loading;
  readonly eventsError = this.eventService.error;
  readonly query = signal('');
  readonly categoryFilter = signal('Tất cả');
  readonly dateFilter = signal('');
  readonly sortOrder = signal('soonest');
  readonly formatPrice = formatCustomerPrice;
  readonly categoryFilterOptions = computed(() => ['Tất cả', ...this.categories().map(category => category.name)]);

  readonly filteredEvents = computed(() => {
    const query = this.query().trim().toLocaleLowerCase('vi');
    const category = this.categoryFilter();
    const date = this.dateFilter();
    const results = this.events().filter(event => {
      const searchableText = `${event.title} ${event.category} ${event.venue} ${event.city}`.toLocaleLowerCase('vi');
      return (!query || searchableText.includes(query))
        && (category === 'Tất cả' || event.category === category)
        && (!date || event.dateValue === date);
    });
    return [...results].sort((a, b) => this.sortOrder() === 'price-low'
      ? (a.price ?? Number.MAX_SAFE_INTEGER) - (b.price ?? Number.MAX_SAFE_INTEGER)
      : a.dateValue.localeCompare(b.dateValue));
  });

  constructor() {
    this.route.queryParamMap.subscribe(params => {
      this.categoryFilter.set(params.get('category') ?? 'Tất cả');
    });
  }

  ngOnInit(): void {
    this.loadCategories();
    this.eventService.loadEvents();
  }

  loadCategories(): void {
    this.categoriesLoading.set(true);
    this.categoriesError.set('');
    this.categoryApi.getActiveCategories().subscribe({
      next: categories => {
        this.categories.set(categories);
        this.categoriesLoading.set(false);
      },
      error: error => {
        this.categoriesError.set(error.error?.message || 'Không tải được danh mục. Vui lòng thử lại.');
        this.categoriesLoading.set(false);
      },
    });
  }

  retryCategories(): void {
    this.loadCategories();
  }

  categoryTone(index: number): string {
    return `category-tone-${index % 5}`;
  }

  categoryNumber(index: number): string {
    return String(index + 1).padStart(2, '0');
  }

  updateQuery(value: string): void { this.query.set(value); }
  scrollToEvents(): void { document.getElementById('event-results')?.scrollIntoView({ behavior: 'smooth' }); }
}
