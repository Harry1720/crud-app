package com.harrydev.ticket_management_backend.report.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventReportRowDTO {
    private UUID eventId;
    private String title;
    private String categoryName;
    private String organizerName;
    private String location;
    private String status;
    private int capacity;
    private long ticketsSold;
    private long revenue;
    private OffsetDateTime startDatetime;
}
