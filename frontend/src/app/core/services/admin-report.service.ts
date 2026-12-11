import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { ApiResponse } from '../models';
import { environment } from '../../../environments/environment';
import { Observable } from 'rxjs';

export interface DashboardSummary {
  totalEvents: number; publishedEvents: number; pendingApprovalEvents: number; cancelledEvents: number;
  completedEvents: number; totalUsers: number; activeUsers: number; totalBookings: number;
  confirmedBookings: number; pendingBookings: number; refundedBookings: number;
  totalTicketsSold: number; pendingRefunds: number; totalRevenue: number;
}

export interface RevenueOverview {
  totalRevenue: number; refundedAmount: number;
  byEvent: { eventId: string; eventTitle: string; categoryName: string; bookingCount: number; ticketsSold: number; revenue: number }[];
  byMonth: { month: string; bookingCount: number; revenue: number }[];
}

export interface EventReportRow {
  eventId: string; title: string; categoryName: string; organizerName: string; location: string;
  status: string; capacity: number; ticketsSold: number; revenue: number; startDatetime: string;
}

export interface BookingReportRow {
  bookingId: string; bookingCode: string; customerName: string; customerEmail: string;
  eventTitle: string; totalAmount: number; paymentMethod: string | null; status: string;
  paidAt: string | null; createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class AdminReportService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  getSummary() { return this.http.get<ApiResponse<DashboardSummary>>(`${this.baseUrl}/dashboard/summary`); }
  getRevenue() { return this.http.get<ApiResponse<RevenueOverview>>(`${this.baseUrl}/dashboard/revenue`); }
  getEvents(status: string) { return this.http.get<ApiResponse<EventReportRow[]>>(`${this.baseUrl}/reports/events`, { params: status === 'ALL' ? {} : { status } }); }
  getBookings(status: string) { return this.http.get<ApiResponse<BookingReportRow[]>>(`${this.baseUrl}/reports/bookings`, { params: status === 'ALL' ? {} : { status } }); }
  getReport(kind: 'events' | 'bookings', status: string): Observable<ApiResponse<EventReportRow[] | BookingReportRow[]>> {
    return (kind === 'events' ? this.getEvents(status) : this.getBookings(status)) as Observable<ApiResponse<EventReportRow[] | BookingReportRow[]>>;
  }
  downloadCsv(kind: 'events' | 'bookings', status: string) {
    const params: Record<string, string> = status === 'ALL' ? {} : { status };
    return this.http.get(`${this.baseUrl}/reports/${kind}/csv`, { params, responseType: 'blob' });
  }
}
