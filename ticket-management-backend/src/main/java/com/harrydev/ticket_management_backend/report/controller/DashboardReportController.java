package com.harrydev.ticket_management_backend.report.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.report.dto.BookingReportRowDTO;
import com.harrydev.ticket_management_backend.report.dto.DashboardSummaryDTO;
import com.harrydev.ticket_management_backend.report.dto.EventReportRowDTO;
import com.harrydev.ticket_management_backend.report.dto.RevenueOverviewDTO;
import com.harrydev.ticket_management_backend.report.service.DashboardReportService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class DashboardReportController {

    DashboardReportService dashboardReportService;

    @GetMapping("/dashboard/summary")
    public ApiResponse<DashboardSummaryDTO> getSummary() {
        return ApiResponse.<DashboardSummaryDTO>builder()
                .code(2000)
                .message("Lấy tổng quan dashboard thành công")
                .result(dashboardReportService.getSummary())
                .build();
    }

    @GetMapping("/dashboard/revenue")
    public ApiResponse<RevenueOverviewDTO> getRevenue() {
        return ApiResponse.<RevenueOverviewDTO>builder()
                .code(2000)
                .message("Lấy thống kê doanh thu thành công")
                .result(dashboardReportService.getRevenueOverview())
                .build();
    }

    @GetMapping("/reports/events")
    public ApiResponse<List<EventReportRowDTO>> getEventReport(@RequestParam(required = false) String status) {
        return ApiResponse.<List<EventReportRowDTO>>builder()
                .code(2000)
                .message("Lấy báo cáo sự kiện thành công")
                .result(dashboardReportService.getEventReport(status))
                .build();
    }

    @GetMapping("/reports/events/csv")
    public ResponseEntity<byte[]> downloadEventReportCsv(@RequestParam(required = false) String status) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=events-report.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(dashboardReportService.exportEventReportCsv(status));
    }

    @GetMapping("/reports/bookings")
    public ApiResponse<List<BookingReportRowDTO>> getBookingReport(@RequestParam(required = false) String status) {
        return ApiResponse.<List<BookingReportRowDTO>>builder()
                .code(2000)
                .message("Lấy báo cáo đặt vé thành công")
                .result(dashboardReportService.getBookingReport(status))
                .build();
    }

    @GetMapping("/reports/bookings/csv")
    public ResponseEntity<byte[]> downloadBookingReportCsv(@RequestParam(required = false) String status) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=bookings-report.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(dashboardReportService.exportBookingReportCsv(status));
    }
}
