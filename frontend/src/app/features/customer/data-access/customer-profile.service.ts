import { Injectable, signal } from '@angular/core';
import { CustomerProfile } from '../models/customer.models';

@Injectable({ providedIn: 'root' })
export class CustomerProfileService {
  readonly profile = signal<CustomerProfile>({
    fullName: 'Nguyễn Minh Anh',
    email: 'minhanh@example.com',
    phone: '090 123 4567',
    birthDate: '1998-06-18',
    gender: 'Nữ',
    address: 'Quận 3, TP. Hồ Chí Minh',
  });

  update(field: keyof CustomerProfile, value: string): void {
    this.profile.update(current => ({ ...current, [field]: value }));
  }
}
