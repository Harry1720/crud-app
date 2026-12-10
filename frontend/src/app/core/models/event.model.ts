export type AdminEventStatus = 'DRAFT' | 'PENDING_APPROVAL' | 'PUBLISHED' | 'REJECTED' | 'CANCELLED' | 'COMPLETED';

export interface AdminEvent {
  id: string;
  title: string;
  category: string;
  date: string;
  venue: string;
  status: AdminEventStatus;
  capacity: number;
  image: string;
  description: string;
  reason?: string;
}

export interface EventCard {
  id: string;
  title: string;
  category: string;
  date: string;
  day: string;
  month: string;
  venue: string;
  city: string;
  price: string;
  image: string;
  tone: string;
  badge?: string;
}
