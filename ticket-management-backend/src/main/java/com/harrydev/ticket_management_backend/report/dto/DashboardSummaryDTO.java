package com.harrydev.ticket_management_backend.report.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardSummaryDTO {
    private long totalEvents;
    private long publishedEvents;
    private long pendingApprovalEvents;
    private long cancelledEvents;
    private long completedEvents;
    private long totalUsers;
    private long activeUsers;
    private long totalBookings;
    private long confirmedBookings;
    private long pendingBookings;
    private long refundedBookings;
    private long totalTicketsSold;
    private long pendingRefunds;
    private long totalRevenue;
}
