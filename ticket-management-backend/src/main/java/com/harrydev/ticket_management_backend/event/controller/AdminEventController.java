package com.harrydev.ticket_management_backend.event.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.event.dto.request.CancelEventRequestDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventApprovalLogResponseDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventDocumentResponseDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventImageResponseDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.service.AdminEventService;
import com.harrydev.ticket_management_backend.event.service.EventLifecycleService;
import com.harrydev.ticket_management_backend.event.service.EventMediaService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/events")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AdminEventController {

    AdminEventService adminEventService;
    EventLifecycleService eventLifecycleService;
    EventMediaService eventMediaService;

    //Admin lấy toàn bộ event, mọi trạng thái, kể cả event đã xóa mềm.
    @GetMapping
    public ApiResponse<List<EventResponseDTO>> getAllEvents() {
        return ApiResponse.<List<EventResponseDTO>>builder()
                .code(2006)
                .message("Lấy danh sách event thành công")
                .result(adminEventService.getAllEvents())
                .build();
    }

    //Admin xem chi tiết bất kỳ event nào, kể cả event đã xóa mềm.
    @GetMapping("/{eventId}")
    public ApiResponse<EventResponseDTO> getEvent(@PathVariable UUID eventId) {
        return ApiResponse.<EventResponseDTO>builder()
                .code(2007)
                .message("Lấy chi tiết event thành công")
                .result(adminEventService.getEvent(eventId))
                .build();
    }

    @PostMapping("/{eventId}/cancel")
    public ApiResponse<EventResponseDTO> cancelEvent(
            @PathVariable UUID eventId,
            @RequestBody @Valid CancelEventRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<EventResponseDTO>builder()
                .code(2014)
                .message("Đã hủy sự kiện")
                .result(eventLifecycleService.cancelByAdmin(eventId, request.getReason(), jwt.getSubject()))
                .build();
    }

    @GetMapping("/{eventId}/images")
    public ApiResponse<List<EventImageResponseDTO>> getEventImages(@PathVariable UUID eventId) {
        adminEventService.getEvent(eventId);
        return ApiResponse.<List<EventImageResponseDTO>>builder()
                .code(2000)
                .message("Lấy danh sách ảnh sự kiện thành công")
                .result(eventMediaService.getEventImages(eventId))
                .build();
    }

    @GetMapping("/{eventId}/documents")
    public ApiResponse<List<EventDocumentResponseDTO>> getEventDocuments(@PathVariable UUID eventId) {
        adminEventService.getEvent(eventId);
        return ApiResponse.<List<EventDocumentResponseDTO>>builder()
                .code(2000)
                .message("Lấy danh sách tài liệu sự kiện thành công")
                .result(eventMediaService.getEventDocuments(eventId))
                .build();
    }

    @GetMapping("/{eventId}/approval-logs")
    public ApiResponse<List<EventApprovalLogResponseDTO>> getApprovalLogs(@PathVariable UUID eventId) {
        adminEventService.getEvent(eventId);
        return ApiResponse.<List<EventApprovalLogResponseDTO>>builder()
                .code(2000)
                .message("Lấy lịch sử duyệt sự kiện thành công")
                .result(eventMediaService.getApprovalLogs(eventId))
                .build();
    }
}
