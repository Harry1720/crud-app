package com.harrydev.ticket_management_backend.report.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RevenueByMonthDTO {
    private String month;
    private long bookingCount;
    private long revenue;
}
