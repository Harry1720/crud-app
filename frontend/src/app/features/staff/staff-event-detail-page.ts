import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiResponse } from '../../core/models';
import { AuthService } from '../../core/services/auth.service';
import { environment } from '../../../environments/environment';
import { UiFeedbackService } from '../../core/services/ui-feedback.service';
import { ImagePreview } from '../../shared/image-preview/image-preview';

interface StaffEvent {
  id: string; title: string; description: string; categoryName: string; location: string;
  capacity: number; bannerImageUrl: string | null; startDatetime: string; endDatetime: string;
  registrationStart: string; registrationEnd: string; status: string;
}
interface StaffTicket {
  ticketID: string; ticketName: string; price: number; quantityTotal: number;
  quantitySold: number; quantityHeld: number; maxPerBooking: number; status: string;
}
interface StaffImage { id: number; imageUrl: string; sortOrder: number; }
interface StaffDocument { id: number; docType: string; fileName: string; fileUrl: string; uploadedByName: string; }
interface ApprovalLog {
  id: number; action: string; actionByName: string; actionByEmail: string;
  fromStatus: string | null; toStatus: string; comment: string | null; createdAt: string;
}

@Component({
  selector: 'app-staff-event-detail-page',
  standalone: true,
  imports: [CommonModule, RouterLink, ImagePreview],
  template: `
    <main class="detail-shell">
      <header class="detail-topbar"><a routerLink="/">eventra<span>.</span></a><a [routerLink]="isChecker ? '/checker' : '/maker'">← Quay lại danh sách</a></header>
      @if (loading()) { <p class="state" role="status">Đang tải hồ sơ sự kiện…</p> }
      @else if (error() && !event()) { <p class="state error" role="alert">{{ error() }}</p> }
      @else if (event(); as item) {
        <section class="detail-heading"><div><span>{{ isChecker ? 'HỒ SƠ CHECKER' : 'SỰ KIỆN CỦA BẠN' }} · {{ item.categoryName }}</span><h1>{{ item.title }}</h1><p>{{ item.location }}</p></div><strong [class]="'status status-' + item.status.toLowerCase()">{{ statusLabel(item.status) }}</strong></section>
        @if (message()) { <p class="success" role="status">{{ message() }}</p> }
        @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
        <div class="detail-grid">
          <div class="main-column">
            <app-image-preview class="banner" [src]="item.bannerImageUrl || '/event-placeholder.svg'" [alt]="item.title"></app-image-preview>
            <section class="panel"><h2>Thông tin sự kiện</h2><p class="description">{{ item.description || 'Chưa có mô tả.' }}</p><div class="facts">
              <div><small>BẮT ĐẦU</small><b>{{ item.startDatetime | date:'EEEE, dd/MM/yyyy · HH:mm' }}</b></div>
              <div><small>KẾT THÚC</small><b>{{ item.endDatetime | date:'EEEE, dd/MM/yyyy · HH:mm' }}</b></div>
              <div><small>MỞ ĐĂNG KÝ</small><b>{{ item.registrationStart | date:'dd/MM/yyyy · HH:mm' }}</b></div>
              <div><small>ĐÓNG ĐĂNG KÝ</small><b>{{ item.registrationEnd | date:'dd/MM/yyyy · HH:mm' }}</b></div>
              <div><small>ĐỊA ĐIỂM</small><b>{{ item.location }}</b></div><div><small>SỨC CHỨA</small><b>{{ item.capacity | number }} người</b></div>
            </div></section>
            <section class="panel"><h2>Hạng vé</h2>@if (tickets().length) { <div class="ticket-list">@for (ticket of tickets(); track ticket.ticketID) { <article><div><b>{{ ticket.ticketName }}</b><small>{{ ticket.status }} · Tối đa {{ ticket.maxPerBooking }} vé/đơn</small></div><strong>{{ ticket.price | number }}đ</strong><span>{{ ticket.quantitySold }} đã bán · {{ ticket.quantityHeld }} đang giữ / {{ ticket.quantityTotal }}</span></article> }</div> } @else { <p class="muted">Chưa có thông tin hạng vé.</p> }</section>
            @if (images().length) { <section class="panel"><h2>Thư viện ảnh</h2><div class="gallery">@for (image of images(); track image.id) { <app-image-preview variant="gallery" [src]="image.imageUrl" [alt]="'Ảnh sự kiện ' + item.title"></app-image-preview> }</div></section> }
            <section class="panel"><h2>Tài liệu đính kèm</h2>@if (documents().length) { @for (doc of documents(); track doc.id) { <a class="document" [href]="doc.fileUrl" target="_blank" rel="noopener"><span><b>{{ doc.fileName }}</b><small>{{ doc.docType }} · tải lên bởi {{ doc.uploadedByName }}</small></span><span>Mở tệp ↗</span></a> } } @else { <p class="muted">Không có tài liệu đính kèm.</p> }</section>
            <section class="panel"><h2>Lịch sử gửi và duyệt</h2>@if (logs().length) { <div class="log-list">@for (log of logs(); track log.id) { <article><span class="log-dot"></span><div><b>{{ actionLabel(log.action) }}</b><small>{{ log.fromStatus || '—' }} → {{ statusLabel(log.toStatus) }} · {{ log.actionByName }} · {{ log.createdAt | date:'dd/MM/yyyy HH:mm' }}</small>@if (log.comment) { <p>{{ log.comment }}</p> }</div></article> }</div> } @else { <p class="muted">Chưa có hoạt động duyệt.</p> }</section>
          </div>
          <aside class="panel action-panel">
            <h2>{{ isChecker ? 'Xử lý hồ sơ' : 'Theo dõi xét duyệt' }}</h2>
            @if (isChecker && item.status === 'PENDING_APPROVAL') {
              <p>Kiểm tra thông tin, hạng vé và hồ sơ đính kèm trước khi đưa ra quyết định.</p>
              <button class="approve" type="button" [disabled]="processing()" (click)="decide(true)">{{ processing() ? 'Đang xử lý…' : 'Duyệt sự kiện' }}</button>
              <button class="reject" type="button" [disabled]="processing()" (click)="decide(false)">Từ chối và ghi lý do</button>
            } @else {
              <p>Trạng thái hiện tại: <b>{{ statusLabel(item.status) }}</b></p>
              <p class="muted">Các cập nhật và ý kiến của Checker được ghi ở phần lịch sử bên dưới hồ sơ.</p>
            }
          </aside>
        </div>
      }
    </main>
  `,
  styles: [`
    :host{display:block;min-height:100vh;background:#f7f7fb;color:#292735}.detail-shell{max-width:1160px;margin:auto;padding:0 24px 52px}.detail-topbar{height:72px;display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid #e9e7ef;margin-bottom:34px}.detail-topbar a:first-child{font-size:22px;font-weight:800;color:#292735;text-decoration:none}.detail-topbar a:first-child span{color:#7058e8}.detail-topbar a:last-child{color:#604dcc;text-decoration:none;font-weight:700}.detail-heading{display:flex;justify-content:space-between;align-items:center;gap:20px;margin-bottom:24px}.detail-heading span{font-size:10px;letter-spacing:1.2px;color:#7058e8;font-weight:800}.detail-heading h1{margin:8px 0;font-size:34px}.detail-heading p{margin:0;color:#777583}.status{padding:9px 13px;border-radius:20px;background:#f0edf9;color:#624cc3;font-size:12px}.status-pending_approval{background:#fff6df;color:#8a6815}.status-published{background:#e8f7ef;color:#28784f}.status-rejected,.status-cancelled{background:#fff0ef;color:#a23232}.detail-grid{display:grid;grid-template-columns:minmax(0,1fr) 290px;align-items:start;gap:20px}.main-column{display:grid;gap:16px}.banner{display:block;width:100%;height:320px;object-fit:cover;border-radius:16px;background:#eee}.panel{background:#fff;border:1px solid #ebe9f1;border-radius:14px;padding:22px}.panel h2{font-size:17px;margin:0 0 14px}.description{white-space:pre-wrap;line-height:1.65;color:#555361}.facts{display:grid;grid-template-columns:1fr 1fr;gap:18px;margin-top:20px}.facts div{display:grid;gap:6px}.facts small,.ticket-list small,.document small,.log-list small{font-size:10px;color:#878592;letter-spacing:.5px}.facts b{font-size:13px}.ticket-list{display:grid}.ticket-list article{display:grid;grid-template-columns:1fr auto;gap:6px 15px;padding:12px 0;border-top:1px solid #f0eef4}.ticket-list article div{display:grid;gap:5px}.ticket-list article>span{grid-column:1/-1;font-size:12px;color:#777583}.gallery{display:grid;grid-template-columns:repeat(auto-fill,minmax(130px,1fr));gap:10px}.gallery img{width:100%;height:120px;object-fit:cover;border-radius:9px}.document{display:flex;justify-content:space-between;align-items:center;gap:12px;padding:12px 0;border-top:1px solid #f0eef4;color:#5c49bd;text-decoration:none;font-size:13px}.document>span:first-child{display:grid;gap:5px;color:#292735}.log-list{display:grid}.log-list article{display:flex;gap:12px;padding:11px 0;border-top:1px solid #f0eef4}.log-dot{width:9px;height:9px;flex:0 0 9px;margin-top:5px;border-radius:50%;background:#7058e8}.log-list article>div{display:grid;gap:5px;font-size:13px}.log-list p{margin:2px 0;color:#555361}.action-panel{position:sticky;top:20px}.action-panel p{font-size:13px;line-height:1.6;color:#666472}.action-panel button{width:100%;padding:12px;margin-top:10px;border:0;border-radius:9px;font-weight:700;cursor:pointer}.action-panel button:disabled{opacity:.55;cursor:wait}.approve{background:#7058e8;color:white}.reject{background:#fff0ef;color:#a23232}.muted{color:#81808d;font-size:13px}.state{padding:40px 0}.error,.success{padding:12px 14px;border-radius:9px}.error{background:#fff0ef;color:#a23232}.success{background:#eaf7ef;color:#28784f}@media(max-width:760px){.detail-grid{grid-template-columns:1fr}.action-panel{position:static;grid-row:1}.detail-heading{align-items:flex-start;flex-direction:column}.detail-heading h1{font-size:27px}.banner{height:230px}.detail-shell{padding:0 15px 36px}.facts{grid-template-columns:1fr}}
  `],
})
export class StaffEventDetailPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly feedback = inject(UiFeedbackService);
  readonly isChecker = this.auth.hasAnyRole(['CHECKER']);
  readonly event = signal<StaffEvent | null>(null);
  readonly tickets = signal<StaffTicket[]>([]);
  readonly images = signal<StaffImage[]>([]);
  readonly documents = signal<StaffDocument[]>([]);
  readonly logs = signal<ApprovalLog[]>([]);
  readonly loading = signal(true);
  readonly processing = signal(false);
  readonly error = signal('');
  readonly message = signal('');

  ngOnInit(): void {
    this.route.paramMap.subscribe(params => {
      const id = params.get('id');
      if (id) this.load(id);
    });
  }

  private load(id: string): void {
    const root = this.isChecker ? `${environment.apiUrl}/checker/events/${id}` : `${environment.apiUrl}/events/${id}`;
    this.loading.set(true); this.error.set(''); this.event.set(null);
    this.http.get<ApiResponse<StaffEvent>>(root).subscribe({
      next: response => {
        this.event.set(response.result ?? null);
        if (!response.result) { this.error.set('Không tìm thấy hồ sơ sự kiện.'); this.loading.set(false); return; }
        this.http.get<ApiResponse<StaffTicket[]>>(`${root}/tickets`).subscribe({ next: res => this.tickets.set(res.result ?? []), error: () => this.tickets.set([]) });
        this.http.get<ApiResponse<StaffImage[]>>(`${root}/images`).subscribe({ next: res => this.images.set(res.result ?? []), error: () => this.images.set([]) });
        this.http.get<ApiResponse<StaffDocument[]>>(`${root}/documents`).subscribe({ next: res => this.documents.set(res.result ?? []), error: () => this.documents.set([]) });
        this.http.get<ApiResponse<ApprovalLog[]>>(`${root}/approval-logs`).subscribe({ next: res => this.logs.set([...(res.result ?? [])].sort((a, b) => b.createdAt.localeCompare(a.createdAt))), error: () => this.logs.set([]) });
        this.loading.set(false);
      },
      error: err => { this.error.set(err.error?.message || 'Không tải được chi tiết sự kiện.'); this.loading.set(false); },
    });
  }

  async decide(approve: boolean): Promise<void> {
    const item = this.event();
    if (!item || !this.isChecker || item.status !== 'PENDING_APPROVAL' || this.processing()) return;
    let comment = '';
    if (!approve) {
      const input = await this.feedback.openDialog({
        title: 'Từ chối sự kiện', message: `Nhập lý do từ chối “${item.title}”.`, confirmLabel: 'Từ chối', danger: true,
        fields: [{ name: 'comment', label: 'Lý do', type: 'textarea', required: true, maxLength: 1000 }],
      });
      comment = input?.values['comment']?.trim() ?? '';
    }
    if (!approve && !comment) return;
    this.processing.set(true); this.error.set(''); this.message.set('');
    const action = approve ? 'approve' : 'reject';
    this.http.patch<ApiResponse<StaffEvent>>(`${environment.apiUrl}/checker/events/${item.id}/${action}`, approve ? {} : { comment }).subscribe({
      next: () => { this.message.set(approve ? 'Đã duyệt sự kiện.' : 'Đã từ chối sự kiện và lưu lý do.'); this.feedback.notify(this.message()); this.processing.set(false); this.load(item.id); },
      error: err => { this.error.set(err.error?.message || 'Không thể xử lý hồ sơ.'); this.feedback.notify(this.error(), 'error'); this.processing.set(false); },
    });
  }

  statusLabel(status: string): string {
    return ({ DRAFT: 'Bản nháp', PENDING_APPROVAL: 'Chờ duyệt', PUBLISHED: 'Đã xuất bản', REJECTED: 'Bị từ chối', CANCELLED: 'Đã hủy', COMPLETED: 'Đã kết thúc' })[status] ?? status;
  }
  actionLabel(action: string): string {
    return ({ SUBMIT: 'Đã gửi duyệt', APPROVE: 'Đã duyệt', REJECT: 'Bị từ chối', CANCEL: 'Đã hủy', UPDATE: 'Đã cập nhật' })[action] ?? action;
  }
}
