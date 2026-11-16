import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CustomerEventService } from '../../data-access/customer-event.service';
import { formatCustomerPrice } from '../../shared/customer-format';

@Component({
  selector: 'app-explore-page',
  imports: [CommonModule, RouterLink],
  templateUrl: './explore-page.html',
})
export class ExplorePage {
  private readonly route = inject(ActivatedRoute);
  private readonly eventService = inject(CustomerEventService);
  readonly categories = this.eventService.categories;
  readonly events = this.eventService.events;
  readonly query = signal('');
  readonly categoryFilter = signal('Tất cả');
  readonly dateFilter = signal('');
  readonly sortOrder = signal('soonest');
  readonly formatPrice = formatCustomerPrice;

  readonly filteredEvents = computed(() => {
    const query = this.query().trim().toLocaleLowerCase('vi');
    const category = this.categoryFilter();
    const date = this.dateFilter();
    const results = this.events.filter(event => {
      const searchableText = `${event.title} ${event.category} ${event.venue} ${event.city}`.toLocaleLowerCase('vi');
      return (!query || searchableText.includes(query))
        && (category === 'Tất cả' || event.category === category)
        && (!date || event.dateValue === date);
    });
    return [...results].sort((a, b) => this.sortOrder() === 'price-low'
      ? a.price - b.price
      : a.dateValue.localeCompare(b.dateValue));
  });

  constructor() {
    this.route.queryParamMap.subscribe(params => {
      this.categoryFilter.set(params.get('category') ?? 'Tất cả');
    });
  }

  updateQuery(value: string): void { this.query.set(value); }
  scrollToEvents(): void { document.getElementById('event-results')?.scrollIntoView({ behavior: 'smooth' }); }
}
