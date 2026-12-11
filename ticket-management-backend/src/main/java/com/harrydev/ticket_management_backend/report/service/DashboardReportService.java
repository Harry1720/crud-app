package com.harrydev.ticket_management_backend.report.service;

import com.harrydev.ticket_management_backend.report.dto.BookingReportRowDTO;
import com.harrydev.ticket_management_backend.report.dto.DashboardSummaryDTO;
import com.harrydev.ticket_management_backend.report.dto.EventReportRowDTO;
import com.harrydev.ticket_management_backend.report.dto.RevenueByEventDTO;
import com.harrydev.ticket_management_backend.report.dto.RevenueOverviewDTO;
import com.harrydev.ticket_management_backend.report.mapper.DashboardReportMapper;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class DashboardReportService {

    DashboardReportMapper dashboardReportMapper;

    @Transactional(readOnly = true)
    public DashboardSummaryDTO getSummary() {
        return dashboardReportMapper.getDashboardSummary();
    }

    @Transactional(readOnly = true)
    public RevenueOverviewDTO getRevenueOverview() {
        List<RevenueByEventDTO> byEvent = dashboardReportMapper.getRevenueByEvent();
        return RevenueOverviewDTO.builder()
                .totalRevenue(dashboardReportMapper.getTotalRevenue())
                .refundedAmount(dashboardReportMapper.getTotalRefundedAmount())
                .byEvent(byEvent)
                .byMonth(dashboardReportMapper.getRevenueByMonth())
                .build();
    }

    @Transactional(readOnly = true)
    public List<EventReportRowDTO> getEventReport(String status) {
        String normalized = (status != null && !status.isBlank()) ? status.trim().toUpperCase() : null;
        return dashboardReportMapper.getEventReport(normalized);
    }

    @Transactional(readOnly = true)
    public List<BookingReportRowDTO> getBookingReport(String status) {
        String normalized = (status != null && !status.isBlank()) ? status.trim().toUpperCase() : null;
        return dashboardReportMapper.getBookingReport(normalized);
    }

    @Transactional(readOnly = true)
    public byte[] exportEventReportCsv(String status) {
        List<EventReportRowDTO> rows = getEventReport(status);
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Event ID,Title,Category,Organizer,Location,Status,Capacity,Tickets Sold,Revenue (VND),Start Date\n");
        for (EventReportRowDTO row : rows) {
            sb.append(csv(row.getEventId()))
                    .append(',').append(csv(row.getTitle()))
                    .append(',').append(csv(row.getCategoryName()))
                    .append(',').append(csv(row.getOrganizerName()))
                    .append(',').append(csv(row.getLocation()))
                    .append(',').append(csv(row.getStatus()))
                    .append(',').append(row.getCapacity())
                    .append(',').append(row.getTicketsSold())
                    .append(',').append(row.getRevenue())
                    .append(',').append(csv(row.getStartDatetime()))
                    .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Transactional(readOnly = true)
    public byte[] exportBookingReportCsv(String status) {
        List<BookingReportRowDTO> rows = getBookingReport(status);
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Booking Code,Customer,Email,Event,Total Amount (VND),Payment Method,Status,Paid At,Created At\n");
        for (BookingReportRowDTO row : rows) {
            sb.append(csv(row.getBookingCode()))
                    .append(',').append(csv(row.getCustomerName()))
                    .append(',').append(csv(row.getCustomerEmail()))
                    .append(',').append(csv(row.getEventTitle()))
                    .append(',').append(row.getTotalAmount())
                    .append(',').append(csv(row.getPaymentMethod()))
                    .append(',').append(csv(row.getStatus()))
                    .append(',').append(csv(row.getPaidAt()))
                    .append(',').append(csv(row.getCreatedAt()))
                    .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value).replace("\"", "\"\"");
        return "\"" + text + "\"";
    }
}
