import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { EventCard } from '../../../../core/models';
import { CustomerEventService } from '../../data-access/customer-event.service';

@Component({
  imports: [RouterLink], selector: 'app-home-page', styleUrl: './home-page.scss', templateUrl: './home-page.html',
})
export class HomePage implements OnInit {
  private readonly eventService = inject(CustomerEventService);
  readonly categories = [
    { name: 'Âm nhạc', icon: '♫', tone: 'music' }, { name: 'Nghệ thuật', icon: '✳', tone: 'art' },
    { name: 'Ẩm thực', icon: '◉', tone: 'food' }, { name: 'Hội thảo', icon: '▤', tone: 'talks' },
    { name: 'Ngoài trời', icon: '☼', tone: 'outdoor' },
  ];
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

  ngOnInit(): void { this.eventService.loadEvents(); }
  selectCategory(category: string): void {
    this.selectedCategory.set(category);
    document.getElementById('events')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
  updateSearch(event: Event): void { this.searchTerm.set((event.target as HTMLInputElement).value); }
}
