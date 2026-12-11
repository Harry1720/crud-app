import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CustomerEventService } from '../../data-access/customer-event.service';
import { formatCustomerPrice } from '../../shared/customer-format';
import { CategoryApiService } from '../../../../core/services/category-api.service';
import { Category } from '../../../../core/models';
import { Subscription } from 'rxjs';

@Component({
  selector: 'app-explore-page',
  imports: [CommonModule, RouterLink],
  templateUrl: './explore-page.html',
})
export class ExplorePage implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly eventService = inject(CustomerEventService);
  private readonly categoryApi = inject(CategoryApiService);
  readonly categories = signal<Category[]>([]);
  readonly categoriesLoading = signal(false);
  readonly categoriesError = signal('');
  readonly events = signal(this.eventService.events());
  readonly eventsLoading = signal(false);
  readonly eventsError = signal('');
  readonly query = signal('');
  readonly categoryFilter = signal('Tất cả');
  readonly dateFilter = signal('');
  readonly sortOrder = signal('soonest');
  readonly page = signal(0);
  readonly totalPages = signal(0);
  readonly totalElements = signal(0);
  private searchTimer?: ReturnType<typeof setTimeout>;
  private searchSubscription?: Subscription;
  readonly formatPrice = formatCustomerPrice;
  readonly categoryFilterOptions = computed(() => ['Tất cả', ...this.categories().map(category => category.name)]);

  readonly filteredEvents = computed(() => [...this.events()].sort((a, b) => this.sortOrder() === 'price-low'
      ? (a.price ?? Number.MAX_SAFE_INTEGER) - (b.price ?? Number.MAX_SAFE_INTEGER)
      : a.dateValue.localeCompare(b.dateValue)));

  constructor() {
    this.route.queryParamMap.subscribe(params => {
      this.categoryFilter.set(params.get('category') ?? 'Tất cả');
      this.page.set(0);
      this.loadEvents();
    });
  }

  ngOnInit(): void {
    this.loadCategories();
  }

  ngOnDestroy(): void {
    if (this.searchTimer) clearTimeout(this.searchTimer);
    this.searchSubscription?.unsubscribe();
  }

  loadEvents(): void {
    this.searchSubscription?.unsubscribe();
    const categoryId = this.categories().find(category => category.name === this.categoryFilter())?.id;
    this.eventsLoading.set(true);
    this.eventsError.set('');
    this.searchSubscription = this.eventService.searchEvents({
      keyword: this.query().trim() || undefined,
      categoryId,
      date: this.dateFilter() || undefined,
      page: this.page(),
      size: 12,
    }).subscribe({
      next: response => {
        const result = response.result;
        const mapped = (result?.items ?? []).map(event => this.eventService.mapEvent(event));
        this.events.set(mapped);
        this.totalPages.set(result?.totalPages ?? 0);
        this.totalElements.set(result?.totalElements ?? 0);
        this.eventsLoading.set(false);
      },
      error: error => {
        this.eventsError.set(error.error?.message || 'Không tải được sự kiện. Vui lòng thử lại.');
        this.eventsLoading.set(false);
      },
    });
  }

  updateFilter(filter: 'query' | 'category' | 'date', value: string): void {
    if (filter === 'query') this.query.set(value);
    if (filter === 'category') this.categoryFilter.set(value);
    if (filter === 'date') this.dateFilter.set(value);
    this.page.set(0);
    if (this.searchTimer) clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => this.loadEvents(), filter === 'query' ? 250 : 0);
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages()) return;
    this.page.set(page);
    this.loadEvents();
  }

  clearFilters(): void {
    this.query.set(''); this.categoryFilter.set('Tất cả'); this.dateFilter.set(''); this.page.set(0); this.loadEvents();
  }

  loadCategories(): void {
    this.categoriesLoading.set(true);
    this.categoriesError.set('');
    this.categoryApi.getActiveCategories().subscribe({
      next: categories => {
        this.categories.set(categories);
        this.categoriesLoading.set(false);
        this.loadEvents();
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
