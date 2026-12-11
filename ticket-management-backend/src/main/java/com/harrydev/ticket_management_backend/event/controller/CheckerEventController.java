package com.harrydev.ticket_management_backend.event.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.event.dto.request.RejectEventRequestDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventApprovalLogResponseDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventDocumentResponseDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventImageResponseDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.service.CheckerEventService;
import com.harrydev.ticket_management_backend.event.service.EventMediaService;
import com.harrydev.ticket_management_backend.ticket.dto.response.TicketResponseDTO;
import com.harrydev.ticket_management_backend.ticket.service.TicketService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/checker/events")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CheckerEventController {

    CheckerEventService checkerEventService;
    EventMediaService eventMediaService;
    TicketService ticketService;

    // Checker lấy danh sách event chưa xóa, trừ event DRAFT; danh sách gồm cả event
    // đã duyệt hoặc đã hủy.
    @GetMapping
    public ApiResponse<List<EventResponseDTO>> getEventsForReview() {
        return ApiResponse.<List<EventResponseDTO>>builder()
                .code(2010)
                .message("Lấy danh sách event để tra cứu thành công")
                .result(checkerEventService.getEventsForChecker())
                .build();
    }

    // Checker xem chi tiết event ở bất kỳ trạng thái nào ngoài DRAFT, nếu chưa bị
    // xóa.
    @GetMapping("/{eventId}")
    public ApiResponse<EventResponseDTO> getEventForReview(@PathVariable UUID eventId) {
        return ApiResponse.<EventResponseDTO>builder()
                .code(2009)
                .message("Lấy chi tiết event thành công")
                .result(checkerEventService.getEvent(eventId))
                .build();
    }

    @PatchMapping("/{eventId}/approve")
    public ApiResponse<EventResponseDTO> approveEvent(
            @PathVariable UUID eventId,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<EventResponseDTO>builder()
                .code(2012)
                .message("Đã duyệt event")
                .result(checkerEventService.approveEvent(eventId, jwt.getSubject()))
                .build();
    }

    @PatchMapping("/{eventId}/reject")
    public ApiResponse<EventResponseDTO> rejectEvent(
            @PathVariable UUID eventId,
            @RequestBody @Valid RejectEventRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<EventResponseDTO>builder()
                .code(2013)
                .message("Đã từ chối event")
                .result(checkerEventService.rejectEvent(eventId, jwt.getSubject(), request.getComment()))
                .build();
    }

    @GetMapping("/{eventId}/tickets")
    public ApiResponse<List<TicketResponseDTO>> getEventTickets(@PathVariable UUID eventId) {
        checkerEventService.getEvent(eventId);
        return ApiResponse.<List<TicketResponseDTO>>builder()
                .code(2000)
                .message("Lấy danh sách hạng vé thành công")
                .result(ticketService.getStaffEventTickets(eventId))
                .build();
    }

    @GetMapping("/{eventId}/images")
    public ApiResponse<List<EventImageResponseDTO>> getEventImages(@PathVariable UUID eventId) {
        checkerEventService.getEvent(eventId);
        return ApiResponse.<List<EventImageResponseDTO>>builder()
                .code(2000)
                .message("Lấy danh sách ảnh sự kiện thành công")
                .result(eventMediaService.getEventImages(eventId))
                .build();
    }

    @GetMapping("/{eventId}/documents")
    public ApiResponse<List<EventDocumentResponseDTO>> getEventDocuments(@PathVariable UUID eventId) {
        checkerEventService.getEvent(eventId);
        return ApiResponse.<List<EventDocumentResponseDTO>>builder()
                .code(2000)
                .message("Lấy danh sách tài liệu sự kiện thành công")
                .result(eventMediaService.getEventDocuments(eventId))
                .build();
    }

    @GetMapping("/{eventId}/approval-logs")
    public ApiResponse<List<EventApprovalLogResponseDTO>> getApprovalLogs(@PathVariable UUID eventId) {
        checkerEventService.getEvent(eventId);
        return ApiResponse.<List<EventApprovalLogResponseDTO>>builder()
                .code(2000)
                .message("Lấy lịch sử duyệt sự kiện thành công")
                .result(eventMediaService.getApprovalLogs(eventId))
                .build();
    }
}
