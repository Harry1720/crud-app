import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { ApiResponse } from '../models';
import { environment } from '../../../environments/environment';

export interface RefundReviewItem {
  id: string; bookingId: string; bookingCode: string; eventTitle: string; requestedByName: string;
  requestedByEmail: string; reason: string; refundAmount: number; status: string; createdAt: string;
  reviewedComment: string | null; accountingComment: string | null; rejectionReason: string | null;
}

@Injectable({ providedIn: 'root' })
export class RefundReviewService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;
  getPending() { return this.http.get<ApiResponse<RefundReviewItem[]>>(`${this.baseUrl}/refunds/pending`); }
  approve(id: string, comment: string) { return this.http.post<ApiResponse<RefundReviewItem>>(`${this.baseUrl}/refunds/${id}/approve`, { comment }); }
  reject(id: string, reason: string) { return this.http.post<ApiResponse<RefundReviewItem>>(`${this.baseUrl}/refunds/${id}/reject`, { reason }); }
}
