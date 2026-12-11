package com.harrydev.ticket_management_backend.report.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RevenueByEventDTO {
    private UUID eventId;
    private String eventTitle;
    private String categoryName;
    private long bookingCount;
    private long ticketsSold;
    private long revenue;
}
