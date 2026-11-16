import { Injectable, signal } from '@angular/core';

export type AdminEventStatus = 'PUBLISHED' | 'CANCELLED' | 'COMPLETED';

export interface AdminEvent {
  id: number;
  title: string;
  category: string;
  date: string;
  venue: string;
  status: AdminEventStatus;
  sold: number;
  revenue: number;
  image: string;
  reason?: string;
  tickets: { name: string; price: number; capacity: number; sold: number }[];
}

@Injectable({ providedIn: 'root' })
export class AdminEventService {
  readonly events = signal<AdminEvent[]>([
    { id: 1, title: 'Saigon Rooftop Sessions', category: 'Âm nhạc', date: '24/10/2026 · 19:30', venue: 'The Lighthouse Rooftop', status: 'PUBLISHED', sold: 284, revenue: 99400000, image: 'https://images.unsplash.com/photo-1501386761578-eac5c94b800a?auto=format&fit=crop&w=1000&q=85', tickets: [{ name: 'Vé tiêu chuẩn', price: 350000, capacity: 350, sold: 220 }, { name: 'Vé ưu tiên', price: 590000, capacity: 100, sold: 64 }] },
    { id: 2, title: 'The Art of Slow Living', category: 'Nghệ thuật', date: '25/10/2026 · 10:00', venue: 'The Factory Contemporary Arts', status: 'PUBLISHED', sold: 126, revenue: 27000000, image: 'https://images.unsplash.com/photo-1579783902614-a3fb3927b6a5?auto=format&fit=crop&w=1000&q=85', tickets: [{ name: 'Vé tham quan', price: 180000, capacity: 180, sold: 96 }, { name: 'Vé workshop', price: 320000, capacity: 60, sold: 30 }] },
    { id: 3, title: 'Taste of Saigon: The Market', category: 'Ẩm thực', date: '31/10/2026 · 16:00', venue: 'Bason Riverside Park', status: 'PUBLISHED', sold: 412, revenue: 0, image: 'https://images.unsplash.com/photo-1555939594-58d7cb561ad1?auto=format&fit=crop&w=1000&q=85', tickets: [{ name: 'Vé vào cửa', price: 0, capacity: 600, sold: 412 }] },
    { id: 4, title: 'Design Futures Vietnam', category: 'Hội thảo', date: '06/11/2026 · 09:00', venue: 'Thiskyhall Sala Convention', status: 'CANCELLED', sold: 75, revenue: 36750000, image: 'https://images.unsplash.com/photo-1540575467063-178a50c2df87?auto=format&fit=crop&w=1000&q=85', reason: 'Địa điểm tổ chức phát sinh vấn đề kỹ thuật.', tickets: [{ name: 'Vé thường', price: 490000, capacity: 300, sold: 75 }] },
    { id: 5, title: 'Chạm vào thiên nhiên', category: 'Ngoài trời', date: '08/11/2026 · 07:00', venue: 'The Green Farm', status: 'PUBLISHED', sold: 90, revenue: 19800000, image: 'https://images.unsplash.com/photo-1470252649378-9c29740c9fa8?auto=format&fit=crop&w=1000&q=85', tickets: [{ name: 'Vé trải nghiệm', price: 220000, capacity: 150, sold: 90 }] },
  ]);

  cancelEvent(id: number, reason: string): void {
    this.events.update(events => events.map(event => event.id === id
      ? { ...event, status: 'CANCELLED', reason }
      : event));
  }
}
