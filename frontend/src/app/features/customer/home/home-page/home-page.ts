import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Category, EventCard } from '../../../../core/models';
import { CategoryApiService } from '../../../../core/services/category-api.service';
import { CustomerEventService } from '../../data-access/customer-event.service';

@Component({
  imports: [RouterLink], selector: 'app-home-page', styleUrl: './home-page.scss', templateUrl: './home-page.html',
})
export class HomePage implements OnInit {
  private readonly eventService = inject(CustomerEventService);
  private readonly categoryApi = inject(CategoryApiService);
  private readonly tones = ['music', 'art', 'food', 'talks', 'outdoor'];
  readonly rawCategories = signal<Category[]>([]);
  readonly categories = computed(() =>
    this.rawCategories().map((category, index) => ({
      id: category.id,
      name: category.name,
      icon: this.categoryIcon(category.name),
      tone: this.tones[index % this.tones.length],
    })),
  );
  readonly selectedCategory = signal('Tất cả');
  readonly searchTerm = signal('');
  readonly events = computed<EventCard[]>(() => this.eventService.events().map((event, index) => {
    const date = new Date(`${event.dateValue}T00:00:00`);
    return {
      id: event.id, title: event.title, category: event.category, date: event.date,
      day: date.toLocaleDateString('vi-VN', { day: '2-digit' }),
      month: date.toLocaleDateString('vi-VN', { month: 'short' }).replace('.', '').toUpperCase(),
      venue: event.venue, city: event.city,
      price: event.price === null ? 'Chưa mở bán' : event.price === 0 ? 'Vào cửa tự do' : `Từ ${new Intl.NumberFormat('vi-VN').format(event.price)}đ`,
      image: event.image, tone: ['violet', 'peach', 'green', 'blue'][index % 4],
    };
  }));
  readonly loading = this.eventService.loading;
  readonly error = this.eventService.error;
  readonly filteredEvents = computed(() => {
    const category = this.selectedCategory();
    const query = this.searchTerm().trim().toLocaleLowerCase('vi');
    return this.events().filter(event => (category === 'Tất cả' || event.category === category)
      && (!query || `${event.title} ${event.category} ${event.venue} ${event.city}`.toLocaleLowerCase('vi').includes(query)));
  });

  ngOnInit(): void {
    this.eventService.loadEvents();
    this.categoryApi.getActiveCategories().subscribe({
      next: cats => this.rawCategories.set(cats),
      error: () => this.rawCategories.set([]),
    });
  }
  selectCategory(category: string): void {
    this.selectedCategory.set(category);
    document.getElementById('events')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
  updateSearch(event: Event): void { this.searchTerm.set((event.target as HTMLInputElement).value); }
  private categoryIcon(name: string): string {
    const lower = name.toLocaleLowerCase('vi');
    if (lower.includes('âm nhạc')) return '♫';
    if (lower.includes('nghệ thuật')) return '✳';
    if (lower.includes('ẩm thực')) return '◉';
    if (lower.includes('hội thảo') || lower.includes('workshop')) return '▤';
    if (lower.includes('thể thao')) return '⚽';
    return '☼';
  }
}
