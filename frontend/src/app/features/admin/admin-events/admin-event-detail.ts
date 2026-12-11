import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AdminEvent, AdminEventService } from '../../../core/services/admin-event.service';
import { environment } from '../../../../environments/environment';
import { BpmnWorkflowViewer } from '../../../shared/bpmn-workflow-viewer/bpmn-workflow-viewer';
import { UiFeedbackService } from '../../../core/services/ui-feedback.service';
import { ImagePreview } from '../../../shared/image-preview/image-preview';

interface TicketDto { ticketID: string; ticketName: string; price: number; quantityTotal: number; quantitySold: number; quantityHeld: number; }
interface AdminEventView extends AdminEvent { tickets: TicketDto[]; }
interface EventLogDto { id: number; action: string; actionByName: string; fromStatus: string; toStatus: string; comment: string | null; createdAt: string; }
interface EventDocDto { id: number; docType: string; fileName: string; fileUrl: string; uploadedByName: string; }

@Component({ selector: 'app-admin-event-detail', imports: [CommonModule, FormsModule, RouterLink, BpmnWorkflowViewer, ImagePreview], templateUrl: './admin-event-detail.html' })
export class AdminEventDetail {
  private readonly route = inject(ActivatedRoute);
  private readonly http = inject(HttpClient);
  private readonly eventService = inject(AdminEventService);
  private readonly feedback = inject(UiFeedbackService);
  readonly currentEvent = signal<AdminEventView | null>(null);
  readonly approvalLogs = signal<EventLogDto[]>([]);
  readonly documents = signal<EventDocDto[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly cancelReason = signal('');
  readonly cancelling = signal(false);
  readonly actionMessage = signal('');

  constructor() {
    this.route.paramMap.subscribe(params => {
      const id = params.get('id');
      if (!id) return;
      this.loadDetail(id);
    });
  }

  private loadDetail(id: string): void {
    this.loading.set(true);
    this.error.set('');
    this.eventService.loadEvent(id).subscribe({
      next: response => {
        const event = response.result;
        if (!event) { this.error.set('Không tìm thấy sự kiện.'); this.loading.set(false); return; }
        this.http.get<TicketDto[]>(`${environment.apiUrl}/ticket/manage/${id}/ticket`).subscribe({
          next: tickets => { this.currentEvent.set({ ...this.eventService.mapEvent(event), tickets }); this.loading.set(false); },
          error: () => { this.currentEvent.set({ ...this.eventService.mapEvent(event), tickets: [] }); this.loading.set(false); },
        });
        this.eventService.getApprovalLogs(id).subscribe({
          next: res => this.approvalLogs.set(res.result ?? []),
          error: () => this.approvalLogs.set([]),
        });
        this.eventService.getEventDocuments(id).subscribe({
          next: res => this.documents.set(res.result ?? []),
          error: () => this.documents.set([]),
        });
      },
      error: () => { this.error.set('Không tải được thông tin sự kiện.'); this.loading.set(false); },
    });
  }

  async cancelPublishedEvent(): Promise<void> {
    const ev = this.currentEvent();
    const reason = this.cancelReason().trim();
    if (!ev || this.cancelling()) return;
    if (!reason) {
      this.error.set('Vui lòng nhập lý do hủy sự kiện.');
      return;
    }
    if (!await this.feedback.confirm('Hủy sự kiện này? Các booking chờ thanh toán sẽ bị hủy và booking đã thanh toán sẽ tự tạo yêu cầu hoàn vé.', 'Xác nhận hủy sự kiện')) {
      return;
    }
    this.cancelling.set(true);
    this.error.set('');
    this.actionMessage.set('');
    this.eventService.cancelEvent(ev.id, reason).subscribe({
      next: () => {
        this.cancelReason.set('');
        this.cancelling.set(false);
        this.actionMessage.set('Đã hủy sự kiện và xử lý hoàn vé tự động cho các đơn đã xác nhận.');
        this.feedback.notify('Đã hủy sự kiện và xử lý hoàn vé tự động.');
        this.loadDetail(ev.id);
      },
      error: err => {
        this.error.set(err.error?.message || 'Không thể hủy sự kiện.');
        this.feedback.notify(this.error(), 'error');
        this.cancelling.set(false);
      },
    });
  }

  statusLabel(status: AdminEvent['status']): string {
    return ({ DRAFT: 'Bản nháp', PENDING_APPROVAL: 'Chờ duyệt', PUBLISHED: 'Đã xuất bản', REJECTED: 'Bị từ chối', CANCELLED: 'Đã hủy', COMPLETED: 'Đã kết thúc' })[status];
  }
  formatPrice(value: number): string { return `${new Intl.NumberFormat('vi-VN').format(value)}đ`; }
}
