package com.harrydev.ticket_management_backend.event.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.service.AdminEventService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
}
