import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CustomerEvent } from '../../models/customer.models';
import { CustomerEventService, EventGalleryImage } from '../../data-access/customer-event.service';
import { formatCustomerPrice } from '../../shared/customer-format';
import { ImagePreview } from '../../../../shared/image-preview/image-preview';

@Component({ selector: 'app-event-detail-page', imports: [CommonModule, RouterLink, ImagePreview], templateUrl: './event-detail-page.html' })
export class EventDetailPage {
  private readonly route = inject(ActivatedRoute);
  private readonly eventService = inject(CustomerEventService);
  readonly currentEvent = signal<CustomerEvent | null>(null);
  readonly galleryImages = signal<EventGalleryImage[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly selectedTicket = signal('');
  readonly formatPrice = formatCustomerPrice;
  readonly currentTicket = computed(() => this.currentEvent()?.tickets.find(ticket => ticket.name === this.selectedTicket()) ?? this.currentEvent()?.tickets[0] ?? null);

  constructor() {
    this.route.paramMap.subscribe(params => {
      const id = params.get('id');
      if (!id) return;
      this.loading.set(true); this.error.set(''); this.currentEvent.set(null); this.galleryImages.set([]);
      this.eventService.getEvent(id).subscribe({
        next: response => {
          const event = response.result;
          if (!event) { this.error.set('Không tìm thấy sự kiện.'); this.loading.set(false); return; }
          this.eventService.getEventImages(id).subscribe({
            next: imgRes => this.galleryImages.set(imgRes.result ?? []),
            error: () => this.galleryImages.set([]),
          });
          this.eventService.getTickets(id).subscribe({
            next: tickets => {
              this.currentEvent.set(this.eventService.mapEvent(event, tickets));
              this.selectedTicket.set(''); this.loading.set(false);
            },
            error: () => { this.currentEvent.set(this.eventService.mapEvent(event)); this.loading.set(false); },
          });
        },
        error: () => { this.error.set('Sự kiện không tồn tại hoặc chưa được xuất bản.'); this.loading.set(false); },
      });
    });
  }
  selectTicket(name: string): void { this.selectedTicket.set(name); }
}
