import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { AuthService } from '../../core/services/auth.service';
import { RefundReviewItem, RefundReviewService } from '../../core/services/refund-review.service';
import { UiFeedbackService } from '../../core/services/ui-feedback.service';

@Component({
  selector: 'app-refund-queue-page',
  imports: [CommonModule],
  template: `
    <main class="refund-shell"><header><span>EVENTRA · QUY TRÌNH REFUND</span><h1>Yêu cầu hoàn vé</h1><p>{{ isAdmin ? 'Bước 2 · Kế toán Admin' : 'Bước 1 · Checker kiểm tra' }}</p></header>
      @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
      @if (message()) { <p class="success" role="status">{{ message() }}</p> }
      @if (loading()) { <p role="status">Đang tải hàng chờ…</p> }
      @else { <section class="refund-list">
        @for (item of items(); track item.id) {
          <article><div class="refund-info"><small>{{ item.bookingCode }} · {{ item.createdAt | date:'dd/MM/yyyy HH:mm' }}</small><h2>{{ item.eventTitle }}</h2><p><b>{{ item.requestedByName }}</b> · {{ item.requestedByEmail }}</p><p>Lý do: {{ item.reason }}</p><strong>{{ item.refundAmount | number }}đ</strong></div>
            @if (processingId() === item.id) { <span>Đang xử lý…</span> } @else { <div class="actions"><button type="button" (click)="approve(item)">Duyệt bước {{ isAdmin ? '2' : '1' }}</button><button class="reject" type="button" (click)="reject(item)">Từ chối</button></div> }
          </article>
        } @empty { <p>Không có yêu cầu đang chờ ở bước của bạn.</p> }
      </section> }
    </main>
  `,
  styles: [`
    :host{display:block;min-height:100vh;background:#f7f8fb;color:#292735}.refund-shell{max-width:1050px;margin:auto;padding:48px 22px}.refund-shell header>span{font-size:11px;letter-spacing:1.5px;color:#7058dc;font-weight:800}.refund-shell h1{margin:8px 0;font-size:32px}.refund-shell header p{color:#777583}.refund-list{display:grid;gap:13px;margin-top:25px}.refund-list article{display:flex;justify-content:space-between;align-items:center;gap:20px;padding:20px;background:white;border:1px solid #ebe9f1;border-radius:14px}.refund-info{min-width:0}.refund-info small{color:#777583}.refund-info h2{font-size:18px;margin:7px 0}.refund-info p{font-size:13px;margin:5px 0;color:#555361}.refund-info strong{display:inline-block;margin-top:7px;color:#5d49c1}.actions{display:flex;gap:8px;flex-shrink:0}.actions button{border:0;border-radius:8px;background:#7058dc;color:#fff;font-weight:700;padding:10px 13px;cursor:pointer}.actions .reject{background:#fff0ef;color:#a23232}.error,.success{padding:12px 14px;border-radius:9px}.error{background:#fff0ef;color:#a23232}.success{background:#eaf7ef;color:#28784f}@media(max-width:650px){.refund-list article{align-items:flex-start;flex-direction:column}.actions{width:100%}}
  `],
})
export class RefundQueuePage implements OnInit {
  private readonly reviewService = inject(RefundReviewService);
  private readonly auth = inject(AuthService);
  private readonly feedback = inject(UiFeedbackService);
  readonly isAdmin = this.auth.hasAnyRole(['ADMIN']);
  readonly items = signal<RefundReviewItem[]>([]);
  readonly loading = signal(false);
  readonly processingId = signal('');
  readonly error = signal('');
  readonly message = signal('');

  ngOnInit(): void { this.load(); }

  private load(): void {
    this.loading.set(true);
    this.error.set('');
    this.reviewService.getPending().subscribe({
      next: response => { this.items.set(response.result ?? []); this.loading.set(false); },
      error: err => { this.error.set(err.error?.message || 'Không tải được hàng chờ refund.'); this.loading.set(false); },
    });
  }

  async approve(item: RefundReviewItem): Promise<void> {
    const input = await this.feedback.openDialog({
      title: 'Duyệt yêu cầu hoàn vé', message: `Xác nhận duyệt yêu cầu ${item.bookingCode}.`, confirmLabel: 'Duyệt',
      fields: [{ name: 'comment', label: 'Ghi chú (không bắt buộc)', type: 'textarea', maxLength: 1000 }],
    });
    if (!input?.confirmed) return;
    this.run(item, this.reviewService.approve(item.id, (input.values['comment'] ?? '').trim()), 'Đã duyệt yêu cầu hoàn vé.');
  }

  async reject(item: RefundReviewItem): Promise<void> {
    const input = await this.feedback.openDialog({
      title: 'Từ chối yêu cầu hoàn vé', message: `Nhập lý do từ chối yêu cầu ${item.bookingCode}.`, confirmLabel: 'Từ chối', danger: true,
      fields: [{ name: 'reason', label: 'Lý do từ chối', type: 'textarea', required: true, maxLength: 1000 }],
    });
    const reason = input?.values['reason']?.trim();
    if (!reason) return;
    this.run(item, this.reviewService.reject(item.id, reason), 'Đã từ chối yêu cầu hoàn vé.');
  }

  private run(item: RefundReviewItem, request: ReturnType<RefundReviewService['approve']>, success: string): void {
    this.processingId.set(item.id);
    this.error.set('');
    this.message.set('');
    request.subscribe({
      next: () => { this.message.set(success); this.feedback.notify(success); this.processingId.set(''); this.load(); },
      error: err => { this.error.set(err.error?.message || 'Không thể xử lý yêu cầu refund.'); this.feedback.notify(this.error(), 'error'); this.processingId.set(''); },
    });
  }
}
