import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiResponse, Category } from '../../core/models';
import { AuthService } from '../../core/services/auth.service';
import { CategoryApiService } from '../../core/services/category-api.service';
import { CustomerEventService } from '../customer/data-access/customer-event.service';

@Component({
  selector: 'app-staff-workspace',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <main class="staff-shell">
      <header class="staff-topbar"><a class="staff-brand" routerLink="/">eventra<span>.</span></a><span>KHÔNG GIAN NỘI BỘ · QUYỀN THEO VAI TRÒ</span><a class="staff-return" routerLink="/">Về trang khách hàng <b>↗</b></a></header>
      <section class="staff-content"><div class="staff-heading"><span>EVENTRA WORKSPACE</span><h1>Sự kiện & danh mục</h1><p>Sự kiện đã xuất bản và danh mục đang hoạt động chỉ để xem. Maker có thể tạo sự kiện mới.</p></div>
        <nav class="staff-tabs"><button type="button" [class.active]="tab() === 'events'" (click)="tab.set('events')">Sự kiện <b>{{ events().length }}</b></button><button type="button" [class.active]="tab() === 'categories'" (click)="tab.set('categories')">Danh mục <b>{{ categories().length }}</b></button>@if (isMaker) { <button type="button" [class.active]="tab() === 'create'" (click)="tab.set('create')">Tạo sự kiện <b>＋</b></button> }</nav>
        @if (tab() === 'events') {
          @if (eventsLoading()) { <p role="status">Đang tải sự kiện…</p> }
          @else if (eventsError()) { <p role="alert">{{ eventsError() }}</p> }
          @else { <div class="staff-list">@for (event of events(); track event.id) { <article><img [src]="event.image" [alt]="event.title"><div><small>{{ event.category }} · {{ event.dateValue | date:'dd/MM/yyyy' }}</small><h2>{{ event.title }}</h2><p>{{ event.venue }}</p></div><span class="staff-status">Đã xuất bản</span></article> } @empty { <p>Chưa có sự kiện đang hoạt động.</p> }</div> }
        } @else if (tab() === 'categories') {
          @if (categoriesLoading()) { <p role="status">Đang tải danh mục…</p> }
          @else if (categoriesError()) { <p role="alert">{{ categoriesError() }}</p> }
          @else { <div class="staff-category-list">@for (category of categories(); track category.id) { <article><div><small>DANH MỤC ĐANG HOẠT ĐỘNG</small><h2>{{ category.name }}</h2><p>{{ category.description || 'Chưa có mô tả.' }}</p></div><span>ACTIVE</span></article> } @empty { <p>Chưa có danh mục đang hoạt động.</p> }</div> }
        } @else if (isMaker) {
          <section class="staff-create-panel"><div class="staff-create-heading"><div><small>MAKER · TẠO BẢN NHÁP</small><h2>Thông tin sự kiện mới</h2><p>Sau khi tạo, bạn có thể gửi sự kiện vào quy trình Camunda để Checker xem xét.</p></div></div>
            @if (createMessage()) { <p class="staff-success" role="status">{{ createMessage() }}</p> }
            @if (createdDraft(); as draft) { <div class="staff-draft-confirm"><span><b>{{ draft.title }}</b><small>Mã sự kiện: {{ draft.id }} · Bản nháp</small></span><button type="button" [disabled]="submittingDraft()" (click)="submitForReview()">{{ submittingDraft() ? 'Đang gửi…' : 'Gửi Checker duyệt' }}</button></div> }
            @if (createError()) { <p class="staff-error" role="alert">{{ createError() }}</p> }
            <form class="staff-create-form" (submit)="createEvent($event)">
              <label>Tên sự kiện<input name="title" maxlength="255" required></label>
              <label>Danh mục<select name="categoryId" required><option value="">Chọn danh mục active</option>@for (category of categories(); track category.id) { <option [value]="category.id">{{ category.name }}</option> }</select></label>
              <label class="wide">Mô tả<textarea name="description" rows="4"></textarea></label>
              <label>Địa điểm<input name="location" maxlength="255" required></label>
              <label>Sức chứa<input name="capacity" type="number" min="1" required></label>
              <label class="wide">URL ảnh banner<input name="bannerImageUrl" type="url" maxlength="500" placeholder="https://..." required></label>
              <label>Bắt đầu sự kiện<input name="startDatetime" type="datetime-local" required></label>
              <label>Kết thúc sự kiện<input name="endDatetime" type="datetime-local" required></label>
              <label>Mở đăng ký<input name="registrationStart" type="datetime-local" required></label>
              <label>Đóng đăng ký<input name="registrationEnd" type="datetime-local" required></label>
              <button class="staff-submit" type="submit" [disabled]="creating() || categoriesLoading() || !categories().length">{{ creating() ? 'Đang tạo…' : 'Tạo sự kiện nháp' }}</button>
            </form>
          </section>
        }
      </section>
    </main>
  `,
  styles: [`
    :host{display:block;min-height:100vh;background:#f8f7fb;color:#272632;font-family:inherit}.staff-shell{min-height:100vh}.staff-topbar{height:72px;background:#fff;border-bottom:1px solid #eceaf2;display:flex;align-items:center;padding:0 max(24px,calc((100vw - 1120px)/2));gap:28px}.staff-brand{font-size:22px;font-weight:800;color:#282633;text-decoration:none}.staff-brand span{color:#7058e8}.staff-topbar>span{font-size:10px;letter-spacing:1.2px;color:#888696}.staff-return{margin-left:auto;color:#5b49bc;text-decoration:none;font-size:13px;font-weight:700;border:1px solid #e7e3f5;border-radius:9px;padding:10px 14px}.staff-content{max-width:1120px;margin:auto;padding:54px 24px}.staff-heading>span{font-size:11px;letter-spacing:1.5px;color:#7058e8;font-weight:800}.staff-heading h1{font-size:34px;margin:10px 0}.staff-heading p{color:#777583}.staff-tabs{display:flex;gap:10px;border-bottom:1px solid #e8e6ee;margin:32px 0 18px}.staff-tabs button{padding:12px 16px;border:0;background:none;color:#777583;font-weight:700;cursor:pointer;border-bottom:2px solid transparent}.staff-tabs button.active{color:#604dcc;border-color:#7058e8}.staff-tabs b{margin-left:7px}.staff-list,.staff-category-list{display:grid;gap:12px}.staff-list article,.staff-category-list article{display:flex;align-items:center;gap:18px;background:#fff;border:1px solid #eeedf2;border-radius:14px;padding:14px}.staff-list img{width:110px;height:78px;object-fit:cover;border-radius:9px}.staff-list article>div,.staff-category-list article>div{flex:1}.staff-list small,.staff-category-list small{font-size:10px;letter-spacing:.7px;color:#777583}.staff-list h2,.staff-category-list h2{font-size:17px;margin:5px 0}.staff-list p,.staff-category-list p{margin:0;color:#777583;font-size:13px}.staff-status,.staff-category-list article>span{font-size:11px;color:#31815b;background:#e9f7ef;padding:7px 10px;border-radius:99px;font-weight:700}.staff-create-panel{background:#fff;border:1px solid #eeedf2;border-radius:16px;padding:26px}.staff-create-heading h2{margin:7px 0}.staff-create-heading small{font-size:10px;letter-spacing:1px;color:#7058e8;font-weight:800}.staff-create-heading p{margin:0 0 22px;color:#777583}.staff-create-form{display:grid;grid-template-columns:1fr 1fr;gap:16px}.staff-create-form label{display:grid;gap:7px;color:#555361;font-size:13px;font-weight:700}.staff-create-form .wide{grid-column:1/-1}.staff-create-form input,.staff-create-form select,.staff-create-form textarea{width:100%;box-sizing:border-box;border:1px solid #e3e1e9;border-radius:9px;padding:11px 12px;font:inherit;color:#272632;background:#fff}.staff-create-form textarea{resize:vertical}.staff-submit,.staff-draft-confirm button{justify-self:start;border:0;border-radius:9px;padding:12px 17px;background:#7058e8;color:#fff;font-weight:700;cursor:pointer}.staff-submit:disabled,.staff-draft-confirm button:disabled{opacity:.55;cursor:wait}.staff-success{padding:12px 14px;background:#eaf7ef;color:#28784f;border-radius:9px}.staff-error{padding:12px 14px;background:#fff0ef;color:#a23232;border-radius:9px}.staff-draft-confirm{display:flex;justify-content:space-between;align-items:center;gap:16px;padding:15px;background:#f7f5ff;border:1px solid #e9e4ff;border-radius:10px;margin:12px 0 18px}.staff-draft-confirm span{display:grid;gap:5px}.staff-draft-confirm small{color:#777583}@media(max-width:650px){.staff-topbar{padding:0 16px;gap:10px}.staff-topbar>span{display:none}.staff-content{padding:32px 16px}.staff-list article{align-items:flex-start;flex-wrap:wrap}.staff-list img{width:80px;height:64px}.staff-create-panel{padding:18px}.staff-create-form{grid-template-columns:1fr}.staff-create-form .wide{grid-column:auto}.staff-draft-confirm{align-items:flex-start;flex-direction:column}}
  `],
})
export class StaffWorkspace implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly eventApi = inject(CustomerEventService);
  private readonly categoryApi = inject(CategoryApiService);
  readonly isMaker = this.auth.hasAnyRole(['MAKER']);
  readonly tab = signal<'events' | 'categories' | 'create'>('events');
  readonly events = this.eventApi.events;
  readonly eventsLoading = this.eventApi.loading;
  readonly eventsError = this.eventApi.error;
  readonly categories = signal<Category[]>([]);
  readonly categoriesLoading = signal(false);
  readonly categoriesError = signal('');
  readonly creating = signal(false);
  readonly createError = signal('');
  readonly createMessage = signal('');
  readonly createdDraft = signal<{ id: string; title: string } | null>(null);
  readonly submittingDraft = signal(false);
  ngOnInit(): void {
    this.eventApi.loadEvents();
    this.categoriesLoading.set(true);
    this.categoryApi.getActiveCategories().subscribe({
      next: result => { this.categories.set(result); this.categoriesLoading.set(false); },
      error: () => { this.categoriesError.set('Không tải được danh mục.'); this.categoriesLoading.set(false); },
    });
  }

  createEvent(event: Event): void {
    event.preventDefault();
    const form = event.currentTarget as HTMLFormElement;
    const values = new FormData(form);
    const toIso = (name: string) => new Date(String(values.get(name))).toISOString();
    this.createError.set('');
    this.createMessage.set('');
    this.creating.set(true);
    this.http.post<ApiResponse<{ id: string; title: string }>>('http://localhost:8080/api/events', {
      title: values.get('title'),
      description: values.get('description'),
      categoryId: Number(values.get('categoryId')),
      location: values.get('location'),
      capacity: Number(values.get('capacity')),
      bannerImageUrl: values.get('bannerImageUrl'),
      startDatetime: toIso('startDatetime'),
      endDatetime: toIso('endDatetime'),
      registrationStart: toIso('registrationStart'),
      registrationEnd: toIso('registrationEnd'),
    }).subscribe({
      next: response => {
        const draft = response.result;
        if (draft) {
          this.createdDraft.set(draft);
          this.createMessage.set('Đã tạo sự kiện ở trạng thái bản nháp.');
          form.reset();
        }
        this.creating.set(false);
      },
      error: error => {
        this.createError.set(error.error?.message || 'Không tạo được sự kiện. Hãy kiểm tra thông tin và thử lại.');
        this.creating.set(false);
      },
    });
  }

  submitForReview(): void {
    const draft = this.createdDraft();
    if (!draft || this.submittingDraft()) return;
    this.submittingDraft.set(true);
    this.createError.set('');
    this.http.patch<ApiResponse<unknown>>(`http://localhost:8080/api/events/${draft.id}/submit`, {}).subscribe({
      next: () => {
        this.createMessage.set('Đã gửi sự kiện vào quy trình Camunda để chờ Checker duyệt.');
        this.createdDraft.set(null);
        this.submittingDraft.set(false);
      },
      error: error => {
        this.createError.set(error.error?.message || 'Không gửi được sự kiện đi duyệt.');
        this.submittingDraft.set(false);
      },
    });
  }
}
