package com.harrydev.ticket_management_backend.report.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BookingReportRowDTO {
    private UUID bookingId;
    private String bookingCode;
    private String customerName;
    private String customerEmail;
    private String eventTitle;
    private long totalAmount;
    private String paymentMethod;
    private String status;
    private OffsetDateTime paidAt;
    private OffsetDateTime createdAt;
}
