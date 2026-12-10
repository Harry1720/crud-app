export interface CustomerEvent {
  id: string;
  title: string;
  category: string;
  date: string;
  dateValue: string;
  venue: string;
  city: string;
  price: number | null;
  image: string;
  badge?: string;
  description: string;
  tickets: { name: string; description: string; price: number; remaining: number }[];
}

export interface CustomerCategory {
  name: string;
  icon: string;
  count: number;
  tone: string;
  image: string;
  description: string;
}

export interface CustomerProfile {
  id: string;
  firstName: string;
  lastName: string;
  fullName: string;
  email: string;
  phone: string;
  birthDate: string;
  gender: string;
  avatarUrl: string;
}

export interface CustomerNotification {
  id: number;
  type: string;
  icon: string;
  title: string;
  text: string;
  time: string;
  date: string;
  unread: boolean;
  link: string;
}

export interface CustomerBooking {
  id: string;
  event: CustomerEvent;
  ticket: string;
  quantity: number;
  status: string;
  statusClass: string;
}
