package com.harrydev.ticket_management_backend.ticket.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.ticket.dto.request.TicketRequestDTO;
import com.harrydev.ticket_management_backend.ticket.dto.response.TicketResponseDTO;
import com.harrydev.ticket_management_backend.ticket.service.TicketService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** CRUD hạng vé dành cho Maker trên event DRAFT hoặc REJECTED do chính họ sở hữu. */
@RestController
@RequestMapping("/api/events/{eventId}/tickets")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class MakerTicketController {

    TicketService ticketService;

    @GetMapping
    public ApiResponse<List<TicketResponseDTO>> list(
            @PathVariable UUID eventId,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<List<TicketResponseDTO>>builder()
                .code(2000)
                .message("Lấy danh sách hạng vé thành công")
                .result(ticketService.getMakerEventTickets(eventId, jwt.getSubject()))
                .build();
    }

    @PostMapping
    public ApiResponse<TicketResponseDTO> create(
            @PathVariable UUID eventId,
            @RequestBody @Valid TicketRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<TicketResponseDTO>builder()
                .code(2000)
                .message("Tạo hạng vé thành công")
                .result(ticketService.createMakerTicket(eventId, request, jwt.getSubject()))
                .build();
    }

    @PutMapping("/{ticketId}")
    public ApiResponse<TicketResponseDTO> update(
            @PathVariable UUID eventId,
            @PathVariable UUID ticketId,
            @RequestBody @Valid TicketRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<TicketResponseDTO>builder()
                .code(2001)
                .message("Cập nhật hạng vé thành công")
                .result(ticketService.updateMakerTicket(eventId, ticketId, request, jwt.getSubject()))
                .build();
    }

    @DeleteMapping("/{ticketId}")
    public ApiResponse<TicketResponseDTO> delete(
            @PathVariable UUID eventId,
            @PathVariable UUID ticketId,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<TicketResponseDTO>builder()
                .code(2002)
                .message("Đã xóa hạng vé")
                .result(ticketService.deleteMakerTicket(eventId, ticketId, jwt.getSubject()))
                .build();
    }
}
