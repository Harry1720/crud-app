package com.harrydev.ticket_management_backend.event.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.event.dto.request.EventRequestDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.service.MakerEventService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class MakerEventController {

        MakerEventService makerEventService;

        // Maker tạo event mới ở trạng thái DRAFT.
        @PostMapping
        public ApiResponse<EventResponseDTO> createEvent(
                        @RequestBody @Valid EventRequestDTO request,
                        @AuthenticationPrincipal Jwt jwt) {
                return ApiResponse.<EventResponseDTO>builder()
                                .code(2000)
                                .message("Tạo event nháp thành công")
                                .result(makerEventService.createEvent(request, jwt.getSubject()))
                                .build();
        }

        // Maker lấy toàn bộ event của mình, gồm cả event đã xóa mềm.
        @GetMapping
        public ApiResponse<List<EventResponseDTO>> getMyEvents(@AuthenticationPrincipal Jwt jwt) {
                return ApiResponse.<List<EventResponseDTO>>builder()
                                .code(2004)
                                .message("Lấy danh sách event của tôi thành công")
                                .result(makerEventService.getMyEvents(jwt.getSubject()))
                                .build();
        }

        // Maker xem chi tiết event của mình, kể cả event đã xóa mềm.
        @GetMapping("/{eventId}")
        public ApiResponse<EventResponseDTO> getEvent(
                        @PathVariable UUID eventId,
                        @AuthenticationPrincipal Jwt jwt) {
                return ApiResponse.<EventResponseDTO>builder()
                                .code(2005)
                                .message("Lấy chi tiết event thành công")
                                .result(makerEventService.getMyEvent(eventId, jwt.getSubject()))
                                .build();
        }

        // Maker cập nhật event ở trạng thái DRAFT hoặc REJECTED. Nếu sửa event
        // REJECTED, trạng thái chuyển về DRAFT.
        @PutMapping("/{eventId}")
        public ApiResponse<EventResponseDTO> updateEvent(
                        @PathVariable UUID eventId,
                        @RequestBody @Valid EventRequestDTO request,
                        @AuthenticationPrincipal Jwt jwt) {
                return ApiResponse.<EventResponseDTO>builder()
                                .code(2001)
                                .message("Cập nhật event thành công")
                                .result(makerEventService.updateEvent(eventId, request, jwt.getSubject()))
                                .build();
        }

        // Maker gửi event DRAFT của mình sang Checker duyệt.
        @PatchMapping("/{eventId}/submit")
        public ApiResponse<EventResponseDTO> submitEvent(
                        @PathVariable UUID eventId,
                        @AuthenticationPrincipal Jwt jwt) {
                return ApiResponse.<EventResponseDTO>builder()
                                .code(2011)
                                .message("Đã gửi event đến Checker duyệt")
                                .result(makerEventService.submitEvent(eventId, jwt.getSubject()))
                                .build();
        }

        //Maker xóa mềm event của mình khi event đang DRAFT.
        @DeleteMapping("/{eventId}")
        public ApiResponse<Void> deleteEvent(
                        @PathVariable UUID eventId,
                        @AuthenticationPrincipal Jwt jwt) {
                makerEventService.deleteEvent(eventId, jwt.getSubject());
                return ApiResponse.<Void>builder()
                                .code(2002)
                                .message("Đã xóa event nháp")
                                .build();
        }

        //Maker khôi phục event đã xóa mềm của mình.
        @PatchMapping("/{eventId}/restore")
        public ApiResponse<EventResponseDTO> restoreEvent(
                        @PathVariable UUID eventId,
                        @AuthenticationPrincipal Jwt jwt) {
                return ApiResponse.<EventResponseDTO>builder()
                                .code(2003)
                                .message("Đã khôi phục event")
                                .result(makerEventService.restoreEvent(eventId, jwt.getSubject()))
                                .build();
        }
}
