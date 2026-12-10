package com.harrydev.ticket_management_backend.event.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.service.PublicEventService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.List;

@RestController
@RequestMapping("/api/public/events")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PublicEventController {

    PublicEventService publicEventService;

    @GetMapping
    public ApiResponse<List<EventResponseDTO>> getPublicEvents() {
        return ApiResponse.<List<EventResponseDTO>>builder()
                .code(2008)
                .message("Lấy danh sách event thành công")
                .result(publicEventService.getPublicEvents())
                .build();
    }

    // Khách chưa đăng nhập và Customer xem event PUBLISHED, chưa bị xóa mềm.
    @GetMapping("/{eventId}")
    public ApiResponse<EventResponseDTO> getPublicEvent(@PathVariable UUID eventId) {
        return ApiResponse.<EventResponseDTO>builder()
                .code(2008)
                .message("Lấy chi tiết event thành công")
                .result(publicEventService.getPublicEvent(eventId))
                .build();
    }
}
