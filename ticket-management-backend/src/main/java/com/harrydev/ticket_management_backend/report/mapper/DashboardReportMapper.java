package com.harrydev.ticket_management_backend.report.mapper;

import com.harrydev.ticket_management_backend.report.dto.BookingReportRowDTO;
import com.harrydev.ticket_management_backend.report.dto.DashboardSummaryDTO;
import com.harrydev.ticket_management_backend.report.dto.EventReportRowDTO;
import com.harrydev.ticket_management_backend.report.dto.RevenueByEventDTO;
import com.harrydev.ticket_management_backend.report.dto.RevenueByMonthDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DashboardReportMapper {

    DashboardSummaryDTO getDashboardSummary();

    long getTotalRevenue();

    long getTotalRefundedAmount();

    List<RevenueByEventDTO> getRevenueByEvent();

    List<RevenueByMonthDTO> getRevenueByMonth();

    List<EventReportRowDTO> getEventReport(@Param("status") String status);

    List<BookingReportRowDTO> getBookingReport(@Param("status") String status);
}
