import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiResponse, Category } from '../../core/models';
import { AuthService } from '../../core/services/auth.service';
import { CategoryApiService } from '../../core/services/category-api.service';
import { CustomerEventService } from '../customer/data-access/customer-event.service';
import { environment } from '../../../environments/environment';
import { UiFeedbackService } from '../../core/services/ui-feedback.service';

interface ReviewEvent {
  id: string;
  title: string;
  location: string;
  bannerImageUrl: string | null;
  startDatetime: string;
  status: string;
}
interface MakerEvent {
  id: string; title: string; description: string; categoryId: number; categoryName: string;
  location: string; capacity: number; bannerImageUrl: string | null; startDatetime: string;
  endDatetime: string; registrationStart: string; registrationEnd: string; status: string;
}

interface DraftTicket {
  ticketID: string;
  ticketName: string;
  price: number;
  quantityTotal: number;
  quantitySold?: number;
  quantityHeld?: number;
  maxPerBooking?: number;
}

@Component({
  selector: 'app-staff-workspace',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <main class="staff-shell">
      <header class="staff-topbar"><a class="staff-brand" routerLink="/">eventra<span>.</span></a><span>KHÔNG GIAN NỘI BỘ · QUYỀN THEO VAI TRÒ</span><a class="staff-return" routerLink="/">Về trang khách hàng <b>↗</b></a></header>
      <section class="staff-content"><div class="staff-heading"><span>EVENTRA WORKSPACE</span><h1>Sự kiện & danh mục</h1><p>Quản lý sự kiện của bạn, duyệt sự kiện và xem các danh mục đang hoạt động.</p></div>
        <nav class="staff-tabs"><button type="button" [class.active]="tab() === 'events'" (click)="tab.set('events')">{{ isMaker ? 'Sự kiện của tôi' : 'Sự kiện' }} <b>{{ isMaker ? myEvents().length : events().length }}</b></button><button type="button" [class.active]="tab() === 'categories'" (click)="tab.set('categories')">Danh mục <b>{{ categories().length }}</b></button>@if (isMaker) { <button type="button" [class.active]="tab() === 'create'" (click)="startCreate()">Tạo sự kiện <b>＋</b></button> } @if (isChecker) { <button type="button" [class.active]="tab() === 'review'" (click)="tab.set('review')">Hàng chờ duyệt <b>{{ reviewEvents().length }}</b></button> }</nav>
        @if (tab() === 'events') {
          @if (isMaker) {
            @if (myEventsLoading()) { <p role="status">Đang tải sự kiện của bạn…</p> }
            @else if (myEventsError()) { <p role="alert">{{ myEventsError() }}</p> }
            @else { <div class="staff-list">@for (event of myEvents(); track event.id) { <article><img [src]="event.bannerImageUrl || '/event-placeholder.svg'" [alt]="event.title"><div><small>{{ event.categoryName }} · {{ event.startDatetime | date:'dd/MM/yyyy HH:mm' }}</small><h2>{{ event.title }}</h2><p>{{ event.location }} · {{ event.status }}</p></div><a class="review-button" [routerLink]="['/maker/events', event.id]">Xem chi tiết</a>@if (event.status === 'DRAFT' || event.status === 'REJECTED') { <button type="button" class="review-button" (click)="editEvent(event)">Sửa</button><button type="button" class="review-button reject" (click)="deleteEvent(event)">Xóa</button> }</article> } @empty { <p>Bạn chưa tạo sự kiện nào.</p> }</div> }
          } @else {
          @if (eventsLoading()) { <p role="status">Đang tải sự kiện…</p> }
          @else if (eventsError()) { <p role="alert">{{ eventsError() }}</p> }
          @else { <div class="staff-list">@for (event of events(); track event.id) { <article><img [src]="event.image" [alt]="event.title"><div><small>{{ event.category }} · {{ event.dateValue | date:'dd/MM/yyyy' }}</small><h2>{{ event.title }}</h2><p>{{ event.venue }}</p></div><span class="staff-status">Đã xuất bản</span></article> } @empty { <p>Chưa có sự kiện đang hoạt động.</p> }</div> }
          }
        } @else if (tab() === 'review' && isChecker) {
          @if (reviewLoading()) { <p role="status">Đang tải hàng chờ duyệt…</p> }
          @else if (reviewError()) { <p role="alert">{{ reviewError() }}</p> }
          @else { <div class="staff-list">@for (event of reviewEvents(); track event.id) { <article><img [src]="event.bannerImageUrl || '/event-placeholder.svg'" [alt]="event.title"><div><small>CHỜ DUYỆT · {{ event.startDatetime | date:'dd/MM/yyyy' }}</small><h2>{{ event.title }}</h2><p>{{ event.location }}</p></div><a class="review-button" [routerLink]="['/checker/events', event.id]">Xem hồ sơ</a><button type="button" class="review-button" [disabled]="reviewingId() === event.id" (click)="reviewEvent(event, true)">Duyệt</button><button type="button" class="review-button reject" [disabled]="reviewingId() === event.id" (click)="reviewEvent(event, false)">Từ chối</button></article> } @empty { <p>Không có sự kiện đang chờ duyệt.</p> }</div> }
        } @else if (tab() === 'categories') {
          @if (categoriesLoading()) { <p role="status">Đang tải danh mục…</p> }
          @else if (categoriesError()) { <p role="alert">{{ categoriesError() }}</p> }
          @else { <div class="staff-category-list">@for (category of categories(); track category.id) { <article><div><small>DANH MỤC ĐANG HOẠT ĐỘNG</small><h2>{{ category.name }}</h2><p>{{ category.description || 'Chưa có mô tả.' }}</p></div><span>ACTIVE</span></article> } @empty { <p>Chưa có danh mục đang hoạt động.</p> }</div> }
        } @else if (isMaker) {
          <section class="staff-create-panel"><div class="staff-create-heading"><div><small>MAKER · {{ editingEvent() ? 'CHỈNH SỬA BẢN NHÁP' : 'TẠO BẢN NHÁP' }}</small><h2>{{ editingEvent() ? 'Cập nhật thông tin sự kiện' : 'Thông tin sự kiện mới' }}</h2><p>Sau khi lưu, hãy quản lý hạng vé và gửi sự kiện vào quy trình để Checker xem xét.</p></div></div>
            @if (createMessage()) { <p class="staff-success" role="status">{{ createMessage() }}</p> }
            @if (createdDraft(); as draft) { <div class="staff-draft-confirm"><span><b>{{ draft.title }}</b><small>Mã sự kiện: {{ draft.id }} · Bản nháp</small></span><button type="button" [disabled]="submittingDraft()" (click)="submitForReview()">{{ submittingDraft() ? 'Đang gửi…' : 'Gửi Checker duyệt' }}</button></div>
              <div class="draft-ticket-box"><h3>Hạng vé của bản nháp</h3><p>Thêm ít nhất một hạng vé trước khi gửi duyệt để khách có thể đặt vé sau khi sự kiện được xuất bản.</p>
                @for (ticket of draftTickets(); track ticket.ticketID) { <div class="draft-ticket-row"><b>{{ ticket.ticketName }}</b><span>{{ ticket.quantityTotal }} vé · {{ ticket.price | number }}đ <button type="button" (click)="editDraftTicket(ticket)">Sửa</button> <button type="button" (click)="deleteDraftTicket(ticket)">Xóa</button></span></div> }
                <form class="draft-ticket-form" (submit)="createDraftTicket($event)"><label>Tên hạng vé<input name="ticketName" maxlength="255" required></label><label>Giá (VND)<input name="price" type="number" min="0" required></label><label>Số lượng<input name="quantityTotal" type="number" min="1" required></label><label>Tối đa mỗi đơn<input name="maxPerBooking" type="number" min="1" required></label><button type="submit" [disabled]="creatingTicket()">{{ creatingTicket() ? 'Đang lưu…' : 'Thêm hạng vé' }}</button></form>
              </div>
              <div class="draft-ticket-box"><h3>Ảnh và hồ sơ sự kiện</h3><div class="draft-ticket-form"><label>Ảnh thư viện<input type="file" accept="image/*" (change)="uploadGalleryImage($event)"></label><label>Loại tài liệu<select #docType><option value="PERMIT">Giấy phép</option><option value="OTHER">Khác</option></select></label><label>Tài liệu đính kèm<input type="file" (change)="uploadDocument($event, docType.value)"></label></div></div>
            }
            @if (createError()) { <p class="staff-error" role="alert">{{ createError() }}</p> }
            <form class="staff-create-form" (submit)="createEvent($event)">
              <label>Tên sự kiện<input name="title" maxlength="255" [value]="editingEvent()?.title || ''" required></label>
              <label>Danh mục<select name="categoryId" [value]="editingEvent()?.categoryId || ''" required><option value="">Chọn danh mục active</option>@for (category of categories(); track category.id) { <option [value]="category.id">{{ category.name }}</option> }</select></label>
              <label class="wide">Mô tả<textarea name="description" rows="4">{{ editingEvent()?.description || '' }}</textarea></label>
              <label>Địa điểm<input name="location" maxlength="255" [value]="editingEvent()?.location || ''" required></label>
              <label>Sức chứa<input name="capacity" type="number" min="1" [value]="editingEvent()?.capacity || ''" required></label>
              <label class="wide">URL ảnh banner (hoặc tải ảnh bên dưới)<input name="bannerImageUrl" type="url" maxlength="500" [value]="editingEvent()?.bannerImageUrl || ''" placeholder="https://..."></label>
              <label>Ảnh banner<input name="bannerFile" type="file" accept="image/*"></label>
              <label>Bắt đầu sự kiện<input name="startDatetime" type="datetime-local" [value]="toLocalDateTime(editingEvent()?.startDatetime)" required></label>
              <label>Kết thúc sự kiện<input name="endDatetime" type="datetime-local" [value]="toLocalDateTime(editingEvent()?.endDatetime)" required></label>
              <label>Mở đăng ký<input name="registrationStart" type="datetime-local" [value]="toLocalDateTime(editingEvent()?.registrationStart)" required></label>
              <label>Đóng đăng ký<input name="registrationEnd" type="datetime-local" [value]="toLocalDateTime(editingEvent()?.registrationEnd)" required></label>
              <button class="staff-submit" type="submit" [disabled]="creating() || categoriesLoading() || !categories().length">{{ creating() ? 'Đang lưu…' : (editingEvent() ? 'Lưu thay đổi' : 'Tạo sự kiện nháp') }}</button>
            </form>
          </section>
        }
      </section>
    </main>
  `,
  styles: [`
    :host{display:block;min-height:100vh;background:#f8f7fb;color:#272632;font-family:inherit}.staff-shell{min-height:100vh}.staff-topbar{height:72px;background:#fff;border-bottom:1px solid #eceaf2;display:flex;align-items:center;padding:0 max(24px,calc((100vw - 1120px)/2));gap:28px}.staff-brand{font-size:22px;font-weight:800;color:#282633;text-decoration:none}.staff-brand span{color:#7058e8}.staff-topbar>span{font-size:10px;letter-spacing:1.2px;color:#888696}.staff-return{margin-left:auto;color:#5b49bc;text-decoration:none;font-size:13px;font-weight:700;border:1px solid #e7e3f5;border-radius:9px;padding:10px 14px}.staff-content{max-width:1120px;margin:auto;padding:54px 24px}.staff-heading>span{font-size:11px;letter-spacing:1.5px;color:#7058e8;font-weight:800}.staff-heading h1{font-size:34px;margin:10px 0}.staff-heading p{color:#777583}.staff-tabs{display:flex;gap:10px;border-bottom:1px solid #e8e6ee;margin:32px 0 18px}.staff-tabs button{padding:12px 16px;border:0;background:none;color:#777583;font-weight:700;cursor:pointer;border-bottom:2px solid transparent}.staff-tabs button.active{color:#604dcc;border-color:#7058e8}.staff-tabs b{margin-left:7px}.staff-list,.staff-category-list{display:grid;gap:12px}.staff-list article,.staff-category-list article{display:flex;align-items:center;gap:18px;background:#fff;border:1px solid #eeedf2;border-radius:14px;padding:14px}.staff-list img{width:110px;height:78px;object-fit:cover;border-radius:9px}.staff-list article>div,.staff-category-list article>div{flex:1}.staff-list small,.staff-category-list small{font-size:10px;letter-spacing:.7px;color:#777583}.staff-list h2,.staff-category-list h2{font-size:17px;margin:5px 0}.staff-list p,.staff-category-list p{margin:0;color:#777583;font-size:13px}.staff-status,.staff-category-list article>span{font-size:11px;color:#31815b;background:#e9f7ef;padding:7px 10px;border-radius:99px;font-weight:700}.review-button{border:0;border-radius:8px;padding:9px 12px;background:#7058e8;color:#fff;font-weight:700;cursor:pointer}.review-button.reject{background:#fff0ef;color:#a23232}.review-button:disabled{opacity:.55;cursor:wait}.staff-create-panel{background:#fff;border:1px solid #eeedf2;border-radius:16px;padding:26px}.staff-create-heading h2{margin:7px 0}.staff-create-heading small{font-size:10px;letter-spacing:1px;color:#7058e8;font-weight:800}.staff-create-heading p{margin:0 0 22px;color:#777583}.staff-create-form{display:grid;grid-template-columns:1fr 1fr;gap:16px}.staff-create-form label{display:grid;gap:7px;color:#555361;font-size:13px;font-weight:700}.staff-create-form .wide{grid-column:1/-1}.staff-create-form input,.staff-create-form select,.staff-create-form textarea{width:100%;box-sizing:border-box;border:1px solid #e3e1e9;border-radius:9px;padding:11px 12px;font:inherit;color:#272632;background:#fff}.staff-create-form textarea{resize:vertical}.staff-submit,.staff-draft-confirm button{justify-self:start;border:0;border-radius:9px;padding:12px 17px;background:#7058e8;color:#fff;font-weight:700;cursor:pointer}.staff-submit:disabled,.staff-draft-confirm button:disabled{opacity:.55;cursor:wait}.staff-success{padding:12px 14px;background:#eaf7ef;color:#28784f;border-radius:9px}.staff-error{padding:12px 14px;background:#fff0ef;color:#a23232;border-radius:9px}.staff-draft-confirm{display:flex;justify-content:space-between;align-items:center;gap:16px;padding:15px;background:#f7f5ff;border:1px solid #e9e4ff;border-radius:10px;margin:12px 0 18px}.staff-draft-confirm span{display:grid;gap:5px}.staff-draft-confirm small{color:#777583}.draft-ticket-box{border:1px solid #eeeaf7;border-radius:12px;padding:16px;margin:16px 0;background:#fcfbff}.draft-ticket-box h3{margin:0 0 6px;font-size:16px}.draft-ticket-box>p{margin:0 0 12px;color:#777583;font-size:13px}.draft-ticket-row{display:flex;justify-content:space-between;padding:9px 0;border-top:1px solid #eeeaf7;font-size:13px}.draft-ticket-form{display:grid;grid-template-columns:repeat(4,minmax(0,1fr)) auto;gap:10px;align-items:end;margin-top:12px}.draft-ticket-form label{display:grid;gap:6px;font-size:12px;color:#555361}.draft-ticket-form input{width:100%;box-sizing:border-box;border:1px solid #e3e1e9;border-radius:8px;padding:9px;font:inherit}.draft-ticket-form button{border:0;border-radius:8px;padding:10px 12px;background:#7058e8;color:#fff;font-weight:700}.draft-ticket-form button:disabled{opacity:.55}@media(max-width:750px){.draft-ticket-form{grid-template-columns:1fr 1fr}.draft-ticket-form button{grid-column:1/-1;justify-self:start}}@media(max-width:650px){.staff-topbar{padding:0 16px;gap:10px}.staff-topbar>span{display:none}.staff-content{padding:32px 16px}.staff-list article{align-items:flex-start;flex-wrap:wrap}.staff-list img{width:80px;height:64px}.staff-create-panel{padding:18px}.staff-create-form{grid-template-columns:1fr}.staff-create-form .wide{grid-column:auto}.staff-draft-confirm{align-items:flex-start;flex-direction:column}}
  `],
})
export class StaffWorkspace implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly eventApi = inject(CustomerEventService);
  private readonly categoryApi = inject(CategoryApiService);
  private readonly feedback = inject(UiFeedbackService);
  readonly isMaker = this.auth.hasAnyRole(['MAKER']);
  readonly isChecker = this.auth.hasAnyRole(['CHECKER']);
  readonly tab = signal<'events' | 'categories' | 'create' | 'review'>('events');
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
  readonly editingEvent = signal<MakerEvent | null>(null);
  readonly submittingDraft = signal(false);
  readonly reviewEvents = signal<ReviewEvent[]>([]);
  readonly myEvents = signal<MakerEvent[]>([]);
  readonly myEventsLoading = signal(false);
  readonly myEventsError = signal('');
  readonly reviewLoading = signal(false);
  readonly reviewError = signal('');
  readonly reviewingId = signal('');
  readonly draftTickets = signal<DraftTicket[]>([]);
  readonly creatingTicket = signal(false);
  ngOnInit(): void {
    this.eventApi.loadEvents();
    if (this.isMaker) this.loadMyEvents();
    if (this.isChecker) this.loadReviewQueue();
    this.categoriesLoading.set(true);
    this.categoryApi.getActiveCategories().subscribe({
      next: result => { this.categories.set(result); this.categoriesLoading.set(false); },
      error: () => { this.categoriesError.set('Không tải được danh mục.'); this.categoriesLoading.set(false); },
    });
  }

  private loadMyEvents(): void {
    this.myEventsLoading.set(true);
    this.myEventsError.set('');
    this.http.get<ApiResponse<MakerEvent[]>>(`${environment.apiUrl}/events`).subscribe({
      next: response => { this.myEvents.set(response.result ?? []); this.myEventsLoading.set(false); },
      error: error => { this.myEventsError.set(error.error?.message || 'Không tải được sự kiện của bạn.'); this.myEventsLoading.set(false); },
    });
  }

  startCreate(): void { this.editingEvent.set(null); this.createdDraft.set(null); this.draftTickets.set([]); this.tab.set('create'); }

  editEvent(event: MakerEvent): void {
    this.editingEvent.set(event);
    this.createdDraft.set({ id: event.id, title: event.title });
    this.draftTickets.set([]);
    this.http.get<ApiResponse<DraftTicket[]>>(`${environment.apiUrl}/events/${event.id}/tickets`).subscribe({
      next: response => this.draftTickets.set(response.result ?? []),
      error: () => this.createError.set('Không tải được hạng vé của sự kiện.'),
    });
    this.createError.set(''); this.createMessage.set(''); this.tab.set('create');
  }

  async deleteEvent(event: MakerEvent): Promise<void> {
    if (!await this.feedback.confirm(`Xóa bản nháp “${event.title}”?`)) return;
    this.http.delete<ApiResponse<void>>(`${environment.apiUrl}/events/${event.id}`).subscribe({
      next: () => { this.myEvents.update(items => items.filter(item => item.id !== event.id)); this.feedback.notify('Đã xóa bản nháp.'); },
      error: error => this.feedback.notify(error.error?.message || 'Không xóa được sự kiện.', 'error'),
    });
  }

  toLocalDateTime(value?: string): string {
    if (!value) return '';
    const date = new Date(value);
    return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  }

  private loadReviewQueue(): void {
    this.reviewLoading.set(true);
    this.reviewError.set('');
    this.http.get<ApiResponse<ReviewEvent[]>>(`${environment.apiUrl}/checker/events`).subscribe({
      next: response => {
        this.reviewEvents.set((response.result ?? []).filter(event => event.status === 'PENDING_APPROVAL'));
        this.reviewLoading.set(false);
      },
      error: () => { this.reviewError.set('Không tải được hàng chờ duyệt.'); this.reviewLoading.set(false); },
    });
  }

  async reviewEvent(event: ReviewEvent, approved: boolean): Promise<void> {
    let comment = '';
    if (!approved) {
      const result = await this.feedback.openDialog({
        title: 'Từ chối sự kiện', message: `Nhập lý do từ chối “${event.title}”.`, confirmLabel: 'Từ chối', danger: true,
        fields: [{ name: 'comment', label: 'Lý do', type: 'textarea', required: true, maxLength: 1000 }],
      });
      comment = result?.values['comment']?.trim() ?? '';
    }
    if (!approved && !comment) return;
    this.reviewingId.set(event.id);
    this.http.patch<ApiResponse<ReviewEvent>>(`${environment.apiUrl}/checker/events/${event.id}/${approved ? 'approve' : 'reject'}`, approved ? {} : { comment }).subscribe({
      next: () => { this.loadReviewQueue(); this.reviewingId.set(''); this.feedback.notify(approved ? 'Đã duyệt sự kiện.' : 'Đã từ chối sự kiện.'); },
      error: error => { this.feedback.notify(error.error?.message || 'Không thể cập nhật kết quả duyệt.', 'error'); this.reviewingId.set(''); },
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
    const payload = {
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
    };
    const editing = this.editingEvent();
    const request = editing
      ? this.http.put<ApiResponse<MakerEvent>>(`${environment.apiUrl}/events/${editing.id}`, payload)
      : this.http.post<ApiResponse<MakerEvent>>(`${environment.apiUrl}/events`, payload);
    request.subscribe({
      next: response => {
        const draft = response.result;
        if (draft) {
          this.createdDraft.set(draft);
          this.editingEvent.set(draft);
          if (!editing) this.draftTickets.set([]);
          this.createMessage.set(editing ? 'Đã cập nhật bản nháp sự kiện.' : 'Đã tạo sự kiện ở trạng thái bản nháp.');
          this.loadMyEvents();
          const banner = values.get('bannerFile');
          if (banner instanceof File && banner.size > 0) this.uploadBanner(draft.id, banner);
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

  private uploadBanner(eventId: string, file: File): void {
    const form = new FormData(); form.append('file', file);
    this.http.post<ApiResponse<MakerEvent>>(`${environment.apiUrl}/events/${eventId}/banner`, form).subscribe({
      next: response => { if (response.result) this.editingEvent.set(response.result); this.loadMyEvents(); },
      error: error => this.createError.set(error.error?.message || 'Đã lưu sự kiện nhưng chưa tải được ảnh banner.'),
    });
  }

  uploadGalleryImage(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    const draft = this.createdDraft();
    if (!file || !draft) return;
    const data = new FormData(); data.append('file', file);
    this.http.post<ApiResponse<unknown>>(`${environment.apiUrl}/events/${draft.id}/images`, data).subscribe({
      next: () => { this.createMessage.set('Đã tải ảnh vào thư viện sự kiện.'); (event.target as HTMLInputElement).value = ''; },
      error: error => this.createError.set(error.error?.message || 'Không tải được ảnh thư viện.'),
    });
  }

  uploadDocument(event: Event, docType: string): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    const draft = this.createdDraft();
    if (!file || !draft) return;
    const data = new FormData(); data.append('file', file);
    this.http.post<ApiResponse<unknown>>(`${environment.apiUrl}/events/${draft.id}/documents?docType=${encodeURIComponent(docType)}`, data).subscribe({
      next: () => { this.createMessage.set('Đã tải tài liệu lên sự kiện.'); (event.target as HTMLInputElement).value = ''; },
      error: error => this.createError.set(error.error?.message || 'Không tải được tài liệu.'),
    });
  }

  createDraftTicket(event: Event): void {
    event.preventDefault();
    const draft = this.createdDraft();
    if (!draft || this.creatingTicket()) return;
    const form = event.currentTarget as HTMLFormElement;
    const values = new FormData(form);
    const quantityTotal = Number(values.get('quantityTotal'));
    const maxPerBooking = Number(values.get('maxPerBooking'));
    if (maxPerBooking > quantityTotal) {
      this.createError.set('Tối đa mỗi đơn không được lớn hơn tổng số vé.');
      return;
    }
    this.creatingTicket.set(true);
    this.createError.set('');
    this.http.post<ApiResponse<DraftTicket>>(`${environment.apiUrl}/events/${draft.id}/tickets`, {
      ticketName: values.get('ticketName'),
      price: Number(values.get('price')),
      quantityTotal,
      maxPerBooking,
    }).subscribe({
      next: response => {
        if (response.result) this.draftTickets.update(tickets => [...tickets, response.result!]);
        form.reset();
        this.creatingTicket.set(false);
      },
      error: error => {
        this.createError.set(error.error?.message || 'Không thêm được hạng vé.');
        this.creatingTicket.set(false);
      },
    });
  }

  async editDraftTicket(ticket: DraftTicket): Promise<void> {
    const draft = this.createdDraft();
    if (!draft) return;
    const input = await this.feedback.openDialog({
      title: 'Chỉnh sửa hạng vé', message: `Cập nhật “${ticket.ticketName}”.`, confirmLabel: 'Lưu thay đổi',
      fields: [
        { name: 'price', label: 'Giá vé (VND)', type: 'number', min: 0, value: ticket.price, required: true },
        { name: 'quantityTotal', label: 'Tổng số vé', type: 'number', min: 1, value: ticket.quantityTotal, required: true },
        { name: 'maxPerBooking', label: 'Tối đa mỗi đơn', type: 'number', min: 1, value: ticket.maxPerBooking ?? 10, required: true },
      ],
    });
    if (!input?.confirmed) return;
    const { price, quantityTotal, maxPerBooking } = input.values;
    if (!price || !quantityTotal || !maxPerBooking) return;
    this.http.put<ApiResponse<DraftTicket>>(`${environment.apiUrl}/events/${draft.id}/tickets/${ticket.ticketID}`, {
      ticketName: ticket.ticketName,
      price: Number(price),
      quantityTotal: Number(quantityTotal),
      maxPerBooking: Number(maxPerBooking),
    }).subscribe({
      next: response => { if (response.result) this.draftTickets.update(items => items.map(item => item.ticketID === ticket.ticketID ? response.result! : item)); this.feedback.notify('Đã cập nhật hạng vé.'); },
      error: error => this.feedback.notify(error.error?.message || 'Không cập nhật được hạng vé.', 'error'),
    });
  }

  async deleteDraftTicket(ticket: DraftTicket): Promise<void> {
    const draft = this.createdDraft();
    if (!draft || !await this.feedback.confirm(`Xóa hạng vé “${ticket.ticketName}”?`)) return;
    this.http.delete<ApiResponse<DraftTicket>>(`${environment.apiUrl}/events/${draft.id}/tickets/${ticket.ticketID}`).subscribe({
      next: () => { this.draftTickets.update(items => items.filter(item => item.ticketID !== ticket.ticketID)); this.feedback.notify('Đã xóa hạng vé.'); },
      error: error => this.feedback.notify(error.error?.message || 'Không xóa được hạng vé.', 'error'),
    });
  }

  submitForReview(): void {
    const draft = this.createdDraft();
    if (!draft || this.submittingDraft()) return;
    if (!this.draftTickets().length) {
      this.createError.set('Hãy thêm ít nhất một hạng vé trước khi gửi duyệt.');
      return;
    }
    this.submittingDraft.set(true);
    this.createError.set('');
    this.http.patch<ApiResponse<unknown>>(`${environment.apiUrl}/events/${draft.id}/submit`, {}).subscribe({
      next: () => {
        this.createMessage.set('Đã gửi sự kiện vào quy trình Camunda để chờ Checker duyệt.');
        this.createdDraft.set(null);
        this.editingEvent.set(null);
        this.loadMyEvents();
        this.submittingDraft.set(false);
      },
      error: error => {
        this.createError.set(error.error?.message || 'Không gửi được sự kiện đi duyệt.');
        this.submittingDraft.set(false);
      },
    });
  }
}
