import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CustomerEventService } from '../../data-access/customer-event.service';

@Component({
  selector: 'app-category-page',
  imports: [CommonModule, RouterLink],
  templateUrl: './category-page.html',
})
export class CategoryPage {
  readonly categories = inject(CustomerEventService).categories;
}
