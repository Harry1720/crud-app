package com.harrydev.ticket_management_backend.report.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RevenueOverviewDTO {
    private long totalRevenue;
    private long refundedAmount;
    private List<RevenueByEventDTO> byEvent;
    private List<RevenueByMonthDTO> byMonth;
}
