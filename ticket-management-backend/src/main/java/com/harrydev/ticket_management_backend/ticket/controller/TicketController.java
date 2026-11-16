package com.harrydev.ticket_management_backend.ticket.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.ticket.dto.request.TicketRequestDTO;
import com.harrydev.ticket_management_backend.ticket.dto.request.TicketStatusRequestDTO;
import com.harrydev.ticket_management_backend.ticket.dto.response.TicketResponseDTO;
import com.harrydev.ticket_management_backend.ticket.service.TicketService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/ticket")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TicketController {

    TicketService ticketService;

    @GetMapping("/{eventId}/ticket")
    public List<TicketResponseDTO> getCustomerEventTickets(@PathVariable UUID eventId) {
        return ticketService.getCustomerEventTickets(eventId);
    }

    @GetMapping("/{ticketId}")
    public TicketResponseDTO getCustomerTicketDetail(@PathVariable UUID ticketId) {
        return ticketService.getCustomerTicketDetail(ticketId);
    }

    @GetMapping("/manage/{eventId}/ticket")
    public List<TicketResponseDTO> getStaffEventTickets(@PathVariable UUID eventId) {
        return ticketService.getStaffEventTickets(eventId);
    }

    @GetMapping("/manage/{ticketId}")
    public TicketResponseDTO getStaffTicketDetail(@PathVariable UUID ticketId) {
        return ticketService.getStaffTicketDetail(ticketId);
    }

    @PostMapping("/{eventId}/ticket")
    public ApiResponse<TicketResponseDTO> createTicket(@PathVariable UUID eventId,
            @RequestBody @Valid TicketRequestDTO newTicket) {
        return ApiResponse.<TicketResponseDTO>builder()
                .code(2000)
                .message("Thêm hạng vé thành công")
                .result(ticketService.createTicket(eventId, newTicket))
                .build();
    }

    @PutMapping("/{ticketId}")
    public ApiResponse<TicketResponseDTO> updateTicket(@PathVariable UUID ticketId,
            @RequestBody @Valid TicketRequestDTO request) {
        return ApiResponse.<TicketResponseDTO>builder()
                .code(2001)
                .message("Cập nhật hạng vé thành công")
                .result(ticketService.updateTicket(ticketId, request))
                .build();
    }

    @PatchMapping("/{ticketId}/updateStatus")
    public ApiResponse<TicketResponseDTO> updateStatusTicket(@PathVariable UUID ticketId,
            @RequestBody @Valid TicketStatusRequestDTO request) {
        return ApiResponse.<TicketResponseDTO>builder()
                .code(2002)
                .message("Cập nhật trạng thái hạng vé thành công")
                .result(ticketService.updateTicketStatus(ticketId, request.getStatus()))
                .build();
    }

    @DeleteMapping("/{ticketId}")
    public ApiResponse<TicketResponseDTO> deleteTicket(@PathVariable UUID ticketId) {
        return ApiResponse.<TicketResponseDTO>builder()
                .code(2003)
                .message("Xóa hạng vé thành công")
                .result(ticketService.deleteTicket(ticketId))
                .build();
    }

    @PatchMapping("/{ticketId}/restore")
    public ApiResponse<TicketResponseDTO> restoreTicket(@PathVariable UUID ticketId) {
        return ApiResponse.<TicketResponseDTO>builder()
                .code(2004)
                .message("Đã khôi phục hạng vé thành công")
                .result(ticketService.restoreTicket(ticketId))
                .build();
    }
}
